package com.example.ementalcare.sync

import kotlinx.serialization.Serializable

@Serializable
data class SupabaseMoodEntry(
    val id: String,
    val user_id: String,
    val mood_id: Int,
    val mood_name: String,
    val mood_emoji: String,
    val mood_color_res: Int,
    val note: String,
    val timestamp: Long
)

@Serializable
data class SupabaseHabitEntry(
    val id: String,              // Integer ID for Supabase if using auto-increment
    val user_id: String,
    val name: String,
    val description: String,
    val icon_res: Int,
    val is_completed: Boolean,
    val streak: Int,
    val timestamp: Long
)

@Serializable
data class SupabaseUserProfile(
    val id: String,
    val user_id: String,
    val name: String,
    val email: String
)