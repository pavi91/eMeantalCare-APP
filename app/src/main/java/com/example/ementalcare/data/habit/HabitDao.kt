// data/habit/HabitDao.kt
package com.example.ementalcare.data.habit

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {
    @Query("SELECT * FROM habit_entries")
    fun getAllHabits(): Flow<List<HabitEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(habit: HabitEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrReplaceHabit(habit: HabitEntity)

    @Update
    suspend fun updateHabit(habit: HabitEntity)

    @Query("SELECT * FROM habit_entries WHERE id = :id")
    suspend fun getHabitById(id: Int): HabitEntity?

    @Query("SELECT * FROM habit_entries WHERE supabaseId = :supabaseId")
    suspend fun getHabitBySupabaseId(supabaseId: String): HabitEntity?

    @Delete
    suspend fun deleteHabit(habit: HabitEntity)

    @Query("DELETE FROM habit_entries WHERE supabaseId = :supabaseId")
    suspend fun deleteHabitBySupabaseId(supabaseId: String)

    // Additional useful queries for sync operations
    @Query("SELECT * FROM habit_entries WHERE supabaseId IS NULL")
    suspend fun getUnSyncedHabits(): List<HabitEntity>

    @Query("SELECT COUNT(*) FROM habit_entries")
    suspend fun getHabitsCount(): Int

    @Query("SELECT * FROM habit_entries WHERE isCompleted = 1")
    suspend fun getCompletedHabits(): List<HabitEntity>

    @Query("SELECT * FROM habit_entries WHERE isCompleted = 0")
    suspend fun getIncompleteHabits(): List<HabitEntity>

    @Query("DELETE FROM habit_entries")
    suspend fun deleteAllHabits()
}