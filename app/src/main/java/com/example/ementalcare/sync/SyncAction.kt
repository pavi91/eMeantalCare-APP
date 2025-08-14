package com.example.ementalcare.sync

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Entity(tableName = "pending_sync_actions")
@Serializable
data class SyncAction(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val entityType: String, // "mood", "habit", "user_profile", etc.
    val actionType: String, // "INSERT", "UPDATE", "DELETE"
    val entityId: String, // UUID or local ID
    val data: String, // JSON serialized entity data
    val timestamp: Long = System.currentTimeMillis(),
    val retryCount: Int = 0,
    val lastError: String? = null
)