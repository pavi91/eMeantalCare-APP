package com.example.ementalcare.ui

import android.content.Intent
import android.os.Bundle
import android.view.*
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.ementalcare.R
import com.example.ementalcare.SupabaseProvider
import com.example.ementalcare.data.AppDatabase
import com.example.ementalcare.data.user.UserProfileEntity
import com.example.ementalcare.data.usersubscription.UserSubscriptionRepository
import com.google.android.material.card.MaterialCardView
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import io.github.jan.supabase.auth.auth
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.util.*

class ProfileFragment : Fragment() {

    private lateinit var userNameText: TextView
    private lateinit var userEmailText: TextView
    private lateinit var settingsCard: MaterialCardView
    private lateinit var privacyCard: MaterialCardView
    private lateinit var logoutBtn: MaterialButton

    private var subscribeCard: MaterialCardView? = null
    private var subscribeInnerText: TextView? = null

    // Repository that provides Flow<Subscription?> for a profile id
    private val subRepo by lazy { UserSubscriptionRepository(requireContext()) }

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
        subscribeCard  = view.findViewById(R.id.subscribe_btn)
        subscribeInnerText = subscribeCard?.findViewById(R.id.subscribe_text)

        // Default state
        subscribeCard?.isEnabled = true
        subscribeInnerText?.text = getString(R.string.subscribe)

        // Load and display profile header (from Supabase session if available; otherwise from local DB).
        lifecycleScope.launch {
            val currentUser = supabase.auth.currentSessionOrNull()?.user
            if (currentUser != null) {
                // Use Supabase session user
                val meta = currentUser.userMetadata
                val remoteName = meta?.get("username")?.jsonPrimitive?.contentOrNull.orEmpty()
                val entity = UserProfileEntity(
                    userId = currentUser.id,
                    name   = remoteName,
                    email  = currentUser.email.orEmpty()
                )
                // Persist locally
                withContext(Dispatchers.IO) { dao.upsertProfile(entity) }

                // Update UI
                withContext(Dispatchers.Main) {
                    userNameText.text  = entity.name
                    userEmailText.text = entity.email
                    subscribeCard?.isEnabled = true
                }

                // Start observing subscription for this profile id
                observeSubscription(entity.userId)

            } else {
                // No current session — try to load cached profile from Room
                val cached = withContext(Dispatchers.IO) { dao.getProfile() }
                if (cached != null) {
                    withContext(Dispatchers.Main) {
                        userNameText.text  = cached.name
                        userEmailText.text = cached.email
                        subscribeCard?.isEnabled = true
                    }
                    observeSubscription(cached.userId)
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
                withContext(Dispatchers.IO) { dao.clearProfile() }
                withContext(Dispatchers.Main) {
                    startActivity(
                        Intent(requireActivity(), AuthActivity::class.java)
                            .apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK }
                    )
                    requireActivity().finish()
                }
            }
        }
    }

    /**
     * Observe subscription state for [profileId] and update UI accordingly.
     * Uses repeatOnLifecycle so the flow is collected only while fragment is STARTED.
     */
    private fun observeSubscription(profileId: String) {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                subRepo.getSubscriptionForProfileFlow(profileId).collect { sub ->
                    val now = System.currentTimeMillis()
                    val expiresMillis: Long = when (val exp = sub?.expiresAt) {
                        is Date -> exp.time
                        is Long -> exp
                        is Number -> exp.toLong()
                        is String -> exp.toLongOrNull() ?: 0L
                        else -> 0L
                    }
                    val isActive = (sub?.isActive == true) && (expiresMillis > now)

                    withContext(Dispatchers.Main) {
                        if (isActive) {
                            // Active subscription — simple label and action (no dates)
                            subscribeInnerText?.text = getString(R.string.subscribed)
                            subscribeCard?.isEnabled = true
                            subscribeCard?.setOnClickListener {
                                startActivity(Intent(requireContext(), SubscriptionStatusActivity::class.java))
                            }
                        } else {
                            // Not active — show subscribe
                            subscribeInnerText?.text = getString(R.string.subscribe)
                            subscribeCard?.isEnabled = true
                            subscribeCard?.setOnClickListener {
                                startActivity(Intent(requireContext(), SubscriptionActivity::class.java))
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        subscribeCard = null
        subscribeInnerText = null
    }
}
