// sync/SyncManager.kt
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
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

// manager for offline actions + syncing with Supabase
class SyncManager(private val context: Context, private val supabaseClient: SupabaseClient) {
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

    // start observing connectivity to auto-trigger sync
    init { observeConnectivity() }

    // collect network available events and start sync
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

    // save mood locally and enqueue sync action
    suspend fun saveMoodOffline(moodEntity: MoodEntity) {
        try {
            db.moodDao().insertMood(moodEntity)
            val syncAction = SyncAction(entityType = ENTITY_MOOD, actionType = ACTION_INSERT, entityId = moodEntity.supabaseId ?: "", data = json.encodeToString(moodEntity))
            db.syncActionDao().insertSyncAction(syncAction)
            if (isOnline() && isUserAuthenticated()) startSync()
        } catch (e: Exception) { Log.e(TAG, "Failed to save mood offline", e); throw e }
    }

    // update mood locally and enqueue update action
    suspend fun updateMoodOffline(moodEntity: MoodEntity) {
        try {
            db.moodDao().updateMood(moodEntity)
            val syncAction = SyncAction(entityType = ENTITY_MOOD, actionType = ACTION_UPDATE, entityId = moodEntity.supabaseId ?: "", data = json.encodeToString(moodEntity))
            db.syncActionDao().insertSyncAction(syncAction)
            if (isOnline() && isUserAuthenticated()) startSync()
        } catch (e: Exception) { Log.e(TAG, "Failed to update mood offline", e); throw e }
    }

    // delete mood locally and enqueue delete action
    suspend fun deleteMoodOffline(supabaseId: String) {
        try {
            db.moodDao().deleteMoodBySupabaseId(supabaseId)
            val syncAction = SyncAction(entityType = ENTITY_MOOD, actionType = ACTION_DELETE, entityId = supabaseId, data = json.encodeToString(mapOf("supabaseId" to supabaseId)))
            db.syncActionDao().insertSyncAction(syncAction)
            if (isOnline() && isUserAuthenticated()) startSync()
        } catch (e: Exception) { Log.e(TAG, "Failed to delete mood offline", e); throw e }
    }

    // save habit locally (ensure timestamp) and enqueue insert
    suspend fun saveHabitOffline(habitEntity: HabitEntity) {
        try {
            val withTs = if (habitEntity.timestamp <= 0L) habitEntity.copy(timestamp = System.currentTimeMillis()) else habitEntity
            db.habitDao().insertHabit(withTs)
            val syncAction = SyncAction(entityType = ENTITY_HABIT, actionType = ACTION_INSERT, entityId = withTs.supabaseId ?: "", data = json.encodeToString(withTs))
            db.syncActionDao().insertSyncAction(syncAction)
            if (isOnline() && isUserAuthenticated()) startSync()
        } catch (e: Exception) { Log.e(TAG, "Failed to save habit offline", e); throw e }
    }

    // update habit locally (update timestamp) and enqueue update
    suspend fun updateHabitOffline(habitEntity: HabitEntity) {
        try {
            val withTs = habitEntity.copy(timestamp = System.currentTimeMillis())
            db.habitDao().updateHabit(withTs)
            val syncAction = SyncAction(entityType = ENTITY_HABIT, actionType = ACTION_UPDATE, entityId = withTs.supabaseId ?: "", data = json.encodeToString(withTs))
            db.syncActionDao().insertSyncAction(syncAction)
            if (isOnline() && isUserAuthenticated()) startSync()
        } catch (e: Exception) { Log.e(TAG, "Failed to update habit offline", e); throw e }
    }

    // delete habit locally and enqueue delete action
    suspend fun deleteHabitOffline(supabaseId: String) {
        try {
            db.habitDao().deleteHabitBySupabaseId(supabaseId)
            val syncAction = SyncAction(entityType = ENTITY_HABIT, actionType = ACTION_DELETE, entityId = supabaseId, data = json.encodeToString(mapOf("supabaseId" to supabaseId)))
            db.syncActionDao().insertSyncAction(syncAction)
            if (isOnline() && isUserAuthenticated()) startSync()
        } catch (e: Exception) { Log.e(TAG, "Failed to delete habit offline", e); throw e }
    }

    // start sync process (push then pull) if not already running
    suspend fun startSync() {
        if (syncJob?.isActive == true) return
        syncJob = syncScope.launch {
            try {
                _syncStatus.value = SyncStatus.SYNCING
                try { getCurrentUserId(); Log.d(TAG, "Authentication check passed, proceeding with sync") } catch (authError: Exception) { Log.w(TAG, "Authentication failed, skipping sync", authError); _syncStatus.value = SyncStatus.ERROR; return@launch }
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

    // push queued SyncAction items to Supabase with retry handling
    private suspend fun pushPendingActions() {
        val pendingActions = db.syncActionDao().getAllPendingActions()
        Log.d(TAG, "Found ${pendingActions.size} pending actions to push")
        for (action in pendingActions) {
            try {
                try { getCurrentUserId() } catch (authError: Exception) { Log.w(TAG, "Skipping action ${action.id} due to authentication failure", authError); continue }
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
                val updatedAction = action.copy(retryCount = action.retryCount + 1, lastError = e.message)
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

    // process mood sync actions (insert/update/delete)
    private suspend fun processMoodAction(action: SyncAction) {
        val userId = getCurrentUserId()
        Log.i(SUPABASE_TAG, "Processing mood action - Type: ${action.actionType}, EntityId: ${action.entityId}, UserId: $userId")
        when (action.actionType) {
            ACTION_INSERT -> {
                val moodEntity = json.decodeFromString<MoodEntity>(action.data)
                val supabaseMood = SupabaseMoodEntry(id = moodEntity.supabaseId ?: "", user_id = userId, mood_id = moodEntity.moodId, mood_name = moodEntity.moodName, mood_emoji = moodEntity.moodEmoji, mood_color_res = moodEntity.moodColorRes, note = moodEntity.note, timestamp = moodEntity.timestamp)
                try {
                    val result = supabaseClient.from("mood_entries").insert(supabaseMood)
                    Log.i(SUPABASE_TAG, "MOOD INSERT - SUCCESS for entityId: ${action.entityId}")
                } catch (e: Exception) { Log.e(SUPABASE_TAG, "MOOD INSERT - FAILED for entityId: ${action.entityId}", e); throw e }
            }
            ACTION_UPDATE -> {
                val moodEntity = json.decodeFromString<MoodEntity>(action.data)
                val updateData = mapOf("mood_id" to moodEntity.moodId, "mood_name" to moodEntity.moodName, "mood_emoji" to moodEntity.moodEmoji, "mood_color_res" to moodEntity.moodColorRes, "note" to moodEntity.note, "timestamp" to moodEntity.timestamp)
                try {
                    val result = supabaseClient.from("mood_entries").update(updateData) {
                        filter { eq("user_id", userId); eq("id", action.entityId) }
                    }
                    Log.i(SUPABASE_TAG, "MOOD UPDATE - SUCCESS for entityId: ${action.entityId}")
                } catch (e: Exception) { Log.e(SUPABASE_TAG, "MOOD UPDATE - FAILED for entityId: ${action.entityId}", e); throw e }
            }
            ACTION_DELETE -> {
                try {
                    val result = supabaseClient.from("mood_entries").delete {
                        filter { eq("user_id", userId); eq("id", action.entityId) }
                    }
                    Log.i(SUPABASE_TAG, "MOOD DELETE - SUCCESS for entityId: ${action.entityId}")
                } catch (e: Exception) { Log.e(SUPABASE_TAG, "MOOD DELETE - FAILED for entityId: ${action.entityId}", e); throw e }
            }
        }
    }

    // process habit sync actions (insert/update/delete)
    private suspend fun processHabitAction(action: SyncAction) {
        val userId = getCurrentUserId()
        Log.i(SUPABASE_TAG, "Processing habit action - Type: ${action.actionType}, EntityId: ${action.entityId}, UserId: $userId")
        when (action.actionType) {
            ACTION_INSERT -> {
                val habitEntity = json.decodeFromString<HabitEntity>(action.data)
                val supabaseHabit = SupabaseHabitEntry(id = habitEntity.supabaseId ?: "", user_id = userId, name = habitEntity.name, description = habitEntity.description, icon_res = habitEntity.iconRes, is_completed = habitEntity.isCompleted, streak = habitEntity.streak, timestamp = habitEntity.timestamp)
                try {
                    val result = supabaseClient.from("habit_entries").insert(supabaseHabit)
                    Log.i(SUPABASE_TAG, "HABIT INSERT - SUCCESS for entityId: ${action.entityId}")
                } catch (e: Exception) { Log.e(SUPABASE_TAG, "HABIT INSERT - FAILED for entityId: ${action.entityId}", e); throw e }
            }
            ACTION_UPDATE -> {
                val habitEntity = json.decodeFromString<HabitEntity>(action.data)
                val updateData = mapOf("name" to habitEntity.name, "description" to habitEntity.description, "icon_res" to habitEntity.iconRes, "is_completed" to habitEntity.isCompleted, "streak" to habitEntity.streak, "timestamp" to habitEntity.timestamp)
                try {
                    val result = supabaseClient.from("habit_entries").update(updateData) {
                        filter { eq("user_id", userId); eq("id", action.entityId) }
                    }
                    Log.i(SUPABASE_TAG, "HABIT UPDATE - SUCCESS for entityId: ${action.entityId}")
                } catch (e: Exception) { Log.e(SUPABASE_TAG, "HABIT UPDATE - FAILED for entityId: ${action.entityId}", e); throw e }
            }
            ACTION_DELETE -> {
                try {
                    val result = supabaseClient.from("habit_entries").delete {
                        filter { eq("user_id", userId); eq("id", action.entityId) }
                    }
                    Log.i(SUPABASE_TAG, "HABIT DELETE - SUCCESS for entityId: ${action.entityId}")
                } catch (e: Exception) { Log.e(SUPABASE_TAG, "HABIT DELETE - FAILED for entityId: ${action.entityId}", e); throw e }
            }
        }
    }

    // process user profile action (insert/update)
    private suspend fun processUserProfileAction(action: SyncAction) {
        val userId = getCurrentUserId()
        val userEntity = json.decodeFromString<UserProfileEntity>(action.data)
        val supabaseUser = SupabaseUserProfile(id = action.entityId, user_id = userId, name = userEntity.name, email = userEntity.email)
        if (action.actionType == ACTION_INSERT) {
            try { val result = supabaseClient.from("user_profiles").insert(supabaseUser); Log.i(SUPABASE_TAG, "USER_PROFILE INSERT - SUCCESS for entityId: ${action.entityId}") }
            catch (e: Exception) { Log.e(SUPABASE_TAG, "USER_PROFILE INSERT - FAILED for entityId: ${action.entityId}", e); throw e }
        } else {
            try { val result = supabaseClient.from("user_profiles").update(supabaseUser) { filter { eq("id", action.entityId) } }; Log.i(SUPABASE_TAG, "USER_PROFILE UPDATE - SUCCESS for entityId: ${action.entityId}") }
            catch (e: Exception) { Log.e(SUPABASE_TAG, "USER_PROFILE UPDATE - FAILED for entityId: ${action.entityId}", e); throw e }
        }
    }

    // placeholders for history actions (not implemented)
    private suspend fun processMoodHistoryAction(action: SyncAction) { Log.d(TAG, "Processing mood history action: ${action.actionType}") }
    private suspend fun processHabitHistoryAction(action: SyncAction) { Log.d(TAG, "Processing habit history action: ${action.actionType}") }

    // pull latest remote data (moods & habits) and upsert into local DB
    private suspend fun pullFromSupabase() {
        val userId = getCurrentUserId()
        Log.i(SUPABASE_TAG, "Starting pull from Supabase for userId: $userId")
        try {
            try {
                val moods = supabaseClient.from("mood_entries").select { filter { eq("user_id", userId) }; order("timestamp", Order.DESCENDING) }.decodeList<SupabaseMoodEntry>()
                moods.forEach { supabaseMood ->
                    val existingMood = db.moodDao().getMoodBySupabaseId(supabaseMood.id)
                    if (existingMood == null) {
                        val moodEntity = MoodEntity(id = 0, supabaseId = supabaseMood.id, moodId = supabaseMood.mood_id, moodName = supabaseMood.mood_name, moodEmoji = supabaseMood.mood_emoji, moodColorRes = supabaseMood.mood_color_res, note = supabaseMood.note, timestamp = supabaseMood.timestamp ?: System.currentTimeMillis())
                        db.moodDao().insertMood(moodEntity)
                    } else {
                        if (supabaseMood.timestamp != null && supabaseMood.timestamp > existingMood.timestamp) {
                            val updated = existingMood.copy(moodId = supabaseMood.mood_id, moodName = supabaseMood.mood_name, moodEmoji = supabaseMood.mood_emoji, moodColorRes = supabaseMood.mood_color_res, note = supabaseMood.note, timestamp = supabaseMood.timestamp)
                            db.moodDao().updateMood(updated)
                        }
                    }
                }
            } catch (e: Exception) { Log.e(SUPABASE_TAG, "MOOD PULL - FAILED", e); throw e }

            try {
                val habits = supabaseClient.from("habit_entries").select { filter { eq("user_id", userId) }; order("timestamp", Order.DESCENDING) }.decodeList<SupabaseHabitEntry>()
                habits.forEach { supabaseHabit ->
                    val existingHabit = db.habitDao().getHabitBySupabaseId(supabaseHabit.id)
                    if (existingHabit == null) {
                        val habitEntity = HabitEntity(id = 0, supabaseId = supabaseHabit.id, name = supabaseHabit.name, description = supabaseHabit.description, iconRes = supabaseHabit.icon_res, isCompleted = supabaseHabit.is_completed, streak = supabaseHabit.streak, timestamp = supabaseHabit.timestamp ?: System.currentTimeMillis())
                        db.habitDao().insertHabit(habitEntity)
                    } else {
                        val remoteTs = supabaseHabit.timestamp ?: 0L
                        if (remoteTs > existingHabit.timestamp) {
                            val updated = existingHabit.copy(name = supabaseHabit.name, description = supabaseHabit.description, iconRes = supabaseHabit.icon_res, isCompleted = supabaseHabit.is_completed, streak = supabaseHabit.streak, timestamp = supabaseHabit.timestamp ?: existingHabit.timestamp)
                            db.habitDao().updateHabit(updated)
                        }
                    }
                }
            } catch (e: Exception) { Log.e(SUPABASE_TAG, "HABIT PULL - FAILED", e); throw e }

            Log.i(SUPABASE_TAG, "Pull from Supabase completed successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to pull from Supabase", e); throw e
        }
    }

    // return current authenticated user id or throw
    private suspend fun getCurrentUserId(): String {
        try {
            val currentUser = supabaseClient.auth.currentUserOrNull()
            if (currentUser?.id != null) return currentUser.id!!
            val currentSession = supabaseClient.auth.currentSessionOrNull()
            if (currentSession != null) {
                try {
                    supabaseClient.auth.refreshCurrentSession()
                    val refreshedUser = supabaseClient.auth.currentUserOrNull()
                    if (refreshedUser?.id != null) return refreshedUser.id!!
                } catch (refreshError: Exception) { Log.e(SUPABASE_TAG, "AUTH - Session refresh failed", refreshError) }
            }
            throw IllegalStateException("User not authenticated - all authentication methods failed")
        } catch (e: IllegalStateException) { throw e } catch (e: Exception) { throw IllegalStateException("Authentication error: ${e.message}", e) }
    }

    // quick auth check
    private fun isUserAuthenticated(): Boolean {
        return try { supabaseClient.auth.currentUserOrNull()?.id != null } catch (e: Exception) { false }
    }

    // check network via observer
    private fun isOnline(): Boolean = connectivityObserver.getCurrentConnectivityStatus() == ConnectivityStatus.Available

    // return pending actions count
    suspend fun getPendingActionsCount(): Int = db.syncActionDao().getPendingActionsCount()

    // force start sync
    suspend fun forceSync() { Log.d(TAG, "Force sync requested"); startSync() }

    // legacy alias
    suspend fun forcSync() { forceSync() }

    // cleanup coroutine scope
    fun cleanup() { syncJob?.cancel(); syncScope.cancel() }
}

// sync status states
enum class SyncStatus { IDLE, SYNCING, SUCCESS, ERROR }
