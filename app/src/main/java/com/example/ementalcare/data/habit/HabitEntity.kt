package com.example.ementalcare.data.habit

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Entity(tableName = "habit_entries")
@Serializable
data class HabitEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,                // Local Room DB id

    val supabaseId: String?,        // UUID string for Supabase sync
    val name: String,
    val description: String,
    val iconRes: Int,
    val isCompleted: Boolean = false,
    val streak: Int = 0,

    // timestamp like MoodEntity -> stores epoch ms (consistent with MoodEntity.timestamp).
    val timestamp: Long


)
