package com.jainaadi098.solorush.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class MovementSnapshot(
    val bobOffsetX: Float = 0f,
    val bobOffsetY: Float = 0f,
    val movementSpread: Float = 0f,
    val activityLevel: Float = 0f
)

/**
 * Tracks walking and hand motion via Sensor.TYPE_LINEAR_ACCELERATION (no
 * ACTIVITY_RECOGNITION permission needed) to drive smooth figure-8 weapon bob
 * and subtle crosshair expansion.
 */
class MovementTracker(context: Context) : SensorEventListener {

    private val sensorManager =
        context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelSensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)

    @Volatile
    private var isRegistered: Boolean = false

    @Volatile
    private var smoothedIntensity: Float = 0f

    private var bobPhase: Float = 0f

    fun start() {
        val sensor = accelSensor ?: return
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
        smoothedIntensity = 0f
    }

    fun sample(deltaSec: Float): MovementSnapshot {
        // Gentle idle decay
        smoothedIntensity = (smoothedIntensity - deltaSec * 0.9f).coerceAtLeast(0f)
        val activity = smoothedIntensity.coerceIn(0f, 1f)

        // Smooth figure-8 phase speed scales up with walking motion
        val freq = 1.6f + activity * 6.2f
        bobPhase += deltaSec * freq

        val ampX = 5f + activity * 14f
        val ampY = 3.5f + activity * 11f
        val bobX = sin(bobPhase) * ampX
        val bobY = sin(bobPhase * 2f) * ampY * 0.5f + cos(bobPhase * 0.7f) * 2f

        return MovementSnapshot(
            bobOffsetX = bobX,
            bobOffsetY = bobY,
            movementSpread = activity * 14f,
            activityLevel = activity
        )
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_LINEAR_ACCELERATION) return
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        val mag = sqrt(x * x + y * y + z * z)
        // Map typical hand-shake / walking acceleration magnitude [0.6..6.5 m/s^2] to [0..1]
        val normalized = ((mag - 0.55f) / 5.5f).coerceIn(0f, 1f)
        if (normalized > smoothedIntensity) {
            smoothedIntensity = smoothedIntensity * 0.55f + normalized * 0.45f
        } else {
            smoothedIntensity = smoothedIntensity * 0.94f + normalized * 0.06f
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // No-op
    }
}
