package com.safeguard.app.service

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.*
import androidx.core.app.NotificationCompat
import com.safeguard.app.MainActivity
import com.safeguard.app.R
import com.safeguard.app.helpers.LocationHelper
import com.safeguard.app.helpers.SmsHelper
import com.safeguard.app.helpers.SupabaseManager
import com.safeguard.app.models.SOSLog
import kotlinx.coroutines.*
import java.time.Instant

/**
 * Foreground service that handles the SOS emergency flow:
 * 1. Vibrates the phone with SOS pattern
 * 2. Gets current GPS location
 * 3. Sends SMS to all emergency contacts
 * 4. Logs the event to Supabase
 */
class SOSService : Service() {

    companion object {
        const val CHANNEL_ID = "sos_channel"
        const val NOTIFICATION_ID = 101
        const val ACTION_START_SOS = "com.safeguard.app.START_SOS"
        const val ACTION_STOP_SOS = "com.safeguard.app.STOP_SOS"
    }

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private lateinit var locationHelper: LocationHelper

    override fun onCreate() {
        super.onCreate()
        locationHelper = LocationHelper(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_SOS -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                } else {
                    @Suppress("DEPRECATION")
                    stopForeground(true)
                }
                stopSelf()
            }
            else -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(NOTIFICATION_ID, buildNotification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
                } else {
                    startForeground(NOTIFICATION_ID, buildNotification())
                }
                vibrateSOSPattern()
                executeSOS()
            }
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    /**
     * Execute the full SOS sequence.
     */
    private fun executeSOS() {
        serviceScope.launch {
            try {
                // 1. Get current location
                val location = locationHelper.getCurrentLocation()

                // 2. Fetch emergency contacts from Supabase
                val contacts = SupabaseManager.getEmergencyContacts(
                    SupabaseManager.DEMO_USER_ID
                )

                // 3. Send SMS to all contacts
                if (contacts.isNotEmpty()) {
                    SmsHelper.sendSOS(this@SOSService, contacts, location)
                }

                // 4. Log the SOS event to Supabase
                if (location != null) {
                    val log = SOSLog(
                        userId = SupabaseManager.DEMO_USER_ID,
                        latitude = location.latitude,
                        longitude = location.longitude,
                        timestamp = Instant.now().toString()
                    )
                    SupabaseManager.logSOSEvent(log)
                }

                // 5. Save last SOS timestamp locally
                saveLastSOSTime()

                // 6. Broadcast completion
                val broadcastIntent = Intent("com.safeguard.app.SOS_COMPLETE")
                broadcastIntent.putExtra("success", true)
                sendBroadcast(broadcastIntent)

            } catch (e: Exception) {
                e.printStackTrace()
                val broadcastIntent = Intent("com.safeguard.app.SOS_COMPLETE")
                broadcastIntent.putExtra("success", false)
                sendBroadcast(broadcastIntent)
            } finally {
                // Auto-stop after completion
                delay(2000)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                } else {
                    @Suppress("DEPRECATION")
                    stopForeground(true)
                }
                stopSelf()
            }
        }
    }

    /**
     * Vibrate with the international SOS Morse code pattern:
     * 3 short, 3 long, 3 short (···−−−···)
     */
    private fun vibrateSOSPattern() {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            manager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }

        // Pattern: pause, short, pause, short, pause, short, pause, long, pause, long, pause, long, pause, short, pause, short, pause, short
        val pattern = longArrayOf(
            0, 150, 100, 150, 100, 150, 200,    // ···
            400, 200, 400, 200, 400, 200,         // −−−
            150, 100, 150, 100, 150                // ···
        )
        vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
    }

    /**
     * Save the last SOS timestamp to SharedPreferences.
     */
    private fun saveLastSOSTime() {
        getSharedPreferences("safeguard_prefs", MODE_PRIVATE)
            .edit()
            .putLong("last_sos_time", System.currentTimeMillis())
            .apply()
    }

    /**
     * Create the notification channel for the foreground service.
     */
    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.sos_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = getString(R.string.sos_channel_desc)
            enableVibration(false) // We handle vibration manually
        }
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    /**
     * Build the foreground notification.
     */
    private fun buildNotification(): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.sos_notification_title))
            .setContentText(getString(R.string.sos_notification_text))
            .setSmallIcon(R.drawable.ic_sos_notification)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setColor(getColor(R.color.primary_red))
            .build()
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
