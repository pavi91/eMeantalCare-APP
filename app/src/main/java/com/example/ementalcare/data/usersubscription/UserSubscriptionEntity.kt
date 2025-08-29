// data/usersubscription/UserSubscriptionEntity.kt
package com.example.ementalcare.data.usersubscription

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

// entity representing user subscription row
@Entity(tableName = "user_subscriptions")
data class UserSubscriptionEntity(
    @PrimaryKey @ColumnInfo(name = "profile_id") val profileId: String,
    @ColumnInfo(name = "plan_name") val planName: String,
    @ColumnInfo(name = "started_at") val startedAt: Long?,
    @ColumnInfo(name = "expires_at") val expiresAt: Long?,
    @ColumnInfo(name = "is_active") val isActive: Boolean = true
)
