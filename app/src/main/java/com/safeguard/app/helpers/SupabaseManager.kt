package com.safeguard.app.helpers

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.gotrue.Auth
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import com.safeguard.app.models.EmergencyContact
import com.safeguard.app.models.SOSLog
import com.safeguard.app.models.User

/**
 * Singleton Supabase client for all backend operations.
 */
object SupabaseManager {

    private const val SUPABASE_URL = "https://jsbywrtqwlwsshfqjkyd.supabase.co"
    private const val SUPABASE_KEY = "sb_publishable_wTUWdcpxaj38UvlutxkGjg_WUczw7_v"

    // Demo user ID — replace with real auth when login is implemented
    const val DEMO_USER_ID = "00000000-0000-0000-0000-000000000001"

    val client: SupabaseClient by lazy {
        createSupabaseClient(
            supabaseUrl = SUPABASE_URL,
            supabaseKey = SUPABASE_KEY
        ) {
            install(Postgrest)
            install(Auth)
        }
    }

    // ────────────────────────────────────────────────────
    //  USER OPERATIONS
    // ────────────────────────────────────────────────────

    /** Fetch the current user profile. */
    suspend fun getUser(userId: String): User? {
        return try {
            client.from("users")
                .select { 
                    filter { 
                        eq("id", userId) 
                    } 
                }
                .decodeSingleOrNull<User>()
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /** Update user profile (name and phone). */
    suspend fun updateUser(user: User): Boolean {
        return try {
            client.from("users")
                .update(user) { 
                    filter { 
                        eq("id", user.id) 
                    } 
                }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    // ────────────────────────────────────────────────────
    //  EMERGENCY CONTACTS
    // ────────────────────────────────────────────────────

    /** Fetch all emergency contacts for a user. */
    suspend fun getEmergencyContacts(userId: String): List<EmergencyContact> {
        return try {
            client.from("emergency_contacts")
                .select { 
                    filter { 
                        eq("user_id", userId) 
                    } 
                }
                .decodeList<EmergencyContact>()
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    /** Add a new emergency contact. */
    suspend fun addEmergencyContact(contact: EmergencyContact): Boolean {
        return try {
            client.from("emergency_contacts").insert(contact)
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /** Delete an emergency contact by ID. */
    suspend fun deleteEmergencyContact(id: String): Boolean {
        return try {
            client.from("emergency_contacts")
                .delete { 
                    filter { 
                        eq("id", id) 
                    } 
                }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    // ────────────────────────────────────────────────────
    //  SOS LOGS
    // ────────────────────────────────────────────────────

    /** Log an SOS event. */
    suspend fun logSOSEvent(log: SOSLog): Boolean {
        return try {
            client.from("sos_logs").insert(log)
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /** Fetch SOS history for a user, newest first. */
    suspend fun getSOSHistory(userId: String): List<SOSLog> {
        return try {
            client.from("sos_logs")
                .select {
                    filter { 
                        eq("user_id", userId) 
                    }
                    order("timestamp", Order.DESCENDING)
                }
                .decodeList<SOSLog>()
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }
}
