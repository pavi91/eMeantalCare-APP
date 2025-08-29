package com.example.ementalcare.ui

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.ementalcare.R
import com.example.ementalcare.SupabaseProvider
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.channel
import kotlinx.coroutines.launch

class InitiateSessionFragment : Fragment(R.layout.fragment_initiate_session) {

    private lateinit var btnStartSession: Button   // start session button
    private lateinit var tvStatus: TextView        // status message
    private var currentSessionId: String? = null   // current session ID
    private var sessionChannel: RealtimeChannel? = null // realtime channel for updates
    private val userId: String? by lazy {          // current logged-in user
        SupabaseProvider.client.auth.currentUserOrNull()?.id
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        btnStartSession = view.findViewById(R.id.btn_start_session)
        tvStatus = view.findViewById(R.id.tv_status)

        // Disable session if user not authenticated
        if (userId == null) {
            tvStatus.text = "User not authenticated"
            btnStartSession.isEnabled = false
            return
        }

        // Handle session start button
        btnStartSession.setOnClickListener {
            startSession()
        }
    }

    // Start new session request to Supabase
    private fun startSession() {
        lifecycleScope.launch {
            tvStatus.text = "Requesting session..."
            val sessionId = SupabaseProvider.requestSession(userId!!)
            if (sessionId != null) {
                currentSessionId = sessionId
                tvStatus.text = "Waiting for counselor..."
                subscribeToAcceptance(sessionId) // listen for counselor acceptance
            } else {
                tvStatus.text = "Failed to start session"
            }
        }
    }

    // Listen for counselor acceptance via realtime channel
    private fun subscribeToAcceptance(sessionId: String) {
        sessionChannel = SupabaseProvider.client.channel("session_updates_$sessionId")
        SupabaseProvider.subscribeToSessionStatus(sessionId) { counselorId ->
            requireActivity().runOnUiThread {
                tvStatus.text = "Counselor accepted!"
                val chatFragment = ChatFragment().apply {
                    arguments = Bundle().apply {
                        putString("SESSION_ID", sessionId)
                        putString("USER_ID", userId)
                    }
                }
                // Replace current fragment with chat
                parentFragmentManager.beginTransaction()
                    .replace(R.id.fragment_container, chatFragment)
                    .addToBackStack(null)
                    .commit()
            }
        }
    }

    // Cleanup channel when view destroyed
    override fun onDestroyView() {
        super.onDestroyView()
        lifecycleScope.launch {
            sessionChannel?.unsubscribe()
            sessionChannel = null
        }
    }
}
