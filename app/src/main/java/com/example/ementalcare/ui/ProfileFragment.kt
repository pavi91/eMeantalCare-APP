package com.example.ementalcare.ui

import android.content.Intent
import android.os.Bundle
import android.view.*
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.ementalcare.R
import com.example.ementalcare.SupabaseProvider
import com.example.ementalcare.data.AppDatabase
import com.example.ementalcare.data.user.UserProfileEntity
import com.google.android.material.card.MaterialCardView
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch
import io.github.jan.supabase.auth.auth
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

class ProfileFragment : Fragment() {

    private lateinit var userNameText: TextView
    private lateinit var userEmailText: TextView
    private lateinit var settingsCard: MaterialCardView
    private lateinit var privacyCard: MaterialCardView
    private lateinit var logoutBtn: MaterialButton

    private val supabase get() = SupabaseProvider.client
    private val dao by lazy { AppDatabase.getDatabase(requireContext()).userProfileDao() }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View? = inflater.inflate(R.layout.fragment_profile, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        userNameText  = view.findViewById(R.id.user_name_text)
        userEmailText = view.findViewById(R.id.user_email_text)
        settingsCard  = view.findViewById(R.id.settings_card)
        privacyCard   = view.findViewById(R.id.privacy_card)
        logoutBtn     = view.findViewById(R.id.logout_btn)

        // Load and display profile header
        lifecycleScope.launch {
            supabase.auth.currentSessionOrNull()?.user?.let { user ->
                val meta = user.userMetadata
                val remoteName = meta?.get("username")?.jsonPrimitive?.contentOrNull.orEmpty()
                val entity = UserProfileEntity(
                    userId = user.id,
                    name   = remoteName,
                    email  = user.email.orEmpty()
                )
                dao.upsertProfile(entity)
                requireActivity().runOnUiThread {
                    userNameText.text  = entity.name
                    userEmailText.text = entity.email
                }
            }
        }

        settingsCard.setOnClickListener {
            // TODO: launch App Settings
        }
        privacyCard.setOnClickListener {
            // TODO: launch Privacy & Security activity
        }

        logoutBtn.setOnClickListener {
            lifecycleScope.launch {
                try { supabase.auth.signOut() } catch (_: Throwable) {}
                dao.clearProfile()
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
}
