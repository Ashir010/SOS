package com.safeguard.app

import android.animation.ObjectAnimator
import android.content.Intent
import android.os.Bundle
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.AnimationUtils
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.safeguard.app.databinding.ActivitySosCountdownBinding
import com.safeguard.app.service.SOSForegroundService
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * High-intensity countdown screen before emergency SOS dispatch.
 */
class SOSCountdownActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySosCountdownBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySosCountdownBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupAnimations()
        setupListeners()
        observeService()

        // Start the service if not already running
        val intent = Intent(this, SOSForegroundService::class.java).apply {
            action = SOSForegroundService.ACTION_START_SOS
        }
        startForegroundService(intent)
    }

    private fun setupAnimations() {
        // Pill pulse animation
        val pillPulse = ObjectAnimator.ofFloat(binding.pillStatus, "alpha", 1f, 0.4f, 1f).apply {
            duration = 1000
            repeatCount = ObjectAnimator.INFINITE
            interpolator = AccelerateDecelerateInterpolator()
        }
        pillPulse.start()

        // Background glow pulse (simulated with container scale)
        val scaleX = ObjectAnimator.ofFloat(binding.countdownContainer, "scaleX", 1f, 1.05f, 1f)
        val scaleY = ObjectAnimator.ofFloat(binding.countdownContainer, "scaleY", 1f, 1.05f, 1f)
        scaleX.duration = 1000
        scaleY.duration = 1000
        scaleX.repeatCount = ObjectAnimator.INFINITE
        scaleY.repeatCount = ObjectAnimator.INFINITE
        scaleX.start()
        scaleY.start()
    }

    private fun setupListeners() {
        binding.btnCancel.setOnClickListener {
            val intent = Intent(this, SOSForegroundService::class.java).apply {
                action = SOSForegroundService.ACTION_CANCEL_SOS
            }
            startService(intent)
            finish()
        }
    }

    private fun observeService() {
        lifecycleScope.launch {
            SOSForegroundService.countdownValue.collectLatest { value ->
                binding.tvCountdown.text = value.toString()
                binding.tvTitle.text = "Sending SOS in $value seconds..."
                
                // Progress circle animation
                val progress = (value * 1000)
                ObjectAnimator.ofInt(binding.progressCircle, "progress", binding.progressCircle.progress, progress)
                    .setDuration(1000)
                    .start()

                // Scale pop each second
                binding.tvCountdown.animate().scaleX(1.2f).scaleY(1.2f).setDuration(100).withEndAction {
                    binding.tvCountdown.animate().scaleX(1f).scaleY(1f).setDuration(200).start()
                }.start()
            }
        }

        lifecycleScope.launch {
            SOSForegroundService.locationVerified.collectLatest { verified ->
                if (verified) {
                    binding.ivLocation.setImageResource(R.drawable.ic_check_circle)
                    binding.ivLocation.setColorFilter(getColor(R.color.success_green))
                    binding.tvLocationStatus.text = "Current Location Verified"
                }
            }
        }

        lifecycleScope.launch {
            SOSForegroundService.sosDispatched.collectLatest { dispatched ->
                if (dispatched) {
                    navigateToSuccess()
                }
            }
        }
    }

    private fun navigateToSuccess() {
        startActivity(Intent(this, SOSSentActivity::class.java))
        finish()
    }

    override fun onBackPressed() {
        // Prevent accidental exit during SOS countdown
        // User must click "Cancel" to exit
    }
}
