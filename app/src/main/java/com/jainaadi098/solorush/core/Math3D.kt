package com.jainaadi098.solorush.core

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Spatial bounds and room-constrained spawn constants matching our tactical drone
 * silhouette proportions (1.000 m x 0.206 m x 0.886 m, origin [0, 0, 0]).
 */
object DroneBounds {
    const val WIDTH_M = 1.000f
    const val HEIGHT_M = 0.206f
    const val LENGTH_M = 0.886f

    const val HALF_X = WIDTH_M * 0.5f  // 0.500 m
    const val HALF_Y = HEIGHT_M * 0.5f // 0.103 m
    const val HALF_Z = LENGTH_M * 0.5f // 0.443 m

    // Room-bounded spawn distances from player (meters)
    val SPAWN_DISTANCES_M = floatArrayOf(4f, 5f, 7f, 8f)

    // 2.0 m vertical stop range around camera-relative origin Y=0 ([-1.0 m, +1.0 m])
    const val VERTICAL_MIN_M = -1.0f
    const val VERTICAL_MAX_M = 1.0f

    // Crit core half-extents centered on drone canopy/nose
    const val CRIT_HALF_X = 0.20f
    const val CRIT_HALF_Y = 0.103f
}

/**
 * Lightweight immutable 3D vector for world-space drone anchoring, projection, and OBB math.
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
    operator fun unaryMinus(): Vec3 = Vec3(-x, -y, -z)

    fun dot(other: Vec3): Float = x * other.x + y * other.y + z * other.z

    fun cross(other: Vec3): Vec3 = Vec3(
        y * other.z - z * other.y,
        z * other.x - x * other.z,
        x * other.y - y * other.x
    )

    companion object {
        val UP = Vec3(0f, 1f, 0f)
        val RIGHT = Vec3(1f, 0f, 0f)
        val FORWARD = Vec3(0f, 0f, -1f)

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

        /**
         * Creates a room-bounded 3D position in origin camera space at horizontal distance
         * [distanceM] (4, 5, 7, or 8 m), yaw angle [yawDeg], and vertical height clamped
         * strictly within [-1.0 m, +1.0 m] (2 m total vertical stop height).
         */
        fun fromRoomSpawn(distanceM: Float, yawDeg: Float, heightM: Float): Vec3 {
            val yaw = Math.toRadians(yawDeg.toDouble())
            val x = (sin(yaw) * distanceM).toFloat()
            val z = -(cos(yaw) * distanceM).toFloat()
            val y = heightM.coerceIn(DroneBounds.VERTICAL_MIN_M, DroneBounds.VERTICAL_MAX_M)
            return Vec3(x, y, z)
        }
    }
}

/**
 * Orthonormal view-space basis for a drone whose local +Z nose faces the player at (0, 0, 0).
 */
data class DroneBasis(
    val right: Vec3,
    val up: Vec3,
    val forward: Vec3,
    val viewPos: Vec3
) {
    /**
     * Writes a 16-float column-major transform matrix for this view-space basis.
     * Local +X = right, local +Y = up, local +Z = forward (facing toward player).
     */
    fun writeColumnMajorMatrix(
        out: FloatArray,
        scaleX: Float = 1f,
        scaleY: Float = 1f,
        scaleZ: Float = 1f
    ) {
        out[0] = right.x * scaleX
        out[1] = right.y * scaleX
        out[2] = right.z * scaleX
        out[3] = 0f

        out[4] = up.x * scaleY
        out[5] = up.y * scaleY
        out[6] = up.z * scaleY
        out[7] = 0f

        out[8] = forward.x * scaleZ
        out[9] = forward.y * scaleZ
        out[10] = forward.z * scaleZ
        out[11] = 0f

        out[12] = viewPos.x
        out[13] = viewPos.y
        out[14] = viewPos.z
        out[15] = 1f
    }

    companion object {
        /**
         * Builds a right-handed basis in current view space oriented so the glTF model's
         * +Z nose points directly toward the player at view origin (0, 0, 0), while keeping
         * wings aligned to the camera-anchored [viewUp] axis (lying-down safe) with an
         * optional aerodynamic roll [bankDeg] around the local +Z nose axis.
         */
        fun buildFacingPlayer(viewPos: Vec3, viewUp: Vec3, bankDeg: Float = 0f): DroneBasis {
            val toPlayer = (-viewPos).normalized()
            var baseRight = viewUp.cross(toPlayer)
            if (baseRight.length() < 1e-4f) {
                baseRight = Vec3.RIGHT.cross(toPlayer)
            }
            if (baseRight.length() < 1e-4f) {
                baseRight = Vec3.RIGHT
            }
            baseRight = baseRight.normalized()
            val baseUp = toPlayer.cross(baseRight).normalized()

            if (abs(bankDeg) < 0.05f) {
                return DroneBasis(right = baseRight, up = baseUp, forward = toPlayer, viewPos = viewPos)
            }

            val rad = Math.toRadians(bankDeg.toDouble())
            val c = cos(rad).toFloat()
            val s = sin(rad).toFloat()
            val bankedRight = (baseRight * c + baseUp * s).normalized()
            val bankedUp = (baseUp * c - baseRight * s).normalized()
            return DroneBasis(right = bankedRight, up = bankedUp, forward = toPlayer, viewPos = viewPos)
        }
    }
}

data class ObbHit(
    val distanceM: Float,
    val localHit: Vec3,
    val isCrit: Boolean
)

/**
 * Exact slab-method ray vs. oriented bounding box (OBB) intersection aligned to the
 * interceptor drone's 1.000 m x 0.206 m x 0.886 m dimensions.
 */
object RayObbIntersection {
    fun intersectCenterRay(
        basis: DroneBasis,
        scale: Float = 1f,
        halfX: Float = DroneBounds.HALF_X,
        halfY: Float = DroneBounds.HALF_Y,
        halfZ: Float = DroneBounds.HALF_Z
    ): ObbHit? {
        if (scale <= 0.01f) return null
        val hx = halfX * scale
        val hy = halfY * scale
        val hz = halfZ * scale

        // Center ray in view space: origin = (0, 0, 0), dir = (0, 0, -1)
        val delta = -basis.viewPos
        val rayOriginLocal = Vec3(
            delta.dot(basis.right),
            delta.dot(basis.up),
            delta.dot(basis.forward)
        )
        val rayDir = Vec3.FORWARD
        val rayDirLocal = Vec3(
            rayDir.dot(basis.right),
            rayDir.dot(basis.up),
            rayDir.dot(basis.forward)
        )

        var tMin = 0f
        var tMax = Float.POSITIVE_INFINITY

        fun clipAxis(origin: Float, dir: Float, half: Float): Boolean {
            if (abs(dir) < 1e-6f) {
                return origin in -half..half
            }
            val inv = 1f / dir
            var t1 = (-half - origin) * inv
            var t2 = (half - origin) * inv
            if (t1 > t2) {
                val tmp = t1
                t1 = t2
                t2 = tmp
            }
            if (t1 > tMin) tMin = t1
            if (t2 < tMax) tMax = t2
            return tMin <= tMax
        }

        if (!clipAxis(rayOriginLocal.x, rayDirLocal.x, hx)) return null
        if (!clipAxis(rayOriginLocal.y, rayDirLocal.y, hy)) return null
        if (!clipAxis(rayOriginLocal.z, rayDirLocal.z, hz)) return null
        if (tMax < 0f) return null

        val hitT = if (tMin >= 0f) tMin else tMax
        val localHit = rayOriginLocal + rayDirLocal * hitT
        val isCrit = abs(localHit.x) <= DroneBounds.CRIT_HALF_X * scale &&
            abs(localHit.y) <= DroneBounds.CRIT_HALF_Y * scale

        return ObbHit(distanceM = hitT, localHit = localHit, isCrit = isCrit)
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

        /**
         * Constructs a unit quaternion from an orthonormal right-handed basis where
         * columns are [right] (+X), [up] (+Y), and [back] (+Z).
         */
        fun fromBasis(right: Vec3, up: Vec3, back: Vec3): Quat {
            val m00 = right.x; val m01 = up.x; val m02 = back.x
            val m10 = right.y; val m11 = up.y; val m12 = back.y
            val m20 = right.z; val m21 = up.z; val m22 = back.z
            val trace = m00 + m11 + m22
            val q = if (trace > 0f) {
                val s = sqrt(trace + 1f) * 2f
                Quat(
                    w = 0.25f * s,
                    x = (m21 - m12) / s,
                    y = (m02 - m20) / s,
                    z = (m10 - m01) / s
                )
            } else if (m00 > m11 && m00 > m22) {
                val s = sqrt(1f + m00 - m11 - m22) * 2f
                Quat(
                    w = (m21 - m12) / s,
                    x = 0.25f * s,
                    y = (m01 + m10) / s,
                    z = (m02 + m20) / s
                )
            } else if (m11 > m22) {
                val s = sqrt(1f + m11 - m00 - m22) * 2f
                Quat(
                    w = (m02 - m20) / s,
                    x = (m01 + m10) / s,
                    y = 0.25f * s,
                    z = (m12 + m21) / s
                )
            } else {
                val s = sqrt(1f + m22 - m00 - m11) * 2f
                Quat(
                    w = (m10 - m01) / s,
                    x = (m02 + m20) / s,
                    y = (m12 + m21) / s,
                    z = 0.25f * s
                )
            }
            return q.normalized()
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
    val offscreenAngleRad: Float,
    val projectedHalfWidthPx: Float = 42f,
    val projectedHalfHeightPx: Float = 16f
)

object Projection3D {
    const val DEFAULT_HORIZONTAL_FOV_DEG = 65f

    /**
     * Transforms a unit direction vector into camera view space and projects it.
     * Retained for V1 unit compatibility.
     */
    fun project(
        enemyOriginDir: Vec3,
        relativeQuat: Quat,
        screenWidth: Float,
        screenHeight: Float,
        horizontalFovDeg: Float = DEFAULT_HORIZONTAL_FOV_DEG
    ): ProjectedPoint = projectPosition(
        originPos = enemyOriginDir,
        relativeQuat = relativeQuat,
        screenWidth = screenWidth,
        screenHeight = screenHeight,
        horizontalFovDeg = horizontalFovDeg
    )

    /**
     * Transforms a metric 3D position in origin camera space into current view space
     * using qRel = qOrigin^-1 * qCurrent, then applies perspective projection with strict
     * behind-camera culling (depth <= 0.15 m never projects onto the screen).
     */
    fun projectPosition(
        originPos: Vec3,
        relativeQuat: Quat,
        screenWidth: Float,
        screenHeight: Float,
        horizontalFovDeg: Float = DEFAULT_HORIZONTAL_FOV_DEG,
        entityScale: Float = 1f
    ): ProjectedPoint {
        val viewPos = relativeQuat.inverse().rotate(originPos)
        // Camera looks along -Z in view space, so positive depth means in front of camera.
        val depth = -viewPos.z

        // Screen-space angle pointing toward target (Compose +Y is down, so negate viewPos.y)
        val angleRad = if (abs(viewPos.x) < 1e-4f && abs(viewPos.y) < 1e-4f) {
            (Math.PI * 0.5).toFloat() // Directly behind: point straight down
        } else {
            atan2(-viewPos.y, viewPos.x)
        }

        if (depth <= 0.15f) {
            return ProjectedPoint(
                isInFront = false,
                isOnScreen = false,
                screenX = -10000f,
                screenY = -10000f,
                depth = depth,
                offscreenAngleRad = angleRad,
                projectedHalfWidthPx = 0f,
                projectedHalfHeightPx = 0f
            )
        }

        val halfFovRad = Math.toRadians((horizontalFovDeg * 0.5f).toDouble())
        val focalPx = (screenWidth * 0.5f) / tan(halfFovRad).toFloat()
        val sx = screenWidth * 0.5f + (viewPos.x / depth) * focalPx
        val sy = screenHeight * 0.5f - (viewPos.y / depth) * focalPx

        val projHalfW = ((DroneBounds.HALF_X * entityScale) / depth) * focalPx
        val projHalfH = ((DroneBounds.HALF_Y * entityScale) / depth) * focalPx

        val onScreen = sx in -projHalfW..(screenWidth + projHalfW) &&
            sy in -projHalfH..(screenHeight + projHalfH)

        return ProjectedPoint(
            isInFront = true,
            isOnScreen = onScreen,
            screenX = sx,
            screenY = sy,
            depth = depth,
            offscreenAngleRad = angleRad,
            projectedHalfWidthPx = projHalfW,
            projectedHalfHeightPx = projHalfH
        )
    }
}
