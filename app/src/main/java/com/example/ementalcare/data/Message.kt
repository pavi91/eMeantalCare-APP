package com.example.ementalcare.data

import kotlinx.serialization.Serializable


@Serializable
data class Message(
    val id: String? = null,
    val session_id: String,
    val sender_id: String,
    val content: String,
    val created_at: String? = null
)
