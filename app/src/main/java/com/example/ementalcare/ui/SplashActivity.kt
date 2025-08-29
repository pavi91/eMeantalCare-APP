package com.example.ementalcare.ui

import android.animation.ObjectAnimator
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Html
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.ementalcare.R
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class SplashActivity : AppCompatActivity() {

    private companion object {
        const val SPLASH_DURATION = 3000L // Splash screen duration (3s)
    }

    // UI elements
    private lateinit var logoContainer: FrameLayout
    private lateinit var appLogo: ImageView
    private lateinit var sparkleIcon: ImageView
    private lateinit var appTitle: TextView
    private lateinit var appSubtitle: TextView
    private lateinit var loadingText: TextView
    private lateinit var bgCircle1: View
    private lateinit var bgCircle2: View

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        // Fullscreen immersive splash
        window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                        View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                        View.SYSTEM_UI_FLAG_FULLSCREEN
                )

        initViews()       // Bind UI elements
        startAnimations() // Run animations

        // After delay → check saved Supabase session
        Handler(Looper.getMainLooper()).postDelayed({
            val prefs = getSharedPreferences("com.example.ementalcare_preferences", MODE_PRIVATE)
            val rawJson = prefs.getString("sb-yztspeskblhshmumsksk-supabase-co-session", null)

            if (rawJson != null) {
                val decodedJson = Html.fromHtml(rawJson, Html.FROM_HTML_MODE_LEGACY).toString()
                try {
                    val json = JSONObject(decodedJson)
                    val accessToken = json.getString("access_token")
                    val expiresAt = json.getString("expiresAt") // session expiry timestamp

                    // Parse UTC date
                    val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSSSS'Z'", Locale.US)
                    sdf.timeZone = TimeZone.getTimeZone("UTC")
                    val expiryDate = sdf.parse(expiresAt)

                    if (expiryDate != null && expiryDate.after(Date())) {
                        // Session valid → go to Main
                        startActivity(Intent(this, MainActivity::class.java))
                    } else {
                        // Session expired → go to Auth
                        startActivity(Intent(this, AuthActivity::class.java))
                    }
                } catch (e: Exception) {
                    // Parsing failed → go to Auth
                    e.printStackTrace()
                    startActivity(Intent(this, AuthActivity::class.java))
                }
            } else {
                // No saved session → go to Auth
                startActivity(Intent(this, AuthActivity::class.java))
            }

            // End splash with fade animation
            finish()
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)

        }, SPLASH_DURATION)
    }

    // Bind all views from layout
    private fun initViews() {
        logoContainer = findViewById(R.id.logo_container)
        appLogo = findViewById(R.id.app_logo)
        sparkleIcon = findViewById(R.id.sparkle_icon)
        appTitle = findViewById(R.id.app_title)
        appSubtitle = findViewById(R.id.app_subtitle)
        loadingText = findViewById(R.id.loading_text)
        bgCircle1 = findViewById(R.id.bg_circle_1)
        bgCircle2 = findViewById(R.id.bg_circle_2)
    }

    // Start all entry animations
    private fun startAnimations() {
        animateBackgroundCircles()
        animateLogo()
        animateTexts()
        animateSparkle()
        animateLoadingText()
    }

    // Rotate background circles slowly
    private fun animateBackgroundCircles() {
        val rotate1 = ObjectAnimator.ofFloat(bgCircle1, "rotation", 0f, 360f)
        rotate1.duration = 20000
        rotate1.repeatCount = ObjectAnimator.INFINITE
        rotate1.interpolator = LinearInterpolator()
        rotate1.start()

        val rotate2 = ObjectAnimator.ofFloat(bgCircle2, "rotation", 360f, 0f)
        rotate2.duration = 25000
        rotate2.repeatCount = ObjectAnimator.INFINITE
        rotate2.interpolator = LinearInterpolator()
        rotate2.start()
    }

    // Scale & fade in app logo
    private fun animateLogo() {
        logoContainer.scaleX = 0.3f
        logoContainer.scaleY = 0.3f
        logoContainer.alpha = 0f
        logoContainer.animate()
            .scaleX(1f).scaleY(1f).alpha(1f)
            .setDuration(1000)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .setStartDelay(300)
            .start()
    }

    // Slide in app title & subtitle
    private fun animateTexts() {
        appTitle.translationY = 100f
        appTitle.alpha = 0f
        appTitle.animate()
            .translationY(0f).alpha(1f)
            .setDuration(800)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .setStartDelay(800)
            .start()

        appSubtitle.translationY = 80f
        appSubtitle.alpha = 0f
        appSubtitle.animate()
            .translationY(0f).alpha(1f)
            .setDuration(800)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .setStartDelay(1200)
            .start()
    }

    // Bounce & rotate sparkle icon
    private fun animateSparkle() {
        val bounce = ObjectAnimator.ofFloat(sparkleIcon, "translationY", 0f, -20f, 0f)
        bounce.duration = 1500
        bounce.repeatCount = ObjectAnimator.INFINITE
        bounce.interpolator = AccelerateDecelerateInterpolator()
        bounce.startDelay = 1500
        bounce.start()

        val rotate = ObjectAnimator.ofFloat(sparkleIcon, "rotation", 0f, 360f)
        rotate.duration = 3000
        rotate.repeatCount = ObjectAnimator.INFINITE
        rotate.interpolator = LinearInterpolator()
        rotate.startDelay = 1500
        rotate.start()
    }

    // Fade in and update loading text dynamically
    private fun animateLoadingText() {
        loadingText.alpha = 0f
        loadingText.animate()
            .alpha(1f)
            .setDuration(600)
            .setStartDelay(2000)
            .start()

        Handler(Looper.getMainLooper()).postDelayed({
            loadingText.text = "Loading..."
        }, 2200)

        Handler(Looper.getMainLooper()).postDelayed({
            loadingText.text = "Almost ready..."
        }, 2600)
    }
}
