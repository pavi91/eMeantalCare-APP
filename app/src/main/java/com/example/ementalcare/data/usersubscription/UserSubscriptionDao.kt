package com.example.ementalcare.data.usersubscription

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface UserSubscriptionDao {

    /**
     * Stream the subscription row (nullable) for a given profile id.
     * Emits null if there is no subscription record.
     */
    @Query("SELECT * FROM user_subscriptions WHERE profile_id = :profileId LIMIT 1")
    fun getSubscriptionForProfileFlow(profileId: String): Flow<UserSubscriptionEntity?>

    /**
     * Insert or replace subscription row for a profile.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(subscription: UserSubscriptionEntity)

    /**
     * Mark subscriptions expired at or before `now` (epoch millis) as inactive.
     * Call with System.currentTimeMillis() from repo/viewmodel.
     */
    @Query("UPDATE user_subscriptions SET is_active = 0 WHERE expires_at <= :now")
    suspend fun deactivateExpiredSubscriptions(now: Long)

    /**
     * Remove subscription row for a profile (simulate cancel / local removal).
     */
    @Query("DELETE FROM user_subscriptions WHERE profile_id = :profileId")
    suspend fun deleteByProfileId(profileId: String)

    /**
     * Optional helper: stream all subscriptions (useful for admin / debug).
     */
    @Query("SELECT * FROM user_subscriptions")
    fun getAllSubscriptionsFlow(): Flow<List<UserSubscriptionEntity>>
}
