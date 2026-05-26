package com.safeguard.app

import android.os.*
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import com.safeguard.app.databinding.ActivityFakeCallBinding

/**
 * Fake incoming call screen that simulates an Android phone call.
 * Used as a safety feature to provide an excuse to leave dangerous situations.
 */
class FakeCallActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFakeCallBinding
    private val dismissHandler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Keep screen on and show over lock screen
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
        )

        binding = ActivityFakeCallBinding.inflate(layoutInflater)
        setContentView(binding.root)

        startVibration()
        setupButtons()

        // Auto-dismiss after 30 seconds
        dismissHandler.postDelayed({ finish() }, 30_000L)
    }

    /**
     * Vibrate with a phone ring pattern.
     */
    private fun startVibration() {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = getSystemService(VIBRATOR_MANAGER_SERVICE) as VibratorManager
            manager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(VIBRATOR_SERVICE) as Vibrator
        }

        // Ring pattern: vibrate 1s, pause 1s, repeat
        val pattern = longArrayOf(0, 1000, 1000)
        vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0)) // 0 = repeat from index 0
    }

    /**
     * Stop vibration.
     */
    private fun stopVibration() {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = getSystemService(VIBRATOR_MANAGER_SERVICE) as VibratorManager
            manager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(VIBRATOR_SERVICE) as Vibrator
        }
        vibrator.cancel()
    }

    private fun setupButtons() {
        binding.btnAccept.setOnClickListener {
            stopVibration()
            finish()
        }

        binding.btnDecline.setOnClickListener {
            stopVibration()
            finish()
        }
    }

    override fun onDestroy() {
        stopVibration()
        dismissHandler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    @Deprecated("Use onBackPressedDispatcher")
    override fun onBackPressed() {
        // Prevent dismissing with back button (like a real call)
        // User must use accept or decline
    }
}
