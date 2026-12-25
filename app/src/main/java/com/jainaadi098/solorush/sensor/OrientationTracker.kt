package com.jainaadi098.solorush.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import android.view.WindowManager
import com.jainaadi098.solorush.core.Quat

/**
 * Tracks phone orientation relative to a captured origin quaternion using
 * TYPE_GAME_ROTATION_VECTOR (immune to indoor magnetic interference and never
 * locked to gravity/horizon, so lying-down play works seamlessly).
 */
class OrientationTracker(context: Context) : SensorEventListener {

    private val appContext = context.applicationContext
    private val sensorManager =
        appContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val rotationSensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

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
     * Captures the current phone orientation as the new forward center (0° yaw, 0° pitch).
     */
    fun recenter() {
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
            if (originFullQuat == null) {
                originFullQuat = fullQuat
            }
        } else {
            smoothedFullQuat = Quat.slerp(smoothedFullQuat, fullQuat, smoothingAlpha)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // No-op for game rotation vector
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
}
