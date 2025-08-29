package com.example.ementalcare.ui

import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.ementalcare.R
import com.example.ementalcare.viewmodel.SubscriptionViewModel
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.card.MaterialCardView
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class SubscriptionActivity : AppCompatActivity() {

    private lateinit var toolbar: MaterialToolbar
    private lateinit var cardBasic: MaterialCardView
    private lateinit var cardMonthly: MaterialCardView
    private lateinit var cardYearly: MaterialCardView

    private val vm: SubscriptionViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_subscription)

        // Setup toolbar with back navigation
        toolbar = findViewById(R.id.subscription_toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { onBackPressed() }

        // Subscription plan cards
        cardBasic = findViewById(R.id.card_plan_basic)
        cardMonthly = findViewById(R.id.card_plan_monthly)
        cardYearly = findViewById(R.id.card_plan_yearly)

        cardBasic.setOnClickListener { confirmAndSubscribe("Basic", 7, "Free trial — 7 days") }
        cardMonthly.setOnClickListener { confirmAndSubscribe("Monthly", 30, "Monthly plan — 30 days") }
        cardYearly.setOnClickListener { confirmAndSubscribe("Yearly", 365, "Annual plan — 365 days") }

        // Observe subscription updates
        lifecycleScope.launch {
            vm.subscription.collectLatest { sub ->
                if (sub != null && sub.isActive) {
                    Toast.makeText(this@SubscriptionActivity, "Subscribed: ${sub.planName}", Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
        }
    }

    // Ask confirmation before subscribing
    private fun confirmAndSubscribe(planName: String, durationDays: Int, summary: String) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Confirm Subscription")
            .setMessage("$planName\n\n$summary\n\nProceed to subscribe (simulation)?")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Subscribe") { _, _ ->
                vm.subscribeToPlan(planName, durationDays) { ok, err ->
                    runOnUiThread {
                        if (ok) Toast.makeText(this, "Subscribed to $planName", Toast.LENGTH_SHORT).show()
                        else Toast.makeText(this, "Failed: ${err ?: "unknown"}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .show()
    }
}
