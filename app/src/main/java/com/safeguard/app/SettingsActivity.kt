package com.safeguard.app

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.safeguard.app.databinding.ActivitySettingsBinding
import com.safeguard.app.helpers.LocationHelper
import com.safeguard.app.helpers.PermissionHelper
import com.safeguard.app.helpers.SmsHelper
import com.safeguard.app.helpers.SupabaseManager
import com.safeguard.app.models.User
import kotlinx.coroutines.launch

/**
 * Settings screen with profile editing, safety toggles, and quick actions.
 */
class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        loadProfile()
        setupToggles()
        setupQuickActions()
        setupSaveProfile()
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationOnClickListener { finish() }
    }

    /**
     * Load user profile from Supabase.
     */
    private fun loadProfile() {
        lifecycleScope.launch {
            val user = SupabaseManager.getUser(SupabaseManager.DEMO_USER_ID)
            if (user != null) {
                binding.etName.setText(user.name)
                binding.etPhone.setText(user.phone)
            }
        }
    }

    /**
     * Setup toggle switches from SharedPreferences.
     */
    private fun setupToggles() {
        val prefs = getSharedPreferences("safeguard_prefs", MODE_PRIVATE)

        binding.switchShake.isChecked = prefs.getBoolean("shake_enabled", false)
        binding.switchCountdown.isChecked = prefs.getBoolean("countdown_enabled", false)

        binding.switchShake.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("shake_enabled", isChecked).apply()
            val msg = if (isChecked) "Shake detection enabled" else "Shake detection disabled"
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        }

        binding.switchCountdown.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("countdown_enabled", isChecked).apply()
        }
    }

    /**
     * Setup fake call and test SOS buttons.
     */
    private fun setupQuickActions() {
        // Fake Call
        binding.btnFakeCall.setOnClickListener {
            startActivity(Intent(this, FakeCallActivity::class.java))
        }

        // Test SOS
        binding.btnTestSOS.setOnClickListener {
            if (!PermissionHelper.hasSmsPermission(this) || !PermissionHelper.hasLocationPermission(this)) {
                Toast.makeText(this, R.string.permission_required, Toast.LENGTH_SHORT).show()
                PermissionHelper.requestAllPermissions(this)
                return@setOnClickListener
            }

            val phone = binding.etPhone.text.toString().trim()
            if (phone.isEmpty()) {
                Toast.makeText(this, "Please enter your phone number first", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            lifecycleScope.launch {
                val locationHelper = LocationHelper(this@SettingsActivity)
                val location = locationHelper.getCurrentLocation()
                val success = SmsHelper.sendTestSOS(this@SettingsActivity, phone, location)
                runOnUiThread {
                    if (success) {
                        Toast.makeText(this@SettingsActivity, "Test SOS sent to $phone", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this@SettingsActivity, R.string.sos_sent_failed, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    /**
     * Save profile changes to Supabase.
     */
    private fun setupSaveProfile() {
        binding.btnSaveProfile.setOnClickListener {
            val name = binding.etName.text.toString().trim()
            val phone = binding.etPhone.text.toString().trim()

            if (name.isEmpty() || phone.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            lifecycleScope.launch {
                val user = User(
                    id = SupabaseManager.DEMO_USER_ID,
                    name = name,
                    phone = phone
                )
                val success = SupabaseManager.updateUser(user)
                runOnUiThread {
                    if (success) {
                        Toast.makeText(this@SettingsActivity, "Profile saved", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this@SettingsActivity, R.string.error_generic, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }
}
