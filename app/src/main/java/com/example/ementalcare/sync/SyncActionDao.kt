package com.example.ementalcare.sync

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update

@Dao
interface SyncActionDao {
    @Insert
    suspend fun insertSyncAction(syncAction: SyncAction)

    @Query("SELECT * FROM pending_sync_actions ORDER BY timestamp ASC")
    suspend fun getAllPendingActions(): List<SyncAction>

    @Query("SELECT * FROM pending_sync_actions WHERE entityType = :entityType ORDER BY timestamp ASC")
    suspend fun getPendingActionsByType(entityType: String): List<SyncAction>

    @Delete
    suspend fun deleteSyncAction(syncAction: SyncAction)

    @Query("DELETE FROM pending_sync_actions WHERE id = :id")
    suspend fun deleteSyncActionById(id: Int)

    @Update
    suspend fun updateSyncAction(syncAction: SyncAction)

    @Query("DELETE FROM pending_sync_actions WHERE retryCount > :maxRetries")
    suspend fun deleteFailedActions(maxRetries: Int = 5)

    @Query("SELECT COUNT(*) FROM pending_sync_actions")
    suspend fun getPendingActionsCount(): Int
}