// SyncAction.kt
package com.example.ementalcare.sync

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

// Stored pending sync action (local queue entry)
@Entity(tableName = "pending_sync_actions")
@Serializable
data class SyncAction(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val entityType: String,     // entity kind e.g. "mood", "habit"
    val actionType: String,     // "INSERT", "UPDATE", "DELETE"
    val entityId: String,       // remote id or local marker
    val data: String,           // JSON payload of the entity
    val timestamp: Long = System.currentTimeMillis(), // enqueue time
    val retryCount: Int = 0,    // attempts made
    val lastError: String? = null
)
