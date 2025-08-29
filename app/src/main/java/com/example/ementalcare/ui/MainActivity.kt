package com.example.ementalcare.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.ementalcare.R
import com.example.ementalcare.SupabaseProvider
import com.example.ementalcare.sync.SyncManager
import com.example.ementalcare.utils.Constants
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.FloatingActionButton

class MainActivity : AppCompatActivity() {

    private lateinit var bottomNavigation: BottomNavigationView // bottom nav bar
    private lateinit var fabCrisis: FloatingActionButton        // crisis FAB button
    private lateinit var syncManager: SyncManager               // handles syncing

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Hide status bar
        window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                        View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                        View.SYSTEM_UI_FLAG_FULLSCREEN
                )

        initViews()
        initSupabase()
        setupBottomNavigation()
        setupCrisisFab()

        // Default fragment on launch
        if (savedInstanceState == null) {
            loadFragment(DashboardFragment())
        }
    }

    private fun initViews() {
        bottomNavigation = findViewById(R.id.bottom_navigation)
        fabCrisis = findViewById(R.id.fab_crisis)
    }

    private fun initSupabase() {
        // Create SyncManager with Supabase client
        syncManager = SyncManager(this, SupabaseProvider.client)
    }

    // Setup navigation between fragments
    private fun setupBottomNavigation() {
        bottomNavigation.setOnItemSelectedListener { item ->
            val fragment: Fragment = when (item.itemId) {
                R.id.nav_dashboard -> DashboardFragment()
                R.id.nav_mood      -> MoodFragment()
                R.id.nav_habits    -> HabitsFragment()
                R.id.nav_resources -> ResourcesFragment()
                R.id.nav_profile   -> ProfileFragment()
                else               -> DashboardFragment()
            }
            loadFragment(fragment)
            true
        }
    }

    // Setup crisis support button
    private fun setupCrisisFab() {
        fabCrisis.setOnClickListener {
            showCrisisDialog()
        }
    }

    // Replace fragment in container
    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }

    // Show crisis support dialog
    private fun showCrisisDialog() {
        val options = arrayOf(
            "Suicide Prevention: ${Constants.SUICIDE_PREVENTION_LIFELINE}",
            "Crisis Text Line: ${Constants.CRISIS_TEXT_LINE}",
            "Emergency Services: ${Constants.EMERGENCY_SERVICES}",
            "Mental Health Line: ${Constants.MENTAL_HEALTH_CRISIS_LINE}"
        )

        MaterialAlertDialogBuilder(this, R.style.Theme_EMentalCare_Dialog)
            .setTitle("Crisis Support")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> dialNumber(Constants.SUICIDE_PREVENTION_LIFELINE)
                    1 -> sendSMS(Constants.CRISIS_TEXT_LINE, Constants.CRISIS_TEXT_MESSAGE)
                    2 -> dialNumber(Constants.EMERGENCY_SERVICES)
                    3 -> dialNumber(Constants.MENTAL_HEALTH_CRISIS_LINE)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // Dial a phone number
    private fun dialNumber(phoneNumber: String) {
        val intent = Intent(Intent.ACTION_DIAL).apply {
            data = Uri.parse("tel:$phoneNumber")
        }
        startActivity(intent)
    }

    // Send SMS to crisis line
    private fun sendSMS(number: String, message: String) {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("smsto:$number")
            putExtra("sms_body", message)
        }
        startActivity(intent)
    }

    // Back button returns to dashboard
    override fun onBackPressed() {
        if (bottomNavigation.selectedItemId != R.id.nav_dashboard) {
            bottomNavigation.selectedItemId = R.id.nav_dashboard
        } else {
            super.onBackPressed()
        }
    }

    // Cleanup SyncManager
    override fun onDestroy() {
        super.onDestroy()
        if (::syncManager.isInitialized) {
            syncManager.cleanup()
        }
    }

    // Provide SyncManager to fragments
    fun getSyncManager(): SyncManager = syncManager

    // Provide Supabase client
    fun getSupabaseClient() = SupabaseProvider.client
}
