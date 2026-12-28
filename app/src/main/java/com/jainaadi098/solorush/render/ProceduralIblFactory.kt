package com.jainaadi098.solorush.render

import android.util.Log
import com.google.android.filament.Engine
import com.google.android.filament.IndirectLight
import com.google.android.filament.Texture
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sqrt

data class ProceduralIbl(
    val cubemap: Texture,
    val indirectLight: IndirectLight,
    private val backingBuffers: List<ByteBuffer>
) {
    fun destroy(engine: Engine) {
        engine.destroyIndirectLight(indirectLight)
        engine.destroyTexture(cubemap)
    }
}

/**
 * Generates a lightweight offline studio environment cubemap plus matching 3-band
 * spherical harmonics irradiance so the drone's BrushedSilverHull (#B8C4CE) and
 * ObsidianCanopy (#0E1116) reflect crisp tactical studio highlights without external .ktx files.
 */
object ProceduralIblFactory {

    private const val TAG = "ProceduralIblFactory"
    private const val BASE_SIZE = 64
    private const val MIP_LEVELS = 1 // Level 0 only (avoids 32x32 mip setImage on Realme 8 5G)
    private const val BYTES_PER_PIXEL = 4 // RGBA8 (Format.RGBA + Type.UBYTE)
    private const val STUDIO_ROUGHNESS = 0.25f // Tuned for BrushedSilverHull (roughness 0.28)

    fun create(engine: Engine): ProceduralIbl {
        val cubemap = Texture.Builder()
            .width(BASE_SIZE)
            .height(BASE_SIZE)
            .levels(MIP_LEVELS)
            .sampler(Texture.Sampler.SAMPLER_CUBEMAP)
            .format(Texture.InternalFormat.RGBA8)
            .usage(Texture.Usage.DEFAULT)
            .build(engine)

        val faces = Texture.CubemapFace.values()
        val expectedBytes = BASE_SIZE * BASE_SIZE * BYTES_PER_PIXEL // 64 * 64 * 4 = 16,384 bytes
        val backingBuffers = ArrayList<ByteBuffer>(faces.size)

        // Upload single 64x64 RGBA8 base level across all 6 faces (16,384 bytes/face, 96 KB total
        // for Realme 8 5G 4GB RAM) with no 32x32 mip setImage calls. Retain all direct ByteBuffers
        // until destroy() so Filament's async upload never reads a garbage-collected buffer.
        for (face in faces) {
            val buffer = ByteBuffer.allocateDirect(expectedBytes)
                .order(ByteOrder.nativeOrder())

            for (y in 0 until BASE_SIZE) {
                val v = ((y + 0.5f) / BASE_SIZE) * 2f - 1f
                for (x in 0 until BASE_SIZE) {
                    val u = ((x + 0.5f) / BASE_SIZE) * 2f - 1f
                    val dir = faceTexelDirection(face, u, v)
                    val rgb = sampleStudioEnvironment(dir[0], dir[1], dir[2], STUDIO_ROUGHNESS)

                    buffer.put(toByte(rgb[0]))
                    buffer.put(toByte(rgb[1]))
                    buffer.put(toByte(rgb[2]))
                    buffer.put(255.toByte())
                }
            }
            buffer.flip()

            require(buffer.remaining() == expectedBytes) {
                "Cubemap level=0 face=${face.name} buffer mismatch: remaining=${buffer.remaining()} expected=$expectedBytes"
            }
            backingBuffers.add(buffer)

            Log.d(
                TAG,
                "setImage level=0 face=${face.ordinal} (${face.name}) size=${BASE_SIZE}x${BASE_SIZE} bytes=${buffer.remaining()} expected=$expectedBytes"
            )

            @Suppress("DEPRECATION")
            val pbd = Texture.PixelBufferDescriptor(
                buffer,
                Texture.Format.RGBA,
                Texture.Type.UBYTE,
                1, // alignment
                0, // left
                0, // top
                0, // stride (tightly packed)
                null,
                null
            )
            cubemap.setImage(
                engine,
                0,
                0,
                0,
                face.ordinal,
                BASE_SIZE,
                BASE_SIZE,
                1,
                pbd
            )
        }

        Log.d(TAG, "Procedural IBL cubemap upload complete (6 faces x ${expectedBytes}B)")

        // 3-band spherical harmonics irradiance (9 RGB coefficients = 27 floats)
        val sh = floatArrayOf(
            // L00 (ambient base)
            0.46f, 0.52f, 0.58f,
            // L1-1 (Y: bright cool overhead, darker floor)
            0.22f, 0.27f, 0.34f,
            // L10 (Z: soft front fill toward camera)
            0.14f, 0.17f, 0.21f,
            // L11 (X: slight cyan-left vs warm-right contrast)
            0.05f, 0.02f, -0.04f,
            // L2-2
            0.00f, 0.00f, 0.00f,
            // L2-1
            0.02f, 0.03f, 0.04f,
            // L20
            0.08f, 0.09f, 0.10f,
            // L21
            -0.01f, 0.00f, 0.01f,
            // L22
            0.02f, 0.00f, -0.02f
        )

        val indirectLight = IndirectLight.Builder()
            .reflections(cubemap)
            .irradiance(3, sh)
            .intensity(36000f)
            .build(engine)

        return ProceduralIbl(
            cubemap = cubemap,
            indirectLight = indirectLight,
            backingBuffers = backingBuffers
        )
    }

    private fun sampleStudioEnvironment(dx: Float, dy: Float, dz: Float, roughness: Float): FloatArray {
        val up = ((dy + 1f) * 0.5f).coerceIn(0f, 1f)

        var r = lerp(0.06f, 0.34f, up)
        var g = lerp(0.08f, 0.42f, up)
        var b = lerp(0.12f, 0.52f, up)

        val sharpExp = lerp(18f, 2.2f, roughness)
        val lobeGain = lerp(1.0f, 0.45f, roughness)

        val overhead = max(0f, dot3(dx, dy, dz, 0.12f, 0.96f, 0.25f)).pow(sharpExp * 0.6f) * lobeGain
        r += overhead * 0.92f
        g += overhead * 0.96f
        b += overhead * 1.00f

        val key = max(0f, dot3(dx, dy, dz, 0.68f, 0.52f, 0.52f)).pow(sharpExp) * lobeGain
        r += key * 0.88f
        g += key * 0.92f
        b += key * 0.98f

        val cyanRim = max(0f, dot3(dx, dy, dz, -0.82f, 0.18f, 0.54f)).pow(sharpExp * 0.7f) * lobeGain
        r += cyanRim * 0.08f
        g += cyanRim * 0.86f
        b += cyanRim * 1.00f

        val orangeRim = max(0f, dot3(dx, dy, dz, 0.80f, 0.08f, -0.59f)).pow(sharpExp * 0.8f) * lobeGain
        r += orangeRim * 0.85f
        g += orangeRim * 0.26f
        b += orangeRim * 0.04f

        val avgR = 0.28f
        val avgG = 0.36f
        val avgB = 0.44f
        val blend = roughness * roughness * 0.7f
        r = lerp(r, avgR, blend).coerceIn(0f, 1f)
        g = lerp(g, avgG, blend).coerceIn(0f, 1f)
        b = lerp(b, avgB, blend).coerceIn(0f, 1f)

        return floatArrayOf(r, g, b)
    }

    private fun faceTexelDirection(face: Texture.CubemapFace, u: Float, v: Float): FloatArray {
        val raw = when (face) {
            Texture.CubemapFace.POSITIVE_X -> floatArrayOf(1f, -v, -u)
            Texture.CubemapFace.NEGATIVE_X -> floatArrayOf(-1f, -v, u)
            Texture.CubemapFace.POSITIVE_Y -> floatArrayOf(u, 1f, v)
            Texture.CubemapFace.NEGATIVE_Y -> floatArrayOf(u, -1f, -v)
            Texture.CubemapFace.POSITIVE_Z -> floatArrayOf(u, -v, 1f)
            Texture.CubemapFace.NEGATIVE_Z -> floatArrayOf(-u, -v, -1f)
        }
        val len = sqrt(raw[0] * raw[0] + raw[1] * raw[1] + raw[2] * raw[2]).coerceAtLeast(1e-6f)
        return floatArrayOf(raw[0] / len, raw[1] / len, raw[2] / len)
    }

    private fun dot3(ax: Float, ay: Float, az: Float, bx: Float, by: Float, bz: Float): Float {
        return ax * bx + ay * by + az * bz
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    private fun toByte(linear: Float): Byte {
        val srgb = linear.coerceIn(0f, 1f).pow(1f / 2.2f)
        return (srgb * 255f).toInt().coerceIn(0, 255).toByte()
    }
}
