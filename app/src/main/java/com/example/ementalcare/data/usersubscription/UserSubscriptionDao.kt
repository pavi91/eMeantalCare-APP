// data/usersubscription/UserSubscriptionDao.kt
package com.example.ementalcare.data.usersubscription

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

// DAO for user subscription management
@Dao
interface UserSubscriptionDao {
    @Query("SELECT * FROM user_subscriptions WHERE profile_id = :profileId LIMIT 1")
    fun getSubscriptionForProfileFlow(profileId: String): Flow<UserSubscriptionEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(subscription: UserSubscriptionEntity)

    @Query("UPDATE user_subscriptions SET is_active = 0 WHERE expires_at <= :now")
    suspend fun deactivateExpiredSubscriptions(now: Long)

    @Query("DELETE FROM user_subscriptions WHERE profile_id = :profileId")
    suspend fun deleteByProfileId(profileId: String)

    @Query("SELECT * FROM user_subscriptions")
    fun getAllSubscriptionsFlow(): Flow<List<UserSubscriptionEntity>>
}
