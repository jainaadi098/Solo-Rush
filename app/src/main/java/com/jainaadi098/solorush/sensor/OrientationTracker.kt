package com.jainaadi098.solorush.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import android.view.WindowManager
import com.jainaadi098.solorush.core.Quat
import com.jainaadi098.solorush.core.Vec3
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2

data class CompassLevelSnapshot(
    val headingDeg: Float = 0f,
    val pitchDeg: Float = 0f,
    val rollDeg: Float = 0f,
    val isLevel: Boolean = true
)

/**
 * Tracks phone orientation using TYPE_ROTATION_VECTOR (gravity + compass yaw) with
 * fallback to TYPE_GAME_ROTATION_VECTOR so Start can automatically align the target
 * horizon to the phone's true horizontal level, while manual recenter() still supports
 * mid-game drift correction or lying-down play.
 */
class OrientationTracker(context: Context) : SensorEventListener {

    private val appContext = context.applicationContext
    private val sensorManager =
        appContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val rotationSensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)

    private val rawQuatBuffer = FloatArray(4)

    @Volatile
    private var currentFullQuat: Quat = Quat.IDENTITY

    @Volatile
    private var smoothedFullQuat: Quat = Quat.IDENTITY

    @Volatile
    private var originFullQuat: Quat? = null

    @Volatile
    private var isRegistered: Boolean = false

    @Volatile
    private var hasReading: Boolean = false

    @Volatile
    private var pendingAutoAlign: Boolean = true

    /** Smoothing factor for quaternion slerp (higher = snappier, lower = smoother). */
    private val smoothingAlpha = 0.28f

    val isAvailable: Boolean
        get() = rotationSensor != null

    fun start() {
        val sensor = rotationSensor ?: return
        if (!isRegistered) {
            isRegistered = sensorManager.registerListener(
                this,
                sensor,
                SensorManager.SENSOR_DELAY_GAME
            )
        }
    }

    fun stop() {
        if (isRegistered) {
            sensorManager.unregisterListener(this)
            isRegistered = false
        }
    }

    /**
     * Automatically aligns the target origin to the phone's true horizontal level
     * (gravity-aligned pitch=0, roll=0) along the player's current compass yaw heading.
     * Falls back to raw recenter() if the phone is pointed nearly straight up/down
     * (e.g., lying down staring at the ceiling).
     */
    fun alignToHorizon() {
        if (!hasReading) {
            pendingAutoAlign = true
            return
        }
        val leveled = buildHorizontalOrigin(currentFullQuat)
        originFullQuat = leveled
        smoothedFullQuat = currentFullQuat
        pendingAutoAlign = false
    }

    /**
     * Captures the current phone orientation as the new forward center (0° yaw, 0° pitch).
     * Ideal manual fallback for mid-game sensor drift or lying-down play.
     */
    fun recenter() {
        pendingAutoAlign = false
        if (hasReading) {
            originFullQuat = currentFullQuat
            smoothedFullQuat = currentFullQuat
        } else {
            originFullQuat = null
        }
    }

    /**
     * Returns relative orientation quaternion: qRel = qOrigin^-1 * qCurrent.
     * Lightly smoothed via slerp to eliminate hand shake jitter.
     */
    fun getRelativeQuaternion(): Quat {
        val origin = originFullQuat ?: return Quat.IDENTITY
        return (origin.inverse() * smoothedFullQuat).normalized()
    }

    /**
     * Returns live compass heading (0..359°), true pitch (-90..+90°), and true roll
     * (-90..+90°) relative to true world gravity/horizon.
     */
    fun getCompassLevel(): CompassLevelSnapshot {
        if (!hasReading) return CompassLevelSnapshot()
        val q = smoothedFullQuat
        val lookWorld = q.rotate(Vec3.FORWARD)
        val rightWorld = q.rotate(Vec3.RIGHT)
        val upWorld = q.rotate(Vec3.UP)

        // Android world frame: +X East, +Y North, +Z Up
        val headingRad = atan2(lookWorld.x, lookWorld.y)
        val headingDeg = ((Math.toDegrees(headingRad.toDouble()).toFloat()) + 360f) % 360f
        val pitchDeg = Math.toDegrees(asin(lookWorld.z.coerceIn(-1f, 1f)).toDouble()).toFloat()
        val rollDeg = if (abs(lookWorld.z) > 0.96f) {
            0f
        } else {
            Math.toDegrees(atan2(-rightWorld.z, upWorld.z).toDouble()).toFloat()
        }
        val level = abs(pitchDeg) <= 6f && abs(rollDeg) <= 6f
        return CompassLevelSnapshot(
            headingDeg = headingDeg,
            pitchDeg = pitchDeg,
            rollDeg = rollDeg,
            isLevel = level
        )
    }

    override fun onSensorChanged(event: SensorEvent) {
        val type = event.sensor.type
        if (type != Sensor.TYPE_GAME_ROTATION_VECTOR && type != Sensor.TYPE_ROTATION_VECTOR) {
            return
        }
        SensorManager.getQuaternionFromVector(rawQuatBuffer, event.values)
        val deviceQuat = Quat(
            w = rawQuatBuffer[0],
            x = rawQuatBuffer[1],
            y = rawQuatBuffer[2],
            z = rawQuatBuffer[3]
        ).normalized()

        val displayQuat = Quat.forDisplayRotation(getDisplayRotationCode())
        val fullQuat = (deviceQuat * displayQuat).normalized()

        currentFullQuat = fullQuat
        if (!hasReading) {
            hasReading = true
            smoothedFullQuat = fullQuat
            if (pendingAutoAlign || originFullQuat == null) {
                originFullQuat = buildHorizontalOrigin(fullQuat)
                pendingAutoAlign = false
            }
        } else {
            smoothedFullQuat = Quat.slerp(smoothedFullQuat, fullQuat, smoothingAlpha)
            if (pendingAutoAlign) {
                originFullQuat = buildHorizontalOrigin(fullQuat)
                pendingAutoAlign = false
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // No-op for rotation vector sensors
    }

    @Suppress("DEPRECATION")
    private fun getDisplayRotationCode(): Int {
        return try {
            val wm = appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            wm.defaultDisplay?.rotation ?: Surface.ROTATION_90
        } catch (_: Throwable) {
            Surface.ROTATION_90
        }
    }

    companion object {
        /**
         * Builds a gravity-leveled origin quaternion preserving the current compass yaw
         * (zero pitch, zero roll) in Android's ENU world frame (+Z = Up).
         * If looking nearly straight up/down (lying down), preserves [fullQuat].
         */
        fun buildHorizontalOrigin(fullQuat: Quat): Quat {
            val lookWorld = fullQuat.rotate(Vec3.FORWARD)
            val horizFwd = Vec3(lookWorld.x, lookWorld.y, 0f)
            if (horizFwd.length() < 0.15f) {
                return fullQuat
            }
            val forward = horizFwd.normalized()
            val worldUp = Vec3(0f, 0f, 1f)
            val right = forward.cross(worldUp).normalized()
            val back = -forward
            return Quat.fromBasis(right = right, up = worldUp, back = back)
        }
    }
}
