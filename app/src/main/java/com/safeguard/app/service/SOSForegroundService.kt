package com.safeguard.app.service

import android.app.Service
import android.content.Intent
import android.os.*
import android.util.Log
import com.safeguard.app.helpers.*
import com.safeguard.app.models.SOSLog
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Instant

/**
 * High-intensity foreground service for the SOS countdown and dispatch.
 */
class SOSForegroundService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var countdownTimer: CountDownTimer? = null
    
    companion object {
        private const val TAG = "SOSForegroundService"
        const val ACTION_START_SOS = "com.safeguard.app.ACTION_START_SOS"
        const val ACTION_CANCEL_SOS = "com.safeguard.app.ACTION_CANCEL_SOS"
        const val NOTIFICATION_ID = 999
        
        private val _countdownValue = MutableStateFlow(5)
        val countdownValue: StateFlow<Int> = _countdownValue.asStateFlow()

        private val _locationVerified = MutableStateFlow(false)
        val locationVerified: StateFlow<Boolean> = _locationVerified.asStateFlow()
        
        private val _sosDispatched = MutableStateFlow(false)
        val sosDispatched: StateFlow<Boolean> = _sosDispatched.asStateFlow()
    }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createNotificationChannel(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_SOS -> startSOSFlow()
            ACTION_CANCEL_SOS -> cancelSOSFlow()
        }
        return START_STICKY
    }

    private fun startSOSFlow() {
        _sosDispatched.value = false
        _countdownValue.value = 5
        _locationVerified.value = false
        
        val notification = NotificationHelper.buildSOSNotification(
            this, "Emergency SOS Active", "Preparing to send alerts in 5 seconds..."
        )
        startForeground(NOTIFICATION_ID, notification)

        startCountdown()
        fetchLocation()
    }

    private fun startCountdown() {
        countdownTimer?.cancel()
        countdownTimer = object : CountDownTimer(5000, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val seconds = (millisUntilFinished / 1000).toInt() + 1
                _countdownValue.value = seconds
                VibrationHelper.tick(this@SOSForegroundService)
                updateNotification(seconds)
            }

            override fun onFinish() {
                _countdownValue.value = 0
                VibrationHelper.intense(this@SOSForegroundService)
                dispatchSOS()
            }
        }.start()
    }

    private fun updateNotification(seconds: Int) {
        val notification = NotificationHelper.buildSOSNotification(
            this, "Emergency SOS Active", "Sending alerts in $seconds seconds..."
        )
        val manager = getSystemService(NOTIFICATION_SERVICE) as android.app.NotificationManager
        manager.notify(NOTIFICATION_ID, notification)
    }

    private fun fetchLocation() {
        serviceScope.launch {
            val locationHelper = LocationHelper(this@SOSForegroundService)
            val location = locationHelper.getCurrentLocation()
            if (location != null) {
                _locationVerified.value = true
            }
        }
    }

    private fun dispatchSOS() {
        serviceScope.launch {
            try {
                val locationHelper = LocationHelper(this@SOSForegroundService)
                val location = locationHelper.getCurrentLocation()
                
                // 1. Get contacts
                val contacts = SupabaseManager.getEmergencyContacts(SupabaseManager.DEMO_USER_ID)
                
                // 2. Send SMS
                if (contacts.isNotEmpty()) {
                    SmsHelper.sendSOS(this@SOSForegroundService, contacts, location)
                }

                // 3. Log to Supabase
                if (location != null) {
                    val log = SOSLog(
                        userId = SupabaseManager.DEMO_USER_ID,
                        latitude = location.latitude,
                        longitude = location.longitude,
                        timestamp = Instant.now().toString()
                    )
                    SupabaseManager.logSOSEvent(log)
                }

                _sosDispatched.value = true
                stopForeground(STOP_FOREGROUND_DETACH)
                stopSelf()
            } catch (e: Exception) {
                Log.e(TAG, "SOS Dispatch failed: ${e.message}")
            }
        }
    }

    private fun cancelSOSFlow() {
        countdownTimer?.cancel()
        VibrationHelper.cancel(this)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        countdownTimer?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }
}
