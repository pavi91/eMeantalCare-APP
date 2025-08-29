package com.example.ementalcare.data.usersubscription

import android.content.Context
import com.example.ementalcare.data.AppDatabase
import kotlinx.coroutines.flow.Flow

/**
 * Small repository that wraps the Room UserSubscription DAO.
 *
 * Required DAO methods (UserSubscriptionDao) expected by this repo:
 *  - fun getSubscriptionForProfileFlow(profileId: String): Flow<UserSubscriptionEntity?>
 *  - suspend fun upsert(subscription: UserSubscriptionEntity)
 *  - suspend fun deactivateExpiredSubscriptions(now: Long)
 *  - suspend fun deleteByProfileId(profileId: String)
 *
 * If your DAO uses different names, adapt the calls here.
 */
class UserSubscriptionRepository(context: Context) {
    private val db = AppDatabase.getDatabase(context)
    private val dao = db.userSubscriptionDao() // <- ensure this exists in AppDatabase

    fun getSubscriptionForProfileFlow(profileId: String): Flow<UserSubscriptionEntity?> =
        dao.getSubscriptionForProfileFlow(profileId)

    suspend fun upsertSubscription(subscription: UserSubscriptionEntity) {
        dao.upsert(subscription)
    }

    /**
     * Deactivate all subscriptions that have expired up to 'now'.
     * Passes the current epoch millis to the DAO.
     */
    suspend fun deactivateExpiredSubscriptions(now: Long) {
        dao.deactivateExpiredSubscriptions(System.currentTimeMillis())
    }

    suspend fun cancelSubscription(profileId: String) {
        dao.deleteByProfileId(profileId)
    }
}
