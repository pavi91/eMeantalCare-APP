// data/usersubscription/UserSubscriptionRepository.kt
package com.example.ementalcare.data.usersubscription

import android.content.Context
import com.example.ementalcare.data.AppDatabase
import kotlinx.coroutines.flow.Flow

// repository wrapping the UserSubscription DAO
class UserSubscriptionRepository(context: Context) {
    private val dao = AppDatabase.getDatabase(context).userSubscriptionDao()

    fun getSubscriptionForProfileFlow(profileId: String): Flow<UserSubscriptionEntity?> =
        dao.getSubscriptionForProfileFlow(profileId)

    suspend fun upsertSubscription(subscription: UserSubscriptionEntity) = dao.upsert(subscription)

    suspend fun deactivateExpiredSubscriptions(now: Long) = dao.deactivateExpiredSubscriptions(System.currentTimeMillis())

    suspend fun cancelSubscription(profileId: String) = dao.deleteByProfileId(profileId)
}
