// data/habithistory/HabitHistoryEntity.kt
package com.example.ementalcare.data.habithistory

import androidx.room.Entity
import androidx.room.PrimaryKey

// entity for habit history rows
@Entity(tableName = "habit_history")
data class HabitHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val habitId: Int,
    val date: String // YYYY-MM-DD
)
