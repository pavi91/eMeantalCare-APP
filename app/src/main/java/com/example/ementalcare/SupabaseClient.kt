package com.example.ementalcare

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.decodeRecord
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class Session(
    val id: String,
    val user_id: String,
    val counselor_id: String? = null,
    val status: String,
    val created_at: String? = null
)

@Serializable
data class Message(
    val id: String? = null,
    val session_id: String,
    val sender_id: String,
    val content: String,
    val created_at: String? = null
)

object SupabaseProvider {
    val client: SupabaseClient by lazy {
        createSupabaseClient(
            supabaseUrl = "https://yztspeskblhshmumsksk.supabase.co",
            supabaseKey = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Inl6dHNwZXNrYmxoc2htdW1za3NrIiwicm9sZSI6ImFub24iLCJpYXQiOjE3NTA2NzI4ODgsImV4cCI6MjA2NjI0ODg4OH0.vyMuOj94ZMMm7ETiW2Q-tiP5_AQFWbdINIXlY3gAUAQ" // Replace with your actual key; use secure storage in production
        ) {
            install(Auth) {
                alwaysAutoRefresh = true
                autoLoadFromStorage = true
            }
            install(Postgrest)
            install(Realtime)
        }
    }

    /**
     * Request a new counseling session
     */
    suspend fun requestSession(userId: String): String? {
        return try {
            val sessionId = UUID.randomUUID().toString()

            client.from("sessions").insert(
                Session(
                    id = sessionId,
                    user_id = userId,
                    status = "pending",
                )
            )

            sessionId
        } catch (e: Exception) {
            e.printStackTrace() // Replace with proper logging in production
            null
        }
    }

    /**
     * Subscribe to session status changes (waiting for counselor acceptance)
     */
    fun subscribeToSessionStatus(sessionId: String, onAccepted: (String) -> Unit) {
        val channel = client.channel("session_updates_$sessionId")

        CoroutineScope(Dispatchers.IO).launch {
            try {
                channel.postgresChangeFlow<PostgresAction.Update>(schema = "public") {
                    table = "sessions"
                    filter("id", FilterOperator.EQ, sessionId)
                }.collect { change ->
                    try {
                        val session = change.decodeRecord<Session>()
                        if (session.status == "active" && session.counselor_id != null) {
                            onAccepted(session.counselor_id)
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // Subscribe within a coroutine since it's a suspend function
        CoroutineScope(Dispatchers.IO).launch {
            try {
                channel.subscribe()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // TODO: Store channel reference for unsubscribe, e.g., channel.unsubscribe() in onDestroy
    }

    /**
     * Load messages for a specific session
     */
    suspend fun getMessages(sessionId: String): List<Message> {
        return try {
            client.from("messages")
                .select {
                    filter {
                        eq("session_id", sessionId)
                    }
                    order(column = "created_at", order = Order.ASCENDING)
                }
                .decodeList<Message>()
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    /**
     * Send a message in a session
     */
    suspend fun sendMessage(sessionId: String, senderId: String, content: String): Boolean {
        return try {
            client.from("messages").insert(
                Message(
                    session_id = sessionId,
                    sender_id = senderId,
                    content = content,

                )
            )
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * Subscribe to new messages in a session
     */
    fun subscribeToMessages(sessionId: String, onNewMessage: (Message) -> Unit) {
        val channel = client.channel("messages_$sessionId")

        CoroutineScope(Dispatchers.IO).launch {
            try {
                channel.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
                    table = "messages"
                    filter("session_id", FilterOperator.EQ, sessionId)
                }.collect { change ->
                    try {
                        val message = change.decodeRecord<Message>()
                        onNewMessage(message)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // Subscribe within a coroutine
        CoroutineScope(Dispatchers.IO).launch {
            try {
                channel.subscribe()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // TODO: Store channel reference for unsubscribe
    }

    /**
     * End a session
     */
    suspend fun endSession(sessionId: String): Boolean {
        return try {
            client.from("sessions")
                .update(
                    update = {
                        this["status"] = "completed"
                    }
                ) {
                    filter {
                        eq("id", sessionId)
                    }
                }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}