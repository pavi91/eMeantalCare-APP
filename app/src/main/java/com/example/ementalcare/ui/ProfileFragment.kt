package com.example.ementalcare.ui

import android.content.Intent
import android.os.Bundle
import android.view.*
import android.widget.*
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.ementalcare.R
import com.example.ementalcare.SupabaseProvider
import com.example.ementalcare.data.AppDatabase
import com.example.ementalcare.data.user.UserProfileEntity
import com.github.mikephil.charting.utils.Utils
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.contentOrNull


class ProfileFragment : Fragment() {

    private lateinit var userNameText: TextView
    private lateinit var userEmailText: TextView
    private lateinit var editUsername: EditText
    private lateinit var editPassword: EditText
    private lateinit var btnSaveChanges: Button
    private lateinit var settingsCard: View
    private lateinit var privacyCard: View
    private lateinit var logoutBtn: Button

    private val supabase: SupabaseClient get() = SupabaseProvider.client
    private val dao by lazy { AppDatabase.getDatabase(requireContext()).userProfileDao() }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? = inflater.inflate(R.layout.fragment_profile, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // find views
        userNameText    = view.findViewById(R.id.user_name_text)
        userEmailText   = view.findViewById(R.id.user_email_text)
        editUsername    = view.findViewById(R.id.edit_username)
        editPassword    = view.findViewById(R.id.edit_password)
        btnSaveChanges  = view.findViewById(R.id.btn_save_changes)
        settingsCard    = view.findViewById(R.id.settings_card)
        privacyCard     = view.findViewById(R.id.privacy_card)
        logoutBtn       = view.findViewById(R.id.logout_btn)

        // load and display cached profile
        lifecycleScope.launch {
            // 1) get current Supabase user
            val user = supabase.auth.currentSessionOrNull()?.user
            if (user != null) {
                // 2) extract username from metadata (JSON)
                //    supabase.auth.updateUser { data = { "username": newName } }
                //    stores it under user.userMetadata["username"]
                val meta = user.userMetadata
                val remoteName = meta?.get("username")?.jsonPrimitive?.contentOrNull
                    ?: "" // fallback

                // 3) upsert into Room so it persists
                val entity = UserProfileEntity(
                    userId = user.id,
                    name   = remoteName,
                    email  = user.email.orEmpty()
                )
                dao.upsertProfile(entity)

                // 4) display on screen
                userNameText.text  = entity.name
                userEmailText.text = entity.email
                editUsername.setText(entity.name)
            }
        }

        // Save Changes
        btnSaveChanges.setOnClickListener {
            val newName = editUsername.text.toString().trim()
            val newPass = editPassword.text.toString()
            if (newName.isEmpty()) {
                Toast.makeText(requireContext(), "Username cannot be empty", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            lifecycleScope.launch {
                // 1) Update Supabase username
                supabase.auth.updateUser {
                    data = buildJsonObject { put("username", newName) }
                }
                // 2) Update Supabase password if valid
                if (newPass.length >= 6) {
                    supabase.auth.updateUser {
                        password = newPass
                    }
                }
                // 3) Update Room cache
                dao.getProfile()?.let { old ->
                    dao.upsertProfile(old.copy(name = newName))
                }
                // back on main
                requireActivity().runOnUiThread {
                    Toast.makeText(requireContext(), "Profile updated", Toast.LENGTH_SHORT).show()
                    editPassword.text.clear()
                }
            }
        }

        // Settings & Privacy (no changes)
        settingsCard.setOnClickListener { /* TODO */ }
        privacyCard.setOnClickListener { /* TODO */ }

        // Logout
        logoutBtn.setOnClickListener { logout() }
    }

    private fun logout() {
        lifecycleScope.launch {
            // Supabase sign out
            try { supabase.auth.signOut() } catch (_: Throwable) { }
            // clear Room
            dao.clearProfile()
            // navigate
            requireActivity().runOnUiThread {
                startActivity(
                    Intent(requireActivity(), AuthActivity::class.java)
                        .apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK }
                )
                requireActivity().finish()
            }
        }
    }
}
