package com.example.ementalcare.ui

import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.ementalcare.R
import com.example.ementalcare.viewmodel.SubscriptionViewModel
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.flow.collectLatest
import java.text.SimpleDateFormat
import java.util.*

class SubscriptionStatusActivity : AppCompatActivity() {

    private val vm: SubscriptionViewModel by viewModels()

    private lateinit var toolbar: MaterialToolbar
    private lateinit var planNameText: TextView
    private lateinit var startedAtText: TextView
    private lateinit var expiresAtText: TextView
    private lateinit var statusText: TextView
    private lateinit var btnCancel: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_subscription_status)

        toolbar = findViewById(R.id.status_toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { onBackPressed() }

        planNameText = findViewById(R.id.text_plan_name)
        startedAtText = findViewById(R.id.text_started_at)
        expiresAtText = findViewById(R.id.text_expires_at)
        statusText = findViewById(R.id.text_status)
        btnCancel = findViewById(R.id.btn_cancel_subscription)

        // Observe subscription StateFlow
        lifecycleScope.launchWhenStarted {
            vm.subscription.collectLatest { sub ->
                if (sub == null) {
                    planNameText.text = "Not subscribed"
                    startedAtText.text = "-"
                    expiresAtText.text = "-"
                    statusText.text = "Inactive"
                    btnCancel.isEnabled = false
                } else {
                    planNameText.text = sub.planName ?: "Unknown plan"
                    val fmt = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

                    // startedAt & expiresAt are Long? (epoch millis). Show '-' when null or zero.
                    val startedMillis = sub.startedAt ?: 0L
                    val expiresMillis = sub.expiresAt ?: 0L

                    startedAtText.text = if (startedMillis > 0L) fmt.format(Date(startedMillis)) else "-"
                    expiresAtText.text = if (expiresMillis > 0L) fmt.format(Date(expiresMillis)) else "-"

                    // active if flagged active and expires in the future
                    val isActive = sub.isActive && expiresMillis > System.currentTimeMillis()
                    statusText.text = if (isActive) "Active" else "Expired"
                    btnCancel.isEnabled = true
                }
            }
        }

        btnCancel.setOnClickListener {
            btnCancel.isEnabled = false
            vm.cancelSubscription { ok, err ->
                runOnUiThread {
                    btnCancel.isEnabled = true
                    if (ok) {
                        finish()
                    } else {
                        Toast.makeText(this, err ?: "Failed to cancel", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }
}
