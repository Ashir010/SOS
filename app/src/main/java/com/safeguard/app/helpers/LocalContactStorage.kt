package com.safeguard.app.helpers

import android.content.Context
import android.content.SharedPreferences
import com.safeguard.app.models.EmergencyContact
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class LocalContactStorage(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "safeguard_contacts_prefs"
        private const val KEY_CONTACTS = "emergency_contacts"
    }

    fun saveContacts(contacts: List<EmergencyContact>) {
        val jsonString = Json.encodeToString(contacts)
        prefs.edit().putString(KEY_CONTACTS, jsonString).apply()
    }

    fun getContacts(): List<EmergencyContact> {
        val jsonString = prefs.getString(KEY_CONTACTS, null)
        return if (jsonString != null) {
            try {
                Json.decodeFromString(jsonString)
            } catch (e: Exception) {
                e.printStackTrace()
                emptyList()
            }
        } else {
            emptyList()
        }
    }
}
