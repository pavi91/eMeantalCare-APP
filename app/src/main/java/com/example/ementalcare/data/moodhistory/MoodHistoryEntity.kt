// data/moodhistory/MoodHistoryEntity.kt
package com.example.ementalcare.data.moodhistory

import androidx.room.Entity
import androidx.room.PrimaryKey

// entity for mood_history table
@Entity(tableName = "mood_history")
data class MoodHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val moodId: Int,
    val dateTime: Long
)
