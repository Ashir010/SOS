package com.safeguard.app.helpers

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.sqrt

/**
 * Detects vigorous device shaking to trigger SOS.
 *
 * Usage:
 *   val detector = ShakeDetector(context) { onShakeDetected() }
 *   detector.start()   // in onResume
 *   detector.stop()    // in onPause
 */
class ShakeDetector(
    context: Context,
    private val onShakeDetected: () -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    // Shake detection parameters
    private val shakeThreshold = 14.0f      // Force threshold (m/s²)
    private val shakeCountThreshold = 4     // Number of shakes needed
    private val shakeResetTimeMs = 2000L    // Reset window
    private val cooldownMs = 5000L          // Cooldown between triggers

    private var shakeCount = 0
    private var lastShakeTime = 0L
    private var lastTriggerTime = 0L
    private var isRunning = false

    /** Start listening for shake events. */
    fun start() {
        if (!isRunning && accelerometer != null) {
            sensorManager.registerListener(
                this, accelerometer, SensorManager.SENSOR_DELAY_UI
            )
            isRunning = true
        }
    }

    /** Stop listening for shake events. */
    fun stop() {
        if (isRunning) {
            sensorManager.unregisterListener(this)
            isRunning = false
            shakeCount = 0
        }
    }

    override fun onSensorChanged(event: SensorEvent) {
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]

        // Calculate acceleration magnitude (excluding gravity approximation)
        val acceleration = sqrt((x * x + y * y + z * z).toDouble()).toFloat()

        val now = System.currentTimeMillis()

        if (acceleration > shakeThreshold) {
            // Reset count if too much time has passed
            if (now - lastShakeTime > shakeResetTimeMs) {
                shakeCount = 0
            }

            lastShakeTime = now
            shakeCount++

            if (shakeCount >= shakeCountThreshold) {
                // Enforce cooldown to prevent rapid re-triggers
                if (now - lastTriggerTime > cooldownMs) {
                    lastTriggerTime = now
                    shakeCount = 0
                    onShakeDetected()
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Not needed
    }
}
