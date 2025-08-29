// data/mood/MoodEntity.kt
package com.example.ementalcare.data.mood

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

// Room entity for mood entries
@Entity(tableName = "moods_entries")
@Serializable
data class MoodEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val supabaseId: String?,
    val moodId: Int,
    val moodName: String,
    val moodEmoji: String,
    val moodColorRes: Int,
    val note: String,
    val timestamp: Long
)
