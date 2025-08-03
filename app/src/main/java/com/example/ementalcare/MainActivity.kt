package com.example.ementalcare


import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.FloatingActionButton


import com.example.ementalcare.ui.mood.MoodFragment

class MainActivity : AppCompatActivity() {

    private lateinit var bottomNavigation: BottomNavigationView
    private lateinit var fabCrisis: FloatingActionButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Hide status bar for immersive experience
        window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                        View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                        View.SYSTEM_UI_FLAG_FULLSCREEN
                )

        initViews()
        setupBottomNavigation()
        setupCrisisFab()

        // Load default fragment
        if (savedInstanceState == null) {
            loadFragment(DashboardFragment())
        }
    }

    private fun initViews() {
        bottomNavigation = findViewById(R.id.bottom_navigation)
        fabCrisis = findViewById(R.id.fab_crisis)
    }

    private fun setupBottomNavigation() {
        bottomNavigation.setOnItemSelectedListener { item ->
            val fragment = when (item.itemId) {
                R.id.nav_dashboard -> DashboardFragment()
                R.id.nav_mood -> MoodFragment()
                R.id.nav_habits -> HabitsFragment()
                R.id.nav_resources -> ResourcesFragment()
                R.id.nav_profile -> ProfileFragment()
                else -> DashboardFragment()
            }
            loadFragment(fragment)
            true
        }
    }

    private fun setupCrisisFab() {
        fabCrisis.setOnClickListener {
            showCrisisDialog()
        }
    }

    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }

    private fun showCrisisDialog() {
        val crisisOptions = arrayOf(
            "National Suicide Prevention Lifeline: 988",
            "Crisis Text Line: Text HOME to 741741",
            "Emergency Services: 911",
            "Mental Health Crisis Line: 1-800-950-NAMI"
        )

        MaterialAlertDialogBuilder(this, R.style.Theme_EMentalCare_Dialog)
            .setTitle("Crisis Support")
            .setMessage("If you're in crisis, please reach out for immediate help:")
            .setItems(crisisOptions) { _, which ->
                when (which) {
                    0 -> dialNumber("988")
                    1 -> sendSMS("741741", "HOME")
                    2 -> dialNumber("911")
                    3 -> dialNumber("1-800-950-6264")
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun dialNumber(phoneNumber: String) {
        val intent = Intent(Intent.ACTION_DIAL).apply {
            data = Uri.parse("tel:$phoneNumber")
        }
        startActivity(intent)
    }

    private fun sendSMS(number: String, message: String) {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("smsto:$number")
            putExtra("sms_body", message)
        }
        startActivity(intent)
    }

    override fun onBackPressed() {
        // If not on dashboard, go to dashboard first
        if (bottomNavigation.selectedItemId != R.id.nav_dashboard) {
            bottomNavigation.selectedItemId = R.id.nav_dashboard
        } else {
            super.onBackPressed()
        }
    }
}