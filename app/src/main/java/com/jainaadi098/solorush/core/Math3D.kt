package com.jainaadi098.solorush.core

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Lightweight immutable 3D vector for unit sphere enemy anchoring and projection.
 */
data class Vec3(
    val x: Float,
    val y: Float,
    val z: Float
) {
    fun length(): Float = sqrt(x * x + y * y + z * z)

    fun normalized(): Vec3 {
        val len = length()
        return if (len > 1e-6f) Vec3(x / len, y / len, z / len) else Vec3(0f, 0f, -1f)
    }

    operator fun plus(other: Vec3): Vec3 = Vec3(x + other.x, y + other.y, z + other.z)
    operator fun minus(other: Vec3): Vec3 = Vec3(x - other.x, y - other.y, z - other.z)
    operator fun times(scalar: Float): Vec3 = Vec3(x * scalar, y * scalar, z * scalar)

    fun dot(other: Vec3): Float = x * other.x + y * other.y + z * other.z

    companion object {
        /**
         * Creates a unit direction vector in view space where -Z is straight ahead,
         * +X is right, and +Y is up.
         */
        fun fromYawPitchDeg(yawDeg: Float, pitchDeg: Float): Vec3 {
            val yaw = Math.toRadians(yawDeg.toDouble())
            val pitch = Math.toRadians(pitchDeg.toDouble())
            val cosPitch = cos(pitch).toFloat()
            val x = (sin(yaw) * cosPitch).toFloat()
            val y = sin(pitch).toFloat()
            val z = -(cos(yaw) * cosPitch).toFloat()
            return Vec3(x, y, z).normalized()
        }
    }
}

/**
 * Unit quaternion (w, x, y, z) supporting composition, inversion, vector rotation, and slerp.
 */
data class Quat(
    val w: Float,
    val x: Float,
    val y: Float,
    val z: Float
) {
    fun normalized(): Quat {
        val len = sqrt(w * w + x * x + y * y + z * z)
        return if (len > 1e-6f) {
            Quat(w / len, x / len, y / len, z / len)
        } else {
            IDENTITY
        }
    }

    /** For unit quaternions, inverse equals conjugate. */
    fun conjugate(): Quat = Quat(w, -x, -y, -z)

    fun inverse(): Quat {
        val normSq = w * w + x * x + y * y + z * z
        return if (normSq > 1e-6f) {
            Quat(w / normSq, -x / normSq, -y / normSq, -z / normSq)
        } else {
            IDENTITY
        }
    }

    operator fun times(o: Quat): Quat = Quat(
        w = w * o.w - x * o.x - y * o.y - z * o.z,
        x = w * o.x + x * o.w + y * o.z - z * o.y,
        y = w * o.y - x * o.z + y * o.w + z * o.x,
        z = w * o.z + x * o.y - y * o.x + z * o.w
    )

    fun rotate(v: Vec3): Vec3 {
        val qv = Quat(0f, v.x, v.y, v.z)
        val r = this * qv * conjugate()
        return Vec3(r.x, r.y, r.z)
    }

    companion object {
        val IDENTITY = Quat(1f, 0f, 0f, 0f)

        fun fromAxisAngleDeg(ax: Float, ay: Float, az: Float, angleDeg: Float): Quat {
            val halfRad = Math.toRadians(angleDeg.toDouble()) * 0.5
            val s = sin(halfRad).toFloat()
            val c = cos(halfRad).toFloat()
            val axis = Vec3(ax, ay, az).normalized()
            return Quat(c, axis.x * s, axis.y * s, axis.z * s).normalized()
        }

        /**
         * Quaternion mapping screen-view axes (+X right, +Y up, -Z forward) into
         * Android's natural device coordinate frame based on display rotation constant.
         *
         * rotationCode matches android.view.Surface.ROTATION_0/90/180/270 (0, 1, 2, 3).
         */
        fun forDisplayRotation(rotationCode: Int): Quat = when (rotationCode) {
            1 -> fromAxisAngleDeg(0f, 0f, 1f, -90f) // Surface.ROTATION_90
            2 -> fromAxisAngleDeg(0f, 0f, 1f, 180f) // Surface.ROTATION_180
            3 -> fromAxisAngleDeg(0f, 0f, 1f, 90f)  // Surface.ROTATION_270
            else -> IDENTITY                         // Surface.ROTATION_0
        }

        fun slerp(a: Quat, b: Quat, t: Float): Quat {
            val clampedT = t.coerceIn(0f, 1f)
            var dot = a.w * b.w + a.x * b.x + a.y * b.y + a.z * b.z
            var target = b
            if (dot < 0f) {
                dot = -dot
                target = Quat(-b.w, -b.x, -b.y, -b.z)
            }
            if (dot > 0.9995f) {
                return Quat(
                    a.w + clampedT * (target.w - a.w),
                    a.x + clampedT * (target.x - a.x),
                    a.y + clampedT * (target.y - a.y),
                    a.z + clampedT * (target.z - a.z)
                ).normalized()
            }
            val theta0 = kotlin.math.acos(dot.coerceIn(-1f, 1f))
            val theta = theta0 * clampedT
            val sinTheta = sin(theta)
            val sinTheta0 = sin(theta0)
            val s0 = cos(theta) - dot * sinTheta / sinTheta0
            val s1 = sinTheta / sinTheta0
            return Quat(
                s0 * a.w + s1 * target.w,
                s0 * a.x + s1 * target.x,
                s0 * a.y + s1 * target.y,
                s0 * a.z + s1 * target.z
            ).normalized()
        }
    }
}

data class ProjectedPoint(
    val isInFront: Boolean,
    val isOnScreen: Boolean,
    val screenX: Float,
    val screenY: Float,
    val depth: Float,
    val offscreenAngleRad: Float
)

object Projection3D {
    const val DEFAULT_HORIZONTAL_FOV_DEG = 65f

    /**
     * Transforms an enemy's origin-frame direction vector into the current camera view space
     * using qRel = qOrigin^-1 * qCurrent, then applies perspective projection with strict
     * behind-camera culling (depth <= 0 never projects onto the screen).
     */
    fun project(
        enemyOriginDir: Vec3,
        relativeQuat: Quat,
        screenWidth: Float,
        screenHeight: Float,
        horizontalFovDeg: Float = DEFAULT_HORIZONTAL_FOV_DEG
    ): ProjectedPoint {
        val viewDir = relativeQuat.inverse().rotate(enemyOriginDir)
        // Camera looks along -Z in view space, so positive depth means in front of camera.
        val depth = -viewDir.z

        // Screen-space angle pointing toward target (Compose +Y is down, so negate viewDir.y)
        val angleRad = if (kotlin.math.abs(viewDir.x) < 1e-4f && kotlin.math.abs(viewDir.y) < 1e-4f) {
            (Math.PI * 0.5).toFloat() // Directly behind: point straight down
        } else {
            atan2(-viewDir.y, viewDir.x)
        }

        if (depth <= 0.01f) {
            return ProjectedPoint(
                isInFront = false,
                isOnScreen = false,
                screenX = -10000f,
                screenY = -10000f,
                depth = depth,
                offscreenAngleRad = angleRad
            )
        }

        val halfFovRad = Math.toRadians((horizontalFovDeg * 0.5f).toDouble())
        val focalPx = (screenWidth * 0.5f) / tan(halfFovRad).toFloat()
        val sx = screenWidth * 0.5f + (viewDir.x / depth) * focalPx
        val sy = screenHeight * 0.5f - (viewDir.y / depth) * focalPx

        val margin = 24f
        val onScreen = sx in -margin..(screenWidth + margin) && sy in -margin..(screenHeight + margin)

        return ProjectedPoint(
            isInFront = true,
            isOnScreen = onScreen,
            screenX = sx,
            screenY = sy,
            depth = depth,
            offscreenAngleRad = angleRad
        )
    }
}
