package com.safeguard.app
 
import android.content.res.ColorStateList

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.annotation.SuppressLint
import android.content.*
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.safeguard.app.adapters.HomeContactAdapter
import com.safeguard.app.databinding.ActivityMainBinding
import com.safeguard.app.helpers.*
import com.safeguard.app.service.SOSService
import kotlinx.coroutines.launch

/**
 * Main dashboard screen with SOS button, status indicators, and bottom navigation.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var locationHelper: LocationHelper
    private var shakeDetector: ShakeDetector? = null

    // SOS long-press tracking
    private val sosHandler = Handler(Looper.getMainLooper())
    private var isSOSPressed = false
    private val SOS_HOLD_DURATION = 2000L

    // SOS completion broadcast receiver
    private val sosReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val success = intent?.getBooleanExtra("success", false) ?: false
            if (success) {
                Toast.makeText(this@MainActivity, R.string.sos_sent_success, Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(this@MainActivity, R.string.sos_sent_failed, Toast.LENGTH_LONG).show()
            }
            updateLastSOSTime()
        }
    }

    private lateinit var homeContactAdapter: HomeContactAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val prefs = PreferencesManager(this)
        if (!prefs.isOnboardingCompleted) {
            startActivity(Intent(this, PermissionsActivity::class.java))
            finish()
            return
        }

        try {
            binding = ActivityMainBinding.inflate(layoutInflater)
            setContentView(binding.root)

            locationHelper = LocationHelper(this)
            homeContactAdapter = HomeContactAdapter()
            binding.rvHomeContacts.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
            binding.rvHomeContacts.adapter = homeContactAdapter

            setupBottomNav()
            setupSOSButton()
            startPulseAnimation()
            updateGpsStatus()
            updateLocation()
            updateContactCount()
            updateLastSOSTime()
            setupShakeDetection()
            
            Toast.makeText(this, "Safeguard Ready", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Boot Error: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    override fun onResume() {
        super.onResume()
        binding.bottomNav.selectedItemId = R.id.nav_home
        updateGpsStatus()
        updateLocation()
        updateContactCount()

        // Register SOS completion receiver
        val filter = IntentFilter("com.safeguard.app.SOS_COMPLETE")
        ContextCompat.registerReceiver(this, sosReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)

        // Resume shake detection if enabled
        val prefs = getSharedPreferences("safeguard_prefs", MODE_PRIVATE)
        if (prefs.getBoolean("shake_enabled", false)) {
            shakeDetector?.start()
        }
    }

    override fun onPause() {
        super.onPause()
        try { unregisterReceiver(sosReceiver) } catch (_: Exception) {}
        shakeDetector?.stop()
    }

    // ────────────────────────────────────────────────────
    //  BOTTOM NAVIGATION
    // ────────────────────────────────────────────────────

    private fun setupBottomNav() {
        binding.bottomNav.selectedItemId = R.id.nav_home

        // Set selected color safely
        val navColor = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.nav_unselected))
        binding.bottomNav.itemIconTintList = navColor
        binding.bottomNav.itemTextColor = navColor

        // Highlight home
        // binding.bottomNav.getOrCreateBadge(R.id.nav_home) // Removed as it's redundant

        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> true
                R.id.nav_contacts -> {
                    startActivity(Intent(this, ContactsActivity::class.java))
                    overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
                    true
                }
                R.id.nav_history -> {
                    startActivity(Intent(this, HistoryActivity::class.java))
                    overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
                    true
                }
                R.id.nav_settings -> {
                    startActivity(Intent(this, SettingsActivity::class.java))
                    overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
                    true
                }
                else -> false
            }
        }
    }

    // ────────────────────────────────────────────────────
    //  SOS BUTTON (Long Press)
    // ────────────────────────────────────────────────────

    @SuppressLint("ClickableViewAccessibility")
    private fun setupSOSButton() {
        binding.btnSOS.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    isSOSPressed = true
                    // Scale down for press feedback
                    binding.btnSOS.animate().scaleX(0.92f).scaleY(0.92f).setDuration(100).start()
                    // Start 2-second countdown
                    sosHandler.postDelayed({
                        if (isSOSPressed) {
                            triggerSOS()
                        }
                    }, SOS_HOLD_DURATION)
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    isSOSPressed = false
                    binding.btnSOS.animate().scaleX(1f).scaleY(1f).setDuration(100).start()
                    sosHandler.removeCallbacksAndMessages(null)
                    true
                }
                else -> false
            }
        }
    }

    /**
     * Trigger the SOS emergency flow.
     */
    private fun triggerSOS() {
        if (!PermissionHelper.hasLocationPermission(this) || !PermissionHelper.hasSmsPermission(this)) {
            Toast.makeText(this, R.string.permission_required, Toast.LENGTH_SHORT).show()
            PermissionHelper.requestAllPermissions(this)
            return
        }

        // Check if there are any contacts
        lifecycleScope.launch {
            val contacts = SupabaseManager.getEmergencyContacts(SupabaseManager.DEMO_USER_ID)
            if (contacts.isEmpty()) {
                Toast.makeText(this@MainActivity, R.string.error_no_contacts, Toast.LENGTH_SHORT).show()
                return@launch
            }

            // Open the high-intensity countdown screen
            val intent = Intent(this@MainActivity, SOSCountdownActivity::class.java)
            startActivity(intent)
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
    }

    // ────────────────────────────────────────────────────
    //  PULSE ANIMATION
    // ────────────────────────────────────────────────────

    private fun startPulseAnimation() {
        // Outer ring pulse
        val outerScaleX = ObjectAnimator.ofFloat(binding.pulseRingOuter, "scaleX", 1f, 1.3f, 1f)
        val outerScaleY = ObjectAnimator.ofFloat(binding.pulseRingOuter, "scaleY", 1f, 1.3f, 1f)
        val outerAlpha = ObjectAnimator.ofFloat(binding.pulseRingOuter, "alpha", 0.3f, 0.0f, 0.3f)

        // Inner ring pulse (slightly delayed effect)
        val innerScaleX = ObjectAnimator.ofFloat(binding.pulseRingInner, "scaleX", 1f, 1.15f, 1f)
        val innerScaleY = ObjectAnimator.ofFloat(binding.pulseRingInner, "scaleY", 1f, 1.15f, 1f)
        val innerAlpha = ObjectAnimator.ofFloat(binding.pulseRingInner, "alpha", 0.5f, 0.15f, 0.5f)

        AnimatorSet().apply {
            playTogether(outerScaleX, outerScaleY, outerAlpha, innerScaleX, innerScaleY, innerAlpha)
            duration = 2000
            interpolator = AccelerateDecelerateInterpolator()
            addListener(object : android.animation.AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: android.animation.Animator) {
                    // Loop continuously
                    start()
                }
            })
            start()
        }
    }

    // ────────────────────────────────────────────────────
    //  UI UPDATES
    // ────────────────────────────────────────────────────

    private fun updateGpsStatus() {
        val isGpsOn = locationHelper.isGpsEnabled()
        binding.tvGpsStatus.text = if (isGpsOn) getString(R.string.gps_active) else getString(R.string.gps_inactive)
        binding.tvGpsStatus.setTextColor(
            ContextCompat.getColor(this, if (isGpsOn) R.color.success_green else R.color.error_red)
        )
    }

    private fun updateLocation() {
        if (!PermissionHelper.hasLocationPermission(this)) {
            binding.tvLocation.text = getString(R.string.location_unavailable)
            return
        }
        lifecycleScope.launch {
            val location = locationHelper.getCurrentLocation()
            if (location != null) {
                val address = locationHelper.getAddressFromLocation(location.latitude, location.longitude)
                binding.tvLocation.text = address
            } else {
                binding.tvLocation.text = getString(R.string.location_unavailable)
            }
        }
    }

    private fun updateContactCount() {
        lifecycleScope.launch {
            try {
                val contacts = SupabaseManager.getEmergencyContacts(SupabaseManager.DEMO_USER_ID)
                val count = contacts.size
                
                // Update adapter
                homeContactAdapter.submitList(contacts)
                
                if (count > 0) {
                    binding.tvContactsCount.text = getString(R.string.contacts_monitored, count)
                    binding.tvStatus.text = getString(R.string.status_protected)
                    binding.tvStatus.setTextColor(ContextCompat.getColor(this@MainActivity, R.color.success_green))
                    binding.statusChip.setBackgroundResource(R.drawable.bg_status_chip)
                } else {
                    binding.tvContactsCount.text = getString(R.string.no_contacts_monitored)
                    binding.tvStatus.text = getString(R.string.status_unprotected)
                    binding.tvStatus.setTextColor(ContextCompat.getColor(this@MainActivity, R.color.error_red))
                    binding.statusChip.setBackgroundResource(R.drawable.bg_status_chip_inactive)
                }
            } catch (_: Exception) {
                binding.tvContactsCount.text = getString(R.string.no_contacts_monitored)
            }
        }
    }

    private fun updateLastSOSTime() {
        val prefs = getSharedPreferences("safeguard_prefs", MODE_PRIVATE)
        val lastTime = prefs.getLong("last_sos_time", 0L)
        if (lastTime == 0L) {
            binding.tvLastSOS.text = getString(R.string.last_sos_never)
        } else {
            val elapsed = System.currentTimeMillis() - lastTime
            val timeAgo = when {
                elapsed < 60_000 -> "Just now"
                elapsed < 3_600_000 -> "${elapsed / 60_000} min ago"
                elapsed < 86_400_000 -> "${elapsed / 3_600_000} hours ago"
                else -> "${elapsed / 86_400_000} days ago"
            }
            binding.tvLastSOS.text = getString(R.string.last_sos, timeAgo)
        }
    }

    // ────────────────────────────────────────────────────
    //  SHAKE DETECTION
    // ────────────────────────────────────────────────────

    private fun setupShakeDetection() {
        shakeDetector = ShakeDetector(this) {
            runOnUiThread { triggerSOS() }
        }
    }
}
