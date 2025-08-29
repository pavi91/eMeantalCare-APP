// Message.kt
package com.example.ementalcare.data

import kotlinx.serialization.Serializable

// Network/DB representation of a message (matches remote schema)
@Serializable
data class Message(
    val id: String? = null,
    val session_id: String,
    val sender_id: String,
    val content: String,
    val created_at: String? = null
)
