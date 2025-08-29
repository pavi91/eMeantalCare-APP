// data/moodhistory/MoodHistoryDao.kt
package com.example.ementalcare.data.moodhistory

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

// DAO for mood history records
@Dao
interface MoodHistoryDao {
    @Insert
    suspend fun insert(history: MoodHistoryEntity)

    @Query("SELECT * FROM mood_history ORDER BY dateTime DESC LIMIT 5")
    fun getRecentMoods(): Flow<List<MoodHistoryEntity>>

    @Query("DELETE FROM mood_history WHERE id = :historyId")
    suspend fun deleteHistoryById(historyId: Int)
}
