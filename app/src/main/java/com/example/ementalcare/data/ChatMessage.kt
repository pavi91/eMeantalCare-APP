// ChatMessage.kt
package com.example.ementalcare.data

import kotlinx.serialization.Serializable

// Simple chat message used in UI and local flows
@Serializable
data class ChatMessage(
    val senderId: String,
    val content: String,
    val timestamp: Long = System.currentTimeMillis() // message creation time
)
