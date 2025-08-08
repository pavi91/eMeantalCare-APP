package com.example.ementalcare.data.habit

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val description: String,
    val iconRes: Int,
    val isCompleted: Boolean = false,
    val streak: Int = 0
)
