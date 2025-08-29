// data/habithistory/HabitHistoryDao.kt
package com.example.ementalcare.data.habithistory

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

// DAO for habit history
@Dao
interface HabitHistoryDao {
    @Insert
    suspend fun insert(history: HabitHistoryEntity)

    @Query("SELECT * FROM habit_history WHERE date = :date ORDER BY id DESC LIMIT 5")
    fun getRecentHabitsForDate(date: String): Flow<List<HabitHistoryEntity>>

    @Query("DELETE FROM habit_history WHERE id = :historyId")
    suspend fun deleteHistoryById(historyId: Int)
}
