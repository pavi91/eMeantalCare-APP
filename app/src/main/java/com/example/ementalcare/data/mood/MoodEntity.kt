package com.example.ementalcare.data.mood

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "mood_entries")
data class MoodEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val moodId: Int,
    val moodName: String,
    val moodEmoji: String,
    val moodColorRes: Int,
    val note: String,
    val timestamp: Long = System.currentTimeMillis()
)
