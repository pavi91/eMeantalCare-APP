package com.example.ementalcare.data.mood

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable


@Entity(tableName = "moods_entries")
@Serializable
data class MoodEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,          // Local Room DB id

    val supabaseId: String?,  // UUID string for Supabase sync

    val moodId: Int,
    val moodName: String,
    val moodEmoji: String,
    val moodColorRes: Int,
    val note: String,
    val timestamp: Long
)
