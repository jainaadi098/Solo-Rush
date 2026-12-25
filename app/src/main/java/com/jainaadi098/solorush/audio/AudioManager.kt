package com.jainaadi098.solorush.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.jainaadi098.solorush.game.WeaponType
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class SoundEffect {
    PISTOL_SHOT,
    SMG_SHOT,
    SHOTGUN_SHOT,
    HIT_MARKER,
    KILL_POP,
    RELOAD_OUT,
    RELOAD_RACK,
    EMPTY_CLICK,
    HEAL_CHIME,
    ENEMY_WARNING,
    PLAYER_DAMAGE,
    EMOTE_CHIME,
    WAVE_UP
}

/**
 * Offline procedural PCM audio synthesizer using SoundPool (zero external MP3 assets)
 * paired with lightweight haptic feedback via Android Vibrator.
 */
class AudioManager(context: Context) {

    private val appContext = context.applicationContext
    private val sampleRate = 22050

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(10)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val soundIds = HashMap<SoundEffect, Int>()

    @Volatile
    var audioEnabled: Boolean = true

    @Volatile
    var hapticsEnabled: Boolean = true

    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (_: Throwable) {
        null
    }

    init {
        synthesizeAllSounds()
    }

    private fun synthesizeAllSounds() {
        val dir = File(appContext.cacheDir, "sfx").apply { mkdirs() }
        val generators: List<Pair<SoundEffect, () -> ShortArray>> = listOf(
            SoundEffect.PISTOL_SHOT to ::genPistolShot,
            SoundEffect.SMG_SHOT to ::genSmgShot,
            SoundEffect.SHOTGUN_SHOT to ::genShotgunShot,
            SoundEffect.HIT_MARKER to ::genHitMarker,
            SoundEffect.KILL_POP to ::genKillPop,
            SoundEffect.RELOAD_OUT to ::genReloadOut,
            SoundEffect.RELOAD_RACK to ::genReloadRack,
            SoundEffect.EMPTY_CLICK to ::genEmptyClick,
            SoundEffect.HEAL_CHIME to ::genHealChime,
            SoundEffect.ENEMY_WARNING to ::genEnemyWarning,
            SoundEffect.PLAYER_DAMAGE to ::genPlayerDamage,
            SoundEffect.EMOTE_CHIME to ::genEmoteChime,
            SoundEffect.WAVE_UP to ::genWaveUp
        )

        for ((effect, generator) in generators) {
            try {
                val pcm = generator()
                val file = File(dir, "${effect.name.lowercase()}.wav")
                writeWav(file, pcm, sampleRate)
                soundIds[effect] = soundPool.load(file.absolutePath, 1)
            } catch (_: Throwable) {
                // Skip gracefully if audio cache is unavailable
            }
        }
    }

    fun play(effect: SoundEffect, volume: Float = 1f, rate: Float = 1f) {
        if (!audioEnabled) return
        val id = soundIds[effect] ?: return
        val vol = volume.coerceIn(0f, 1f)
        soundPool.play(id, vol, vol, 1, 0, rate.coerceIn(0.5f, 2f))
    }

    fun playWeaponShot(weapon: WeaponType) {
        val rateJitter = 0.96f + Random.nextFloat() * 0.08f
        when (weapon) {
            WeaponType.PISTOL -> {
                play(SoundEffect.PISTOL_SHOT, 0.9f, rateJitter)
                vibrate(32L, 170)
            }
            WeaponType.SMG -> {
                play(SoundEffect.SMG_SHOT, 0.72f, rateJitter)
                vibrate(18L, 120)
            }
            WeaponType.SHOTGUN -> {
                play(SoundEffect.SHOTGUN_SHOT, 1.0f, rateJitter * 0.95f)
                vibrate(75L, 255)
            }
        }
    }

    fun vibrateHit() = vibrate(20L, 140)
    fun vibrateKill() = vibrate(45L, 220)
    fun vibrateDamage() = vibrate(110L, 255)
    fun vibrateHeal() = vibrate(35L, 110)
    fun vibrateUi() = vibrate(14L, 90)

    private fun vibrate(durationMs: Long, amplitude: Int) {
        if (!hapticsEnabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        try {
            v.vibrate(
                VibrationEffect.createOneShot(
                    durationMs.coerceAtLeast(1L),
                    amplitude.coerceIn(1, 255)
                )
            )
        } catch (_: Throwable) {
            // Safe fallback on restricted devices
        }
    }

    fun release() {
        soundPool.release()
    }

    // ---- Procedural PCM waveform builders ----

    private fun genPistolShot(): ShortArray {
        val duration = 0.16
        val n = (sampleRate * duration).toInt()
        val out = ShortArray(n)
        var phase = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val freq = 420.0 * exp(-t * 28.0) + 95.0
            phase += 2.0 * PI * freq / sampleRate
            val body = sin(phase) * exp(-t * 22.0) * 0.72
            val crack = (Random.nextDouble() * 2.0 - 1.0) * exp(-t * 48.0) * 0.65
            out[i] = clampSample(body + crack)
        }
        return out
    }

    private fun genSmgShot(): ShortArray {
        val duration = 0.095
        val n = (sampleRate * duration).toInt()
        val out = ShortArray(n)
        var phase = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val freq = 580.0 * exp(-t * 36.0) + 140.0
            phase += 2.0 * PI * freq / sampleRate
            val body = sin(phase) * exp(-t * 34.0) * 0.58
            val snap = (Random.nextDouble() * 2.0 - 1.0) * exp(-t * 62.0) * 0.56
            out[i] = clampSample(body + snap)
        }
        return out
    }

    private fun genShotgunShot(): ShortArray {
        val duration = 0.34
        val n = (sampleRate * duration).toInt()
        val out = ShortArray(n)
        var phase = 0.0
        var lowPass = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val freq = 190.0 * exp(-t * 14.0) + 46.0
            phase += 2.0 * PI * freq / sampleRate
            val boom = sin(phase) * exp(-t * 9.5) * 0.85
            val rawNoise = Random.nextDouble() * 2.0 - 1.0
            lowPass = lowPass * 0.55 + rawNoise * 0.45
            val blast = lowPass * exp(-t * 13.0) * 0.82
            val grit = rawNoise * exp(-t * 35.0) * 0.45
            out[i] = clampSample((boom + blast + grit) * 0.85)
        }
        return out
    }

    private fun genHitMarker(): ShortArray {
        val duration = 0.055
        val n = (sampleRate * duration).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 65.0)
            val tone = sin(2.0 * PI * 1950.0 * t) * 0.55 + sin(2.0 * PI * 2900.0 * t) * 0.3
            out[i] = clampSample(tone * env)
        }
        return out
    }

    private fun genKillPop(): ShortArray {
        val duration = 0.22
        val n = (sampleRate * duration).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val pop = if (t < 0.08) {
                sin(2.0 * PI * (520.0 + t * 5000.0) * t) * exp(-t * 24.0) * 0.65
            } else 0.0
            val ding = sin(2.0 * PI * 1320.0 * t) * exp(-t * 12.0) * 0.45 +
                sin(2.0 * PI * 1760.0 * t) * exp(-t * 14.0) * 0.28
            out[i] = clampSample(pop + ding)
        }
        return out
    }

    private fun genReloadOut(): ShortArray {
        val duration = 0.09
        val n = (sampleRate * duration).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 50.0)
            val click = sin(2.0 * PI * 760.0 * t) * 0.45 + (Random.nextDouble() * 2.0 - 1.0) * 0.35
            out[i] = clampSample(click * env)
        }
        return out
    }

    private fun genReloadRack(): ShortArray {
        val duration = 0.14
        val n = (sampleRate * duration).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val c1 = if (t < 0.06) {
                (sin(2.0 * PI * 980.0 * t) * 0.45 + (Random.nextDouble() * 2.0 - 1.0) * 0.4) * exp(-t * 55.0)
            } else 0.0
            val t2 = t - 0.065
            val c2 = if (t2 >= 0.0) {
                (sin(2.0 * PI * 1420.0 * t2) * 0.55 + (Random.nextDouble() * 2.0 - 1.0) * 0.35) * exp(-t2 * 48.0)
            } else 0.0
            out[i] = clampSample(c1 + c2)
        }
        return out
    }

    private fun genEmptyClick(): ShortArray {
        val duration = 0.05
        val n = (sampleRate * duration).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 85.0)
            val s = sin(2.0 * PI * 1240.0 * t) * 0.4 + (Random.nextDouble() * 2.0 - 1.0) * 0.25
            out[i] = clampSample(s * env)
        }
        return out
    }

    private fun genHealChime(): ShortArray {
        val notes = doubleArrayOf(523.25, 659.25, 783.99, 1046.50)
        val duration = 0.45
        val n = (sampleRate * duration).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            var sample = 0.0
            for (k in notes.indices) {
                val nt = t - k * 0.065
                if (nt >= 0.0) {
                    sample += sin(2.0 * PI * notes[k] * nt) * exp(-nt * 7.5) * 0.28
                }
            }
            out[i] = clampSample(sample)
        }
        return out
    }

    private fun genEnemyWarning(): ShortArray {
        val duration = 0.22
        val n = (sampleRate * duration).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val pulse = if (t < 0.09 || (t in 0.12..0.21)) 1.0 else 0.0
            val s = sin(2.0 * PI * 920.0 * t) * 0.32 + sin(2.0 * PI * 1380.0 * t) * 0.16
            out[i] = clampSample(s * pulse)
        }
        return out
    }

    private fun genPlayerDamage(): ShortArray {
        val duration = 0.26
        val n = (sampleRate * duration).toInt()
        val out = ShortArray(n)
        var phase = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val freq = 135.0 * exp(-t * 10.0) + 42.0
            phase += 2.0 * PI * freq / sampleRate
            val thud = sin(phase) * exp(-t * 11.0) * 0.9
            val crunch = (Random.nextDouble() * 2.0 - 1.0) * exp(-t * 28.0) * 0.35
            out[i] = clampSample(thud + crunch)
        }
        return out
    }

    private fun genEmoteChime(): ShortArray {
        val notes = doubleArrayOf(587.33, 880.0, 1174.66)
        val duration = 0.36
        val n = (sampleRate * duration).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            var sample = 0.0
            for (k in notes.indices) {
                val nt = t - k * 0.07
                if (nt >= 0.0) {
                    sample += sin(2.0 * PI * notes[k] * nt) * exp(-nt * 9.0) * 0.3
                }
            }
            out[i] = clampSample(sample)
        }
        return out
    }

    private fun genWaveUp(): ShortArray {
        val notes = doubleArrayOf(440.0, 554.37, 659.25, 880.0)
        val duration = 0.5
        val n = (sampleRate * duration).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            var sample = 0.0
            for (k in notes.indices) {
                val nt = t - k * 0.08
                if (nt >= 0.0) {
                    sample += sin(2.0 * PI * notes[k] * nt) * exp(-nt * 6.0) * 0.27
                }
            }
            out[i] = clampSample(sample)
        }
        return out
    }

    private fun clampSample(v: Double): Short {
        return (v.coerceIn(-1.0, 1.0) * 32767.0).toInt().toShort()
    }

    private fun writeWav(file: File, samples: ShortArray, sampleRate: Int) {
        val dataSize = samples.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray(Charsets.US_ASCII))
        header.putInt(36 + dataSize)
        header.put("WAVE".toByteArray(Charsets.US_ASCII))
        header.put("fmt ".toByteArray(Charsets.US_ASCII))
        header.putInt(16) // PCM subchunk size
        header.putShort(1) // AudioFormat = PCM
        header.putShort(1) // NumChannels = Mono
        header.putInt(sampleRate)
        header.putInt(sampleRate * 2) // ByteRate
        header.putShort(2) // BlockAlign
        header.putShort(16) // BitsPerSample
        header.put("data".toByteArray(Charsets.US_ASCII))
        header.putInt(dataSize)

        val pcmBytes = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
        for (s in samples) {
            pcmBytes.putShort(s)
        }

        FileOutputStream(file).use { fos ->
            fos.write(header.array())
            fos.write(pcmBytes.array())
        }
    }
}
