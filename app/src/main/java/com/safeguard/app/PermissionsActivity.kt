package com.safeguard.app

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.safeguard.app.databinding.ActivityPermissionsBinding
import com.safeguard.app.helpers.PreferencesManager

class PermissionsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPermissionsBinding
    private lateinit var preferencesManager: PreferencesManager

    private val requiredPermissions = mutableListOf(
        Manifest.permission.SEND_SMS,
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION,
        Manifest.permission.READ_CONTACTS
    ).apply {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.POST_NOTIFICATIONS)
        }
    }.toTypedArray()

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.entries.all { it.value }
        if (allGranted) {
            completeOnboarding()
        } else {
            showRationaleDialog()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPermissionsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        preferencesManager = PreferencesManager(this)

        setupCards()
        setupListeners()
    }

    private fun setupCards() {
        // SMS Card
        binding.cardSms.ivIcon.setImageResource(R.drawable.ic_sms)
        binding.cardSms.tvTitle.text = "Emergency SMS"
        binding.cardSms.tvDescription.text = "Allows the app to send automated distress messages to your emergency contacts with your live location."

        // Location Card
        binding.cardLocation.ivIcon.setImageResource(R.drawable.ic_location)
        binding.cardLocation.tvTitle.text = "Precise Location"
        binding.cardLocation.tvDescription.text = "Provides first responders with your exact coordinates even if you are unable to speak during an SOS alert."

        // Background Card
        binding.cardBackground.ivIcon.setImageResource(R.drawable.ic_monitor)
        binding.cardBackground.tvTitle.text = "Background Monitor"
        binding.cardBackground.tvDescription.text = "Ensures the SOS trigger stays active and responsive even when your phone is locked or other apps are in use."
    }

    private fun setupListeners() {
        binding.btnGrantPermissions.setOnClickListener {
            permissionLauncher.launch(requiredPermissions)
        }

        binding.btnSkip.setOnClickListener {
            // Still navigate to Main but without setting onboarding as completed
            // so they are prompted again, OR we can set it completed but limited.
            // Requirement says: "Skip onboarding next launch if completed. If clicked: Continue app with limited functionality."
            // We'll mark it completed but they won't have permissions. If they use SOS, MainActivity triggers the prompt again.
            preferencesManager.isOnboardingCompleted = true
            navigateToHome()
        }
    }

    private fun showRationaleDialog() {
        AlertDialog.Builder(this)
            .setTitle("Permissions Required")
            .setMessage("To ensure your safety during an emergency, Safeguard needs these permissions. Without them, core SOS features will not function correctly.\n\nPlease grant them in App Settings if you previously denied them.")
            .setPositiveButton("Open Settings") { _, _ ->
                openAppSettings()
            }
            .setNegativeButton("Cancel") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    private fun openAppSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
        }
        startActivity(intent)
    }

    private fun completeOnboarding() {
        preferencesManager.isOnboardingCompleted = true
        navigateToHome()
    }

    private fun navigateToHome() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
