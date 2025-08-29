// ui/ChatFragment.kt
package com.example.ementalcare.ui

import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.ImageButton
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.ementalcare.R
import com.example.ementalcare.SupabaseProvider
import com.example.ementalcare.adapters.ChatAdapter
import com.example.ementalcare.data.ChatMessage
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

// Fragment for chat session UI and sending/receiving messages
class ChatFragment : Fragment(R.layout.fragment_chat) {

    private lateinit var rvMessages: RecyclerView
    private lateinit var etMessage: EditText
    private lateinit var btnSend: ImageButton
    private lateinit var adapter: ChatAdapter

    private var sessionId: String? = null
    private var userId: String? = null

    // bind views, subscribe to messages and handle send
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        rvMessages = view.findViewById(R.id.rv_messages)
        etMessage = view.findViewById(R.id.et_message)
        btnSend = view.findViewById(R.id.btn_send)

        sessionId = arguments?.getString("SESSION_ID")
        userId = arguments?.getString("USER_ID")

        adapter = ChatAdapter(userId ?: "")
        rvMessages.layoutManager = LinearLayoutManager(requireContext())
        rvMessages.adapter = adapter

        sessionId?.let { sid ->
            SupabaseProvider.subscribeToMessages(sid) { message ->
                requireActivity().runOnUiThread {
                    adapter.addMessage(ChatMessage(message.sender_id, message.content))
                    rvMessages.scrollToPosition(adapter.itemCount - 1)
                }
            }
        }

        btnSend.setOnClickListener {
            val msg = etMessage.text.toString().trim()
            if (msg.isNotEmpty() && sessionId != null && userId != null) {
                lifecycleScope.launch {
                    SupabaseProvider.sendMessage(sessionId!!, userId!!, msg)
                    etMessage.text.clear()
                }
            }
        }
    }
}
