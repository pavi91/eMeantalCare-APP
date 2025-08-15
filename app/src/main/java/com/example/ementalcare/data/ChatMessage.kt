package com.example.ementalcare.data

import kotlinx.serialization.Serializable

@Serializable
data class ChatMessage(
    val senderId: String,
    val content: String,
    val timestamp: Long = System.currentTimeMillis()
)