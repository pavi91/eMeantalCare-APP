// SyncActionDao.kt
package com.example.ementalcare.sync

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update

// DAO for managing pending sync action queue
@Dao
interface SyncActionDao {

    @Insert
    suspend fun insertSyncAction(syncAction: SyncAction) // enqueue action

    @Query("SELECT * FROM pending_sync_actions ORDER BY timestamp ASC")
    suspend fun getAllPendingActions(): List<SyncAction> // get all queued actions

    @Query("SELECT * FROM pending_sync_actions WHERE entityType = :entityType ORDER BY timestamp ASC")
    suspend fun getPendingActionsByType(entityType: String): List<SyncAction> // filtered queue

    @Delete
    suspend fun deleteSyncAction(syncAction: SyncAction) // remove action by object

    @Query("DELETE FROM pending_sync_actions WHERE id = :id")
    suspend fun deleteSyncActionById(id: Int) // remove action by id

    @Update
    suspend fun updateSyncAction(syncAction: SyncAction) // update retry count / error

    @Query("DELETE FROM pending_sync_actions WHERE retryCount > :maxRetries")
    suspend fun deleteFailedActions(maxRetries: Int = 5) // cleanup exceeded retries

    @Query("SELECT COUNT(*) FROM pending_sync_actions")
    suspend fun getPendingActionsCount(): Int // queue size
}
