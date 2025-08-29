// data/habit/HabitEntity.kt
package com.example.ementalcare.data.habit

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

// Room entity representing a habit row
@Entity(tableName = "habit_entries")
@Serializable
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val supabaseId: String?,
    val name: String,
    val description: String,
    val iconRes: Int,
    val isCompleted: Boolean = false,
    val streak: Int = 0,
    val timestamp: Long
)
