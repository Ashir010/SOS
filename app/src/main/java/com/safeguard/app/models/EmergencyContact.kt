package com.safeguard.app.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Represents an emergency contact linked to a user.
 */
@Serializable
data class EmergencyContact(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    @SerialName("contact_name") val contactName: String = "",
    val phone: String = "",
    val verified: Boolean = false,
    @SerialName("created_at") val createdAt: String = ""
)
