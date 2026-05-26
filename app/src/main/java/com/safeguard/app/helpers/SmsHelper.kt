package com.safeguard.app.helpers

import android.content.Context
import android.location.Location
import android.telephony.SmsManager
import android.util.Log
import com.safeguard.app.models.EmergencyContact

/**
 * Helper class for sending emergency SMS messages.
 */
object SmsHelper {

    private const val TAG = "SmsHelper"

    /**
     * Send SOS SMS to all emergency contacts with the user's location.
     *
     * @param context Application context
     * @param contacts List of emergency contacts to alert
     * @param location Current device location (nullable for offline)
     * @return Number of successfully sent messages
     */
    fun sendSOS(
        context: Context,
        contacts: List<EmergencyContact>,
        location: Location?
    ): Int {
        val locationHelper = LocationHelper(context)
        val mapsLink = if (location != null) {
            locationHelper.generateMapsLink(location.latitude, location.longitude)
        } else {
            "Location unavailable"
        }

        val message = """
            🚨 EMERGENCY ALERT 🚨
            I may be in danger and need immediate assistance.

            📍 Live Location:
            $mapsLink

            Please contact me or emergency services immediately.
        """.trimIndent()
        var successCount = 0

        val smsManager = context.getSystemService(SmsManager::class.java)

        for (contact in contacts) {
            try {
                // Split message if it exceeds SMS character limit
                val parts = smsManager.divideMessage(message)
                if (parts.size > 1) {
                    smsManager.sendMultipartTextMessage(
                        contact.phone, null, parts, null, null
                    )
                } else {
                    smsManager.sendTextMessage(
                        contact.phone, null, message, null, null
                    )
                }
                successCount++
                Log.d(TAG, "SMS sent to ${contact.contactName} (${contact.phone})")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to send SMS to ${contact.contactName}: ${e.message}")
            }
        }

        return successCount
    }

    /**
     * Send a test SOS to a single phone number.
     */
    fun sendTestSOS(context: Context, phoneNumber: String, location: Location?): Boolean {
        return try {
            val locationHelper = LocationHelper(context)
            val mapsLink = if (location != null) {
                locationHelper.generateMapsLink(location.latitude, location.longitude)
            } else {
                "Location unavailable"
            }

            val message = "[TEST] \uD83D\uDEA8 EMERGENCY! I need help. My location: $mapsLink"
            val smsManager = context.getSystemService(SmsManager::class.java)
            smsManager.sendTextMessage(phoneNumber, null, message, null, null)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Test SMS failed: ${e.message}")
            false
        }
    }
}
