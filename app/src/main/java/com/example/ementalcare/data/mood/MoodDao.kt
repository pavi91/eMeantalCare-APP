// data/mood/MoodDao.kt
package com.example.ementalcare.data.mood

import androidx.room.*

// DAO for mood operations
@Dao
interface MoodDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMood(mood: MoodEntity)

    @Update
    suspend fun updateMood(mood: MoodEntity)

    @Delete
    suspend fun deleteMood(mood: MoodEntity)

    @Query("DELETE FROM moods_entries WHERE supabaseId = :supabaseId")
    suspend fun deleteMoodBySupabaseId(supabaseId: String)

    @Query("SELECT * FROM moods_entries")
    suspend fun getAllMoods(): List<MoodEntity>

    @Query("SELECT * FROM moods_entries WHERE id = :id")
    suspend fun getMoodById(id: Int): MoodEntity?

    @Query("SELECT * FROM moods_entries WHERE supabaseId = :supabaseId")
    suspend fun getMoodBySupabaseId(supabaseId: String): MoodEntity?
}
