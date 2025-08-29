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

class SubscriptionViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = UserSubscriptionRepository(application.applicationContext)
    private val profileRepo = UserProfileRepository(
        AppDatabase.getDatabase(application).userProfileDao()
    )

    // Exposed current subscription for the active profile (null when none)
    private val _subscription = MutableStateFlow<UserSubscriptionEntity?>(null)
    val subscription: StateFlow<UserSubscriptionEntity?> = _subscription

    // currently bound profile id (loaded on init)
    private var profileId: String? = null

    init {
        viewModelScope.launch {
            // ensure expired subscriptions are cleaned up on startup
            // DAO/repo method expects a 'now' parameter (epoch millis)
            val now = System.currentTimeMillis()
            try {
                repo.deactivateExpiredSubscriptions(now)
            } catch (_: Throwable) {
                // ignore for now, repository/DAO may implement differently in your codebase
            }

            // load active local profile
            val profile: UserProfileEntity? = profileRepo.getProfile() // suspend
            profileId = profile?.userId

            profileId?.let { pid ->
                // observe the sub for this profile
                repo.getSubscriptionForProfileFlow(pid).collect { sub ->
                    _subscription.value = sub
                }
            }
        }
    }

    /**
     * Subscribe the current profile to a plan.
     * durationDays: number of days the plan lasts (used to compute expiresAt).
     */
    fun subscribeToPlan(planName: String, durationDays: Int, onResult: (Boolean, String?) -> Unit) {
        val pid = profileId
        if (pid.isNullOrBlank()) {
            onResult(false, "Profile not available")
            return
        }
        viewModelScope.launch {
            try {
                val now = System.currentTimeMillis()
                val expiresAtMillis = now + durationDays * 24L * 60L * 60L * 1000L
                val entity = UserSubscriptionEntity(
                    profileId = pid,
                    planName = planName,
                    startedAt = now,           // store epoch millis
                    expiresAt = expiresAtMillis, // store epoch millis
                    isActive = true
                )
                repo.upsertSubscription(entity)
                onResult(true, null)
            } catch (t: Throwable) {
                onResult(false, t.message)
            }
        }
    }

    fun cancelSubscription(onResult: (Boolean, String?) -> Unit) {
        val pid = profileId
        if (pid.isNullOrBlank()) {
            onResult(false, "Profile not available")
            return
        }
        viewModelScope.launch {
            try {
                repo.cancelSubscription(pid)
                onResult(true, null)
            } catch (t: Throwable) {
                onResult(false, t.message)
            }
        }
    }

    /**
     * Force refresh / check expired (can be called from UI or MainActivity onStart).
     */
    fun refreshExpired(onComplete: (() -> Unit)? = null) {
        viewModelScope.launch {
            try {
                repo.deactivateExpiredSubscriptions(System.currentTimeMillis())
            } finally {
                onComplete?.invoke()
            }
        }
    }
}
