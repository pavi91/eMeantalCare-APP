// viewmodel/SubscriptionViewModel.kt
package com.example.ementalcare.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ementalcare.data.AppDatabase
import com.example.ementalcare.data.usersubscription.UserSubscriptionEntity
import com.example.ementalcare.data.user.UserProfileEntity
import com.example.ementalcare.data.user.UserProfileRepository
import com.example.ementalcare.data.usersubscription.UserSubscriptionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

// ViewModel handling subscription state and actions
class SubscriptionViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = UserSubscriptionRepository(application.applicationContext)
    private val profileRepo = UserProfileRepository(AppDatabase.getDatabase(application).userProfileDao())

    private val _subscription = MutableStateFlow<UserSubscriptionEntity?>(null)
    val subscription: StateFlow<UserSubscriptionEntity?> = _subscription

    private var profileId: String? = null

    // init: cleanup expired subscriptions and observe current profile subscription
    init {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            try { repo.deactivateExpiredSubscriptions(now) } catch (_: Throwable) {}
            val profile: UserProfileEntity? = profileRepo.getProfile()
            profileId = profile?.userId
            profileId?.let { pid -> repo.getSubscriptionForProfileFlow(pid).collect { sub -> _subscription.value = sub } }
        }
    }

    // subscribe active profile to plan
    fun subscribeToPlan(planName: String, durationDays: Int, onResult: (Boolean, String?) -> Unit) {
        val pid = profileId
        if (pid.isNullOrBlank()) { onResult(false, "Profile not available"); return }
        viewModelScope.launch {
            try {
                val now = System.currentTimeMillis()
                val expiresAtMillis = now + durationDays * 24L * 60L * 60L * 1000L
                val entity = UserSubscriptionEntity(profileId = pid, planName = planName, startedAt = now, expiresAt = expiresAtMillis, isActive = true)
                repo.upsertSubscription(entity)
                onResult(true, null)
            } catch (t: Throwable) { onResult(false, t.message) }
        }
    }

    // cancel subscription for active profile
    fun cancelSubscription(onResult: (Boolean, String?) -> Unit) {
        val pid = profileId
        if (pid.isNullOrBlank()) { onResult(false, "Profile not available"); return }
        viewModelScope.launch {
            try { repo.cancelSubscription(pid); onResult(true, null) } catch (t: Throwable) { onResult(false, t.message) }
        }
    }

    // refresh expired subscriptions
    fun refreshExpired(onComplete: (() -> Unit)? = null) {
        viewModelScope.launch {
            try { repo.deactivateExpiredSubscriptions(System.currentTimeMillis()) } finally { onComplete?.invoke() }
        }
    }
}
