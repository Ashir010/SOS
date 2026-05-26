package com.safeguard.app.helpers

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Helper to handle emergency haptic feedback.
 */
object VibrationHelper {

    /**
     * Vibrate briefly to indicate a countdown tick.
     */
    fun tick(context: Context) {
        vibrate(context, 100, VibrationEffect.DEFAULT_AMPLITUDE)
    }

    /**
     * Strong vibration for the final countdown second or SOS dispatch.
     */
    fun intense(context: Context) {
        vibrate(context, 500, 255)
    }

    /**
     * Cancel any ongoing vibration.
     */
    fun cancel(context: Context) {
        getVibrator(context).cancel()
    }

    private fun vibrate(context: Context, duration: Long, amplitude: Int) {
        val vibrator = getVibrator(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(duration, amplitude))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(duration)
        }
    }

    private fun getVibrator(context: Context): Vibrator {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            manager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }
}
