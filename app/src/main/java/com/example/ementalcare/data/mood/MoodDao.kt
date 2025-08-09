package com.example.ementalcare.data.mood

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query

@Dao
interface MoodDao {
    @Insert
    suspend fun insertMood(moodEntity: MoodEntity)

    @Query("SELECT * FROM mood_entries ORDER BY timestamp DESC")
    suspend fun getAllMoods(): List<MoodEntity>

    @Delete
    suspend fun deleteMood(moodEntity: MoodEntity)

    @Query("DELETE FROM mood_entries WHERE id = :id")
    suspend fun deleteMoodById(id: Int)
}
