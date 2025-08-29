package com.example.ementalcare.data.usersubscription

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date

/**
 * Local representation of a user's subscription.
 * Matches the supabase table: user_subscriptions
 */
@Entity(tableName = "user_subscriptions")
data class UserSubscriptionEntity(
    @PrimaryKey
    @ColumnInfo(name = "profile_id")
    val profileId: String,             // uuid of profile, PK

    @ColumnInfo(name = "plan_name")
    val planName: String,

    @ColumnInfo(name = "started_at")
    val startedAt: Long?,

    @ColumnInfo(name = "expires_at")
    val expiresAt: Long?,

    @ColumnInfo(name = "is_active")
    val isActive: Boolean = true
)
