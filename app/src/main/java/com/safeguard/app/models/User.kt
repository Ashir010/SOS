package com.safeguard.app.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Represents a user in the Safeguard system.
 */
@Serializable
data class User(
    val id: String = "",
    val name: String = "",
    val phone: String = ""
)
