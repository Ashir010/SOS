package com.safeguard.app.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Represents a logged SOS event with location and timestamp.
 */
@Serializable
data class SOSLog(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val timestamp: String = ""
)
