package com.example.ementalcare

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

class ProfileFragment : Fragment() {

    private lateinit var userNameText: TextView
    private lateinit var userEmailText: TextView
    private lateinit var settingsCard: MaterialCardView
    private lateinit var privacyCard: MaterialCardView
    private lateinit var logoutBtn: MaterialButton

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_profile, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        initViews(view)
        setupProfile()
        setupClickListeners()
    }

    private fun initViews(view: View) {
        userNameText = view.findViewById(R.id.user_name_text)
        userEmailText = view.findViewById(R.id.user_email_text)
        settingsCard = view.findViewById(R.id.settings_card)
        privacyCard = view.findViewById(R.id.privacy_card)
        logoutBtn = view.findViewById(R.id.logout_btn)
    }

    private fun setupProfile() {
        // TODO: Load user data from preferences/database
        userNameText.text = "John Doe"
        userEmailText.text = "john.doe@example.com"
    }

    private fun setupClickListeners() {
        settingsCard.setOnClickListener {
            // Navigate to settings
        }

        privacyCard.setOnClickListener {
            // Navigate to privacy settings
        }

        logoutBtn.setOnClickListener {
            logout()
        }
    }

    private fun logout() {
        // Clear user session
        val sharedPrefs = requireActivity().getSharedPreferences("eMentalCare", 0)
        sharedPrefs.edit().putBoolean("is_logged_in", false).apply()

        // Navigate back to auth
        val intent = Intent(requireActivity(), AuthActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        requireActivity().finish()
    }
}