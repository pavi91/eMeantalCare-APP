// SyncManager.kt
package com.example.ementalcare.sync

import android.content.Context
import android.util.Log
import com.example.ementalcare.data.AppDatabase
import com.example.ementalcare.data.mood.MoodEntity
import com.example.ementalcare.data.habit.HabitEntity
import com.example.ementalcare.data.user.UserProfileEntity
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class SyncManager(
    private val context: Context,
    private val supabaseClient: SupabaseClient
) {
    private val db by lazy { AppDatabase.getDatabase(context) }
    private val connectivityObserver = NetworkConnectivityObserver(context)
    private val syncScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val _syncStatus = MutableStateFlow(SyncStatus.IDLE)
    val syncStatus: StateFlow<SyncStatus> = _syncStatus.asStateFlow()

    private val _lastSyncTime = MutableStateFlow<Long?>(null)
    val lastSyncTime: StateFlow<Long?> = _lastSyncTime.asStateFlow()

    private var syncJob: Job? = null
    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        private const val TAG = "SyncManager"
        private const val SUPABASE_TAG = "SupabaseCall"
        private const val MAX_RETRY_COUNT = 5
        private const val RETRY_DELAY_MS = 2000L

        const val ENTITY_MOOD = "mood"
        const val ENTITY_HABIT = "habit"
        const val ENTITY_USER_PROFILE = "user_profile"
        const val ENTITY_MOOD_HISTORY = "mood_history"
        const val ENTITY_HABIT_HISTORY = "habit_history"

        const val ACTION_INSERT = "INSERT"
        const val ACTION_UPDATE = "UPDATE"
        const val ACTION_DELETE = "DELETE"
    }

    init {
        observeConnectivity()
    }

    private fun observeConnectivity() {
        syncScope.launch {
            connectivityObserver.observe()
                .filter { it == ConnectivityStatus.Available }
                .collect {
                    Log.d(TAG, "Network available, starting sync...")
                    startSync()
                }
        }
    }

    // --- MOOD ENTITY (with auth checks) ---
    suspend fun saveMoodOffline(moodEntity: MoodEntity) {
        try {
            db.moodDao().insertMood(moodEntity)

            val syncAction = SyncAction(
                entityType = ENTITY_MOOD,
                actionType = ACTION_INSERT,
                entityId = moodEntity.supabaseId ?: "",
                data = json.encodeToString(moodEntity)
            )
            db.syncActionDao().insertSyncAction(syncAction)

            // Only attempt sync if user is authenticated and online
            if (isOnline() && isUserAuthenticated()) {
                Log.d(TAG, "User authenticated and online, starting sync after mood save")
                startSync()
            } else {
                Log.d(TAG, "Mood saved offline - User auth: ${isUserAuthenticated()}, Online: ${isOnline()}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save mood offline", e)
            throw e
        }
    }

    suspend fun updateMoodOffline(moodEntity: MoodEntity) {
        try {
            db.moodDao().updateMood(moodEntity)

            val syncAction = SyncAction(
                entityType = ENTITY_MOOD,
                actionType = ACTION_UPDATE,
                entityId = moodEntity.supabaseId ?: "",
                data = json.encodeToString(moodEntity)
            )
            db.syncActionDao().insertSyncAction(syncAction)

            if (isOnline() && isUserAuthenticated()) {
                Log.d(TAG, "User authenticated and online, starting sync after mood update")
                startSync()
            } else {
                Log.d(TAG, "Mood updated offline - User auth: ${isUserAuthenticated()}, Online: ${isOnline()}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to update mood offline", e)
            throw e
        }
    }

    suspend fun deleteMoodOffline(supabaseId: String) {
        try {
            db.moodDao().deleteMoodBySupabaseId(supabaseId)

            val syncAction = SyncAction(
                entityType = ENTITY_MOOD,
                actionType = ACTION_DELETE,
                entityId = supabaseId,
                data = json.encodeToString(mapOf("supabaseId" to supabaseId))
            )
            db.syncActionDao().insertSyncAction(syncAction)

            if (isOnline() && isUserAuthenticated()) {
                Log.d(TAG, "User authenticated and online, starting sync after mood delete")
                startSync()
            } else {
                Log.d(TAG, "Mood deleted offline - User auth: ${isUserAuthenticated()}, Online: ${isOnline()}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to delete mood offline", e)
            throw e
        }
    }

    // --- HABIT ENTITY (with auth checks and timestamp logic) ---
    suspend fun saveHabitOffline(habitEntity: HabitEntity) {
        try {
            // Ensure timestamp exists and is non-zero
            val withTs = if (habitEntity.timestamp <= 0L)
                habitEntity.copy(timestamp = System.currentTimeMillis())
            else habitEntity

            db.habitDao().insertHabit(withTs)

            val syncAction = SyncAction(
                entityType = ENTITY_HABIT,
                actionType = ACTION_INSERT,
                entityId = withTs.supabaseId ?: "",
                data = json.encodeToString(withTs)
            )
            db.syncActionDao().insertSyncAction(syncAction)

            if (isOnline() && isUserAuthenticated()) {
                Log.d(TAG, "User authenticated and online, starting sync after habit save")
                startSync()
            } else {
                Log.d(TAG, "Habit saved offline - User auth: ${isUserAuthenticated()}, Online: ${isOnline()}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save habit offline", e)
            throw e
        }
    }

    suspend fun updateHabitOffline(habitEntity: HabitEntity) {
        try {
            // Update timestamp to mark modification time
            val withTs = habitEntity.copy(timestamp = System.currentTimeMillis())

            db.habitDao().updateHabit(withTs)

            val syncAction = SyncAction(
                entityType = ENTITY_HABIT,
                actionType = ACTION_UPDATE,
                entityId = withTs.supabaseId ?: "",
                data = json.encodeToString(withTs)
            )
            db.syncActionDao().insertSyncAction(syncAction)

            if (isOnline() && isUserAuthenticated()) {
                Log.d(TAG, "User authenticated and online, starting sync after habit update")
                startSync()
            } else {
                Log.d(TAG, "Habit updated offline - User auth: ${isUserAuthenticated()}, Online: ${isOnline()}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to update habit offline", e)
            throw e
        }
    }

    suspend fun deleteHabitOffline(supabaseId: String) {
        try {
            db.habitDao().deleteHabitBySupabaseId(supabaseId)

            val syncAction = SyncAction(
                entityType = ENTITY_HABIT,
                actionType = ACTION_DELETE,
                entityId = supabaseId,
                data = json.encodeToString(mapOf("supabaseId" to supabaseId))
            )
            db.syncActionDao().insertSyncAction(syncAction)

            if (isOnline() && isUserAuthenticated()) {
                Log.d(TAG, "User authenticated and online, starting sync after habit delete")
                startSync()
            } else {
                Log.d(TAG, "Habit deleted offline - User auth: ${isUserAuthenticated()}, Online: ${isOnline()}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to delete habit offline", e)
            throw e
        }
    }

    // --- SYNC OPERATIONS ---
    suspend fun startSync() {
        if (syncJob?.isActive == true) return

        syncJob = syncScope.launch {
            try {
                _syncStatus.value = SyncStatus.SYNCING

                // Check authentication before starting sync
                try {
                    getCurrentUserId()
                    Log.d(TAG, "Authentication check passed, proceeding with sync")
                } catch (authError: Exception) {
                    Log.w(TAG, "Authentication failed, skipping sync", authError)
                    _syncStatus.value = SyncStatus.ERROR
                    return@launch
                }

                pushPendingActions()
                pullFromSupabase()
                db.syncActionDao().deleteFailedActions(MAX_RETRY_COUNT)
                _syncStatus.value = SyncStatus.SUCCESS
                _lastSyncTime.value = System.currentTimeMillis()
                Log.i(TAG, "Sync completed successfully")
            } catch (e: Exception) {
                Log.e(TAG, "Sync failed", e)
                _syncStatus.value = SyncStatus.ERROR
            }
        }
    }

    private suspend fun pushPendingActions() {
        val pendingActions = db.syncActionDao().getAllPendingActions()
        Log.d(TAG, "Found ${pendingActions.size} pending actions to push")

        for (action in pendingActions) {
            try {
                // Check authentication before each action
                try {
                    getCurrentUserId()
                } catch (authError: Exception) {
                    Log.w(TAG, "Skipping action ${action.id} due to authentication failure", authError)
                    continue
                }

                when (action.entityType) {
                    ENTITY_MOOD -> processMoodAction(action)
                    ENTITY_HABIT -> processHabitAction(action)
                    ENTITY_USER_PROFILE -> processUserProfileAction(action)
                    ENTITY_MOOD_HISTORY -> processMoodHistoryAction(action)
                    ENTITY_HABIT_HISTORY -> processHabitHistoryAction(action)
                }
                db.syncActionDao().deleteSyncAction(action)
                Log.d(TAG, "Successfully processed and deleted action: ${action.id}")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to process action: ${action.id}", e)
                val updatedAction = action.copy(
                    retryCount = action.retryCount + 1,
                    lastError = e.message
                )
                if (updatedAction.retryCount <= MAX_RETRY_COUNT) {
                    db.syncActionDao().updateSyncAction(updatedAction)
                    Log.d(TAG, "Updated retry count for action ${action.id}: ${updatedAction.retryCount}/$MAX_RETRY_COUNT")
                    delay(RETRY_DELAY_MS)
                } else {
                    Log.w(TAG, "Action ${action.id} exceeded max retry count, will be deleted")
                }
            }
        }
    }

    private suspend fun processMoodAction(action: SyncAction) {
        val userId = getCurrentUserId()
        Log.i(SUPABASE_TAG, "Processing mood action - Type: ${action.actionType}, EntityId: ${action.entityId}, UserId: $userId")

        when (action.actionType) {
            ACTION_INSERT -> {
                val moodEntity = json.decodeFromString<MoodEntity>(action.data)
                val supabaseMood = SupabaseMoodEntry(
                    id = moodEntity.supabaseId ?: "",
                    user_id = userId,
                    mood_id = moodEntity.moodId,
                    mood_name = moodEntity.moodName,
                    mood_emoji = moodEntity.moodEmoji,
                    mood_color_res = moodEntity.moodColorRes,
                    note = moodEntity.note,
                    timestamp = moodEntity.timestamp
                )

                Log.d(SUPABASE_TAG, "MOOD INSERT - Calling supabaseClient.from('mood_entries').insert()")
                Log.v(SUPABASE_TAG, "MOOD INSERT - Data: $supabaseMood")

                try {
                    val result = supabaseClient.from("mood_entries").insert(supabaseMood)
                    Log.i(SUPABASE_TAG, "MOOD INSERT - SUCCESS for entityId: ${action.entityId}")
                    Log.v(SUPABASE_TAG, "MOOD INSERT - Response: $result")
                } catch (e: Exception) {
                    Log.e(SUPABASE_TAG, "MOOD INSERT - FAILED for entityId: ${action.entityId}", e)
                    throw e
                }
            }

            ACTION_UPDATE -> {
                val moodEntity = json.decodeFromString<MoodEntity>(action.data)
                val updateData = mapOf(
                    "mood_id" to moodEntity.moodId,
                    "mood_name" to moodEntity.moodName,
                    "mood_emoji" to moodEntity.moodEmoji,
                    "mood_color_res" to moodEntity.moodColorRes,
                    "note" to moodEntity.note,
                    "timestamp" to moodEntity.timestamp
                )

                Log.d(SUPABASE_TAG, "MOOD UPDATE - Calling supabaseClient.from('mood_entries').update()")
                Log.v(SUPABASE_TAG, "MOOD UPDATE - Data: $updateData, Filter: user_id=$userId, id=${action.entityId}")

                try {
                    val result = supabaseClient.from("mood_entries")
                        .update(updateData) {
                            filter {
                                eq("user_id", userId)
                                eq("id", action.entityId)
                            }
                        }
                    Log.i(SUPABASE_TAG, "MOOD UPDATE - SUCCESS for entityId: ${action.entityId}")
                    Log.v(SUPABASE_TAG, "MOOD UPDATE - Response: $result")
                } catch (e: Exception) {
                    Log.e(SUPABASE_TAG, "MOOD UPDATE - FAILED for entityId: ${action.entityId}", e)
                    throw e
                }
            }

            ACTION_DELETE -> {
                Log.d(SUPABASE_TAG, "MOOD DELETE - Calling supabaseClient.from('mood_entries').delete()")
                Log.v(SUPABASE_TAG, "MOOD DELETE - Filter: user_id=$userId, id=${action.entityId}")

                try {
                    val result = supabaseClient.from("mood_entries")
                        .delete {
                            filter {
                                eq("user_id", userId)
                                eq("id", action.entityId)
                            }
                        }
                    Log.i(SUPABASE_TAG, "MOOD DELETE - SUCCESS for entityId: ${action.entityId}")
                    Log.v(SUPABASE_TAG, "MOOD DELETE - Response: $result")
                } catch (e: Exception) {
                    Log.e(SUPABASE_TAG, "MOOD DELETE - FAILED for entityId: ${action.entityId}", e)
                    throw e
                }
            }
        }
    }

    private suspend fun processHabitAction(action: SyncAction) {
        val userId = getCurrentUserId()
        Log.i(SUPABASE_TAG, "Processing habit action - Type: ${action.actionType}, EntityId: ${action.entityId}, UserId: $userId")

        when (action.actionType) {
            ACTION_INSERT -> {
                val habitEntity = json.decodeFromString<HabitEntity>(action.data)
                val supabaseHabit = SupabaseHabitEntry(
                    id = habitEntity.supabaseId ?: "",
                    user_id = userId,
                    name = habitEntity.name,
                    description = habitEntity.description,
                    icon_res = habitEntity.iconRes,
                    is_completed = habitEntity.isCompleted,
                    streak = habitEntity.streak,
                    timestamp = habitEntity.timestamp
                )

                Log.d(SUPABASE_TAG, "HABIT INSERT - Calling supabaseClient.from('habit_entries').insert()")
                Log.v(SUPABASE_TAG, "HABIT INSERT - Data: $supabaseHabit")

                try {
                    val result = supabaseClient.from("habit_entries").insert(supabaseHabit)
                    Log.i(SUPABASE_TAG, "HABIT INSERT - SUCCESS for entityId: ${action.entityId}")
                    Log.v(SUPABASE_TAG, "HABIT INSERT - Response: $result")
                } catch (e: Exception) {
                    Log.e(SUPABASE_TAG, "HABIT INSERT - FAILED for entityId: ${action.entityId}", e)
                    throw e
                }
            }

            ACTION_UPDATE -> {
                val habitEntity = json.decodeFromString<HabitEntity>(action.data)
                val updateData = mapOf(
                    "name" to habitEntity.name,
                    "description" to habitEntity.description,
                    "icon_res" to habitEntity.iconRes,
                    "is_completed" to habitEntity.isCompleted,
                    "streak" to habitEntity.streak,
                    "timestamp" to habitEntity.timestamp
                )

                Log.d(SUPABASE_TAG, "HABIT UPDATE - Calling supabaseClient.from('habit_entries').update()")
                Log.v(SUPABASE_TAG, "HABIT UPDATE - Data: $updateData, Filter: user_id=$userId, id=${action.entityId}")

                try {
                    val result = supabaseClient.from("habit_entries")
                        .update(updateData) {
                            filter {
                                eq("user_id", userId)
                                eq("id", action.entityId)
                            }
                        }
                    Log.i(SUPABASE_TAG, "HABIT UPDATE - SUCCESS for entityId: ${action.entityId}")
                    Log.v(SUPABASE_TAG, "HABIT UPDATE - Response: $result")
                } catch (e: Exception) {
                    Log.e(SUPABASE_TAG, "HABIT UPDATE - FAILED for entityId: ${action.entityId}", e)
                    throw e
                }
            }

            ACTION_DELETE -> {
                Log.d(SUPABASE_TAG, "HABIT DELETE - Calling supabaseClient.from('habit_entries').delete()")
                Log.v(SUPABASE_TAG, "HABIT DELETE - Filter: user_id=$userId, id=${action.entityId}")

                try {
                    val result = supabaseClient.from("habit_entries")
                        .delete {
                            filter {
                                eq("user_id", userId)
                                eq("id", action.entityId)
                            }
                        }
                    Log.i(SUPABASE_TAG, "HABIT DELETE - SUCCESS for entityId: ${action.entityId}")
                    Log.v(SUPABASE_TAG, "HABIT DELETE - Response: $result")
                } catch (e: Exception) {
                    Log.e(SUPABASE_TAG, "HABIT DELETE - FAILED for entityId: ${action.entityId}", e)
                    throw e
                }
            }
        }
    }

    private suspend fun processUserProfileAction(action: SyncAction) {
        val userId = getCurrentUserId()
        Log.i(SUPABASE_TAG, "Processing user profile action - Type: ${action.actionType}, EntityId: ${action.entityId}, UserId: $userId")

        val userEntity = json.decodeFromString<UserProfileEntity>(action.data)
        val supabaseUser = SupabaseUserProfile(
            id = action.entityId,
            user_id = userId,
            name = userEntity.name,
            email = userEntity.email
        )

        if (action.actionType == ACTION_INSERT) {
            Log.d(SUPABASE_TAG, "USER_PROFILE INSERT - Calling supabaseClient.from('user_profiles').insert()")
            Log.v(SUPABASE_TAG, "USER_PROFILE INSERT - Data: $supabaseUser")

            try {
                val result = supabaseClient.from("user_profiles").insert(supabaseUser)
                Log.i(SUPABASE_TAG, "USER_PROFILE INSERT - SUCCESS for entityId: ${action.entityId}")
                Log.v(SUPABASE_TAG, "USER_PROFILE INSERT - Response: $result")
            } catch (e: Exception) {
                Log.e(SUPABASE_TAG, "USER_PROFILE INSERT - FAILED for entityId: ${action.entityId}", e)
                throw e
            }
        } else {
            Log.d(SUPABASE_TAG, "USER_PROFILE UPDATE - Calling supabaseClient.from('user_profiles').update()")
            Log.v(SUPABASE_TAG, "USER_PROFILE UPDATE - Data: $supabaseUser, Filter: id=${action.entityId}")

            try {
                val result = supabaseClient.from("user_profiles")
                    .update(supabaseUser) {
                        filter { eq("id", action.entityId) }
                    }
                Log.i(SUPABASE_TAG, "USER_PROFILE UPDATE - SUCCESS for entityId: ${action.entityId}")
                Log.v(SUPABASE_TAG, "USER_PROFILE UPDATE - Response: $result")
            } catch (e: Exception) {
                Log.e(SUPABASE_TAG, "USER_PROFILE UPDATE - FAILED for entityId: ${action.entityId}", e)
                throw e
            }
        }
    }

    private suspend fun processMoodHistoryAction(action: SyncAction) {
        Log.d(TAG, "Processing mood history action: ${action.actionType}")
        Log.i(SUPABASE_TAG, "MOOD_HISTORY - Action type: ${action.actionType} (Not implemented)")
        // Implement if you have a mood_history table/behaviour
    }

    private suspend fun processHabitHistoryAction(action: SyncAction) {
        Log.d(TAG, "Processing habit history action: ${action.actionType}")
        Log.i(SUPABASE_TAG, "HABIT_HISTORY - Action type: ${action.actionType} (Not implemented)")
        // Implement if you have a habit_history table/behaviour
    }

    private suspend fun pullFromSupabase() {
        val userId = getCurrentUserId()
        Log.i(SUPABASE_TAG, "Starting pull from Supabase for userId: $userId")

        try {
            // Pull Moods
            Log.d(SUPABASE_TAG, "MOOD PULL - Calling supabaseClient.from('mood_entries').select()")
            Log.v(SUPABASE_TAG, "MOOD PULL - Filter: user_id=$userId, Order: timestamp DESC")

            try {
                val moods = supabaseClient.from("mood_entries")
                    .select {
                        filter { eq("user_id", userId) }
                        order("timestamp", Order.DESCENDING)
                    }
                    .decodeList<SupabaseMoodEntry>()

                Log.i(SUPABASE_TAG, "MOOD PULL - SUCCESS - Retrieved ${moods.size} mood entries")
                Log.v(SUPABASE_TAG, "MOOD PULL - Response: $moods")

                moods.forEach { supabaseMood ->
                    Log.v(SUPABASE_TAG, "Processing mood entry: ${supabaseMood.id}")
                    val existingMood = db.moodDao().getMoodBySupabaseId(supabaseMood.id)
                    if (existingMood == null) {
                        val moodEntity = MoodEntity(
                            id = 0, // Room will auto-generate
                            supabaseId = supabaseMood.id,
                            moodId = supabaseMood.mood_id,
                            moodName = supabaseMood.mood_name,
                            moodEmoji = supabaseMood.mood_emoji,
                            moodColorRes = supabaseMood.mood_color_res,
                            note = supabaseMood.note,
                            timestamp = supabaseMood.timestamp ?: System.currentTimeMillis()
                        )
                        db.moodDao().insertMood(moodEntity)
                        Log.v(SUPABASE_TAG, "Inserted new mood: ${supabaseMood.id}")
                    } else {
                        // Optionally update if remote is newer
                        if (supabaseMood.timestamp != null && supabaseMood.timestamp > existingMood.timestamp) {
                            val updated = existingMood.copy(
                                moodId = supabaseMood.mood_id,
                                moodName = supabaseMood.mood_name,
                                moodEmoji = supabaseMood.mood_emoji,
                                moodColorRes = supabaseMood.mood_color_res,
                                note = supabaseMood.note,
                                timestamp = supabaseMood.timestamp
                            )
                            db.moodDao().updateMood(updated)
                            Log.v(SUPABASE_TAG, "Updated existing mood: ${supabaseMood.id}")
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(SUPABASE_TAG, "MOOD PULL - FAILED", e)
                throw e
            }

            // Pull Habits
            Log.d(SUPABASE_TAG, "HABIT PULL - Calling supabaseClient.from('habit_entries').select()")
            Log.v(SUPABASE_TAG, "HABIT PULL - Filter: user_id=$userId, Order: timestamp DESC")

            try {
                val habits = supabaseClient.from("habit_entries")
                    .select {
                        filter { eq("user_id", userId) }
                        order("timestamp", Order.DESCENDING)
                    }
                    .decodeList<SupabaseHabitEntry>()

                Log.i(SUPABASE_TAG, "HABIT PULL - SUCCESS - Retrieved ${habits.size} habit entries")
                Log.v(SUPABASE_TAG, "HABIT PULL - Response: $habits")

                habits.forEach { supabaseHabit ->
                    Log.v(SUPABASE_TAG, "Processing habit entry: ${supabaseHabit.id}")
                    val existingHabit = db.habitDao().getHabitBySupabaseId(supabaseHabit.id)
                    if (existingHabit == null) {
                        val habitEntity = HabitEntity(
                            id = 0, // Room will auto-generate
                            supabaseId = supabaseHabit.id,
                            name = supabaseHabit.name,
                            description = supabaseHabit.description,
                            iconRes = supabaseHabit.icon_res,
                            isCompleted = supabaseHabit.is_completed,
                            streak = supabaseHabit.streak,
                            timestamp = supabaseHabit.timestamp ?: System.currentTimeMillis(),
                        )
                        db.habitDao().insertHabit(habitEntity)
                        Log.v(SUPABASE_TAG, "Inserted new habit: ${supabaseHabit.id}")
                    } else {
                        // Optionally update existing if remote is newer based on timestamp:
                        val remoteTs = supabaseHabit.timestamp ?: 0L
                        if (remoteTs > existingHabit.timestamp) {
                            val updated = existingHabit.copy(
                                name = supabaseHabit.name,
                                description = supabaseHabit.description,
                                iconRes = supabaseHabit.icon_res,
                                isCompleted = supabaseHabit.is_completed,
                                streak = supabaseHabit.streak,
                                timestamp = supabaseHabit.timestamp ?: existingHabit.timestamp,
                            )
                            db.habitDao().updateHabit(updated)
                            Log.v(SUPABASE_TAG, "Updated existing habit: ${supabaseHabit.id}")
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(SUPABASE_TAG, "HABIT PULL - FAILED", e)
                throw e
            }

            Log.i(SUPABASE_TAG, "Pull from Supabase completed successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to pull from Supabase", e)
            Log.e(SUPABASE_TAG, "PULL OPERATION - OVERALL FAILURE", e)
            throw e
        }
    }

    private suspend fun getCurrentUserId(): String {
        Log.d(SUPABASE_TAG, "AUTH - Starting authentication check...")

        try {
            // Method 1: Check current user
            val currentUser = supabaseClient.auth.currentUserOrNull()
            Log.d(SUPABASE_TAG, "AUTH - Current user: ${currentUser?.id}")

            if (currentUser?.id != null) {
                Log.i(SUPABASE_TAG, "AUTH - SUCCESS - UserId: ${currentUser.id}")
                Log.v(SUPABASE_TAG, "AUTH - User details: email=${currentUser.email}, phone=${currentUser.phone}")
                return currentUser.id!!
            }

            // Method 2: Check current session
            Log.d(SUPABASE_TAG, "AUTH - No current user, checking session...")
            val currentSession = supabaseClient.auth.currentSessionOrNull()
            Log.d(SUPABASE_TAG, "AUTH - Current session: ${currentSession?.accessToken?.let { "exists" } ?: "null"}")

            if (currentSession != null) {
                Log.d(SUPABASE_TAG, "AUTH - Session found, attempting to refresh...")
                try {
                    // Method 3: Refresh session
                    val refreshedSession = supabaseClient.auth.refreshCurrentSession()
                    Log.d(SUPABASE_TAG, "AUTH - Session refreshed successfully")

                    val refreshedUser = supabaseClient.auth.currentUserOrNull()
                    if (refreshedUser?.id != null) {
                        Log.i(SUPABASE_TAG, "AUTH - SUCCESS after refresh - UserId: ${refreshedUser.id}")
                        return refreshedUser.id!!
                    }
                } catch (refreshError: Exception) {
                    Log.e(SUPABASE_TAG, "AUTH - Session refresh failed", refreshError)
                }
            }

            // Method 4: Try to restore session from storage
//            Log.d(SUPABASE_TAG, "AUTH - Attempting to restore session from storage...")
//            try {
//                supabaseClient.auth.restoreSession()
//                val restoredUser = supabaseClient.auth.currentUserOrNull()
//                if (restoredUser?.id != null) {
//                    Log.i(SUPABASE_TAG, "AUTH - SUCCESS after restore - UserId: ${restoredUser.id}")
//                    return restoredUser.id!!
//                }
//            } catch (restoreError: Exception) {
//                Log.e(SUPABASE_TAG, "AUTH - Session restore failed", restoreError)
//            }

            // Method 5: Check if we have stored credentials and try silent sign in
            Log.d(SUPABASE_TAG, "AUTH - All methods failed, checking for stored auth...")

            Log.e(SUPABASE_TAG, "AUTH - FAILED - User not authenticated after all attempts")
            throw IllegalStateException("User not authenticated - all authentication methods failed")

        } catch (e: IllegalStateException) {
            // Re-throw auth failures
            throw e
        } catch (e: Exception) {
            Log.e(SUPABASE_TAG, "AUTH - UNEXPECTED ERROR while getting current user", e)
            throw IllegalStateException("Authentication error: ${e.message}", e)
        }
    }

    private fun isUserAuthenticated(): Boolean {
        return try {
            val user = supabaseClient.auth.currentUserOrNull()
            val isAuth = user?.id != null
            Log.d(SUPABASE_TAG, "AUTH CHECK - User authenticated: $isAuth")
            isAuth
        } catch (e: Exception) {
            Log.w(SUPABASE_TAG, "AUTH CHECK - Error checking authentication", e)
            false
        }
    }

    private fun isOnline(): Boolean {
        return connectivityObserver.getCurrentConnectivityStatus() == ConnectivityStatus.Available
    }

    suspend fun getPendingActionsCount(): Int {
        return db.syncActionDao().getPendingActionsCount()
    }

    // Provide both forceSync (correct spelling) and legacy forcSync to avoid breaking callers.
    suspend fun forceSync() {
        Log.d(TAG, "Force sync requested")
        startSync()
    }

    // keep legacy name if other code calls it
    suspend fun forcSync() {
        forceSync()
    }

    fun cleanup() {
        syncJob?.cancel()
        syncScope.cancel()
    }
}

enum class SyncStatus {
    IDLE, SYNCING, SUCCESS, ERROR
}