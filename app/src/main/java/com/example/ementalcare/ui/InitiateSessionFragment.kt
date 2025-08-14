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

    private lateinit var btnStartSession: Button
    private lateinit var tvStatus: TextView
    private var currentSessionId: String? = null
    private var sessionChannel: RealtimeChannel? = null
    private val userId: String? by lazy {
        SupabaseProvider.client.auth.currentUserOrNull()?.id
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        btnStartSession = view.findViewById(R.id.btn_start_session)
        tvStatus = view.findViewById(R.id.tv_status)

        if (userId == null) {
            tvStatus.text = "User not authenticated"
            btnStartSession.isEnabled = false
            return
        }

        btnStartSession.setOnClickListener {
            startSession()
        }
    }

    private fun startSession() {
        lifecycleScope.launch {
            tvStatus.text = "Requesting session..."
            val sessionId = SupabaseProvider.requestSession(userId!!)
            if (sessionId != null) {
                currentSessionId = sessionId
                tvStatus.text = "Waiting for counselor..."
                subscribeToAcceptance(sessionId)
            } else {
                tvStatus.text = "Failed to start session"
            }
        }
    }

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
                parentFragmentManager.beginTransaction()
                    .replace(R.id.fragment_container, chatFragment)
                    .addToBackStack(null)
                    .commit()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        lifecycleScope.launch {
            sessionChannel?.unsubscribe()
            sessionChannel = null
        }
    }
}