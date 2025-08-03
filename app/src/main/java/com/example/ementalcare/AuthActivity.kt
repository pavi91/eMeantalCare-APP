package com.example.ementalcare

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.CheckBox
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.exceptions.BadRequestRestException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

import com.example.ementalcare.utils.SessionManager


class AuthActivity : AppCompatActivity() {

    // Views
    private lateinit var btnBack: ImageButton
    private lateinit var tabLogin: TextView
    private lateinit var tabSignup: TextView
    private lateinit var loginForm: LinearLayout
    private lateinit var signupForm: LinearLayout

    // Login form views
    private lateinit var loginEmailLayout: TextInputLayout
    private lateinit var loginPasswordLayout: TextInputLayout
    private lateinit var loginEmail: TextInputEditText
    private lateinit var loginPassword: TextInputEditText
    private lateinit var btnLogin: MaterialButton
    private lateinit var forgotPassword: TextView

    // Signup form views
    private lateinit var signupName: TextInputEditText
    private lateinit var signupEmail: TextInputEditText
    private lateinit var signupPassword: TextInputEditText
    private lateinit var checkboxTerms: CheckBox
    private lateinit var btnSignup: MaterialButton

    // Google Sign In
    private lateinit var btnGoogleSignin: MaterialButton

    private val supabase = SupabaseProvider.client
    private val TAG = "AuthActivityAuth"
    private var isLoginMode = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Check for existing session
        if (supabase.auth.currentSessionOrNull() != null) {
            // Session exists, navigate to MainActivity
            val intent = Intent(this, MainActivity::class.java)
            startActivity(intent)
            finish()
            return
        }

        setContentView(R.layout.activity_auth)

        // Hide status bar
        window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                        View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                        View.SYSTEM_UI_FLAG_FULLSCREEN
                )

        initViews()
        setupClickListeners()
        setupAnimations()
    }

    private fun initViews() {
        btnBack = findViewById(R.id.btn_back)
        tabLogin = findViewById(R.id.tab_login)
        tabSignup = findViewById(R.id.tab_signup)
        loginForm = findViewById(R.id.login_form)
        signupForm = findViewById(R.id.signup_form)

        // Login form
        loginEmailLayout = findViewById(R.id.login_email_layout)
        loginPasswordLayout = findViewById(R.id.login_password_layout)
        loginEmail = findViewById(R.id.login_email)
        loginPassword = findViewById(R.id.login_password)
        btnLogin = findViewById(R.id.btn_login)
        forgotPassword = findViewById(R.id.forgot_password)

        // Signup form
        signupName = findViewById(R.id.signup_name)
        signupEmail = findViewById(R.id.signup_email)
        signupPassword = findViewById(R.id.signup_password)
        checkboxTerms = findViewById(R.id.checkbox_terms)
        btnSignup = findViewById(R.id.btn_signup)

        // Google Sign In
        btnGoogleSignin = findViewById(R.id.btn_google_signin)
    }

    private fun setupClickListeners() {
        btnBack.setOnClickListener {
            onBackPressed()
        }

        tabLogin.setOnClickListener {
            switchToLogin()
        }

        tabSignup.setOnClickListener {
            switchToSignup()
        }

        btnLogin.setOnClickListener {
            handleLogin()
        }

        btnSignup.setOnClickListener {
            handleSignup()
        }

        btnGoogleSignin.setOnClickListener {
            handleGoogleSignIn()
        }

        forgotPassword.setOnClickListener {
            handleForgotPassword()
        }
    }

    private fun setupAnimations() {
        val authCard = findViewById<View>(R.id.auth_card)
        authCard.translationY = 100f
        authCard.alpha = 0f

        authCard.animate()
            .translationY(0f)
            .alpha(1f)
            .setDuration(800)
            .start()
    }

    private fun switchToLogin() {
        if (!isLoginMode) {
            isLoginMode = true

            tabLogin.setBackgroundResource(R.drawable.tab_active)
            tabLogin.setTextColor(resources.getColor(android.R.color.white, null))
            tabSignup.setBackgroundResource(android.R.color.transparent)
            tabSignup.setTextColor(resources.getColor(android.R.color.darker_gray, null))

            signupForm.animate()
                .alpha(0f)
                .setDuration(150)
                .withEndAction {
                    signupForm.visibility = View.GONE
                    loginForm.visibility = View.VISIBLE
                    loginForm.alpha = 0f
                    loginForm.animate()
                        .alpha(1f)
                        .setDuration(150)
                        .start()
                }
                .start()
        }
    }

    private fun switchToSignup() {
        if (isLoginMode) {
            isLoginMode = false

            tabSignup.setBackgroundResource(R.drawable.tab_active)
            tabSignup.setTextColor(resources.getColor(android.R.color.white, null))
            tabLogin.setBackgroundResource(android.R.color.transparent)
            tabLogin.setTextColor(resources.getColor(android.R.color.darker_gray, null))

            loginForm.animate()
                .alpha(0f)
                .setDuration(150)
                .withEndAction {
                    loginForm.visibility = View.GONE
                    signupForm.visibility = View.VISIBLE
                    signupForm.alpha = 0f
                    signupForm.animate()
                        .alpha(1f)
                        .setDuration(150)
                        .start()
                }
                .start()
        }
    }

    private fun handleLogin() {
        val email = loginEmail.text.toString().trim()
        val password = loginPassword.text.toString().trim()

        if (email.isEmpty()) {
            loginEmailLayout.error = "Email is required"
            return
        } else {
            loginEmailLayout.error = null
        }

        if (password.isEmpty()) {
            loginPasswordLayout.error = "Password is required"
            return
        } else {
            loginPasswordLayout.error = null
        }

        btnLogin.text = "Signing In..."
        btnLogin.isEnabled = false

        CoroutineScope(Dispatchers.IO).launch {
            Log.d(TAG, "Attempting login with email: $email and password: $password")
            try {
                val result = supabase.auth.signInWith(Email) {
                    this.email = email
                    this.password = password
                }
                Log.d(TAG, "✅ Sign-in success: $result")
                runOnUiThread {
                    Toast.makeText(this@AuthActivity, "Sign-in successful", Toast.LENGTH_SHORT).show()
                    btnLogin.text = "Sign In"
                    btnLogin.isEnabled = true

                    val intent = Intent(this@AuthActivity, MainActivity::class.java)
                    startActivity(intent)
                    finish()
                }
            } catch (e: BadRequestRestException) {
                Log.e(TAG, "❌ Sign-in failed: ${e.message}")
                runOnUiThread {
                    Toast.makeText(this@AuthActivity, "Sign-in failed: ${e.message}", Toast.LENGTH_SHORT).show()
                    btnLogin.text = "Sign In"
                    btnLogin.isEnabled = true
                }
            } catch (e: Exception) {
                Log.e(TAG, "⚠️ Unexpected error: ${e.message}")
                runOnUiThread {
                    Toast.makeText(this@AuthActivity, "Unexpected error: ${e.message}", Toast.LENGTH_SHORT).show()
                    btnLogin.text = "Sign In"
                    btnLogin.isEnabled = true
                }
            }
        }

    }

    private fun handleSignup() {
        val name = signupName.text.toString().trim()
        val email = signupEmail.text.toString().trim()
        val password = signupPassword.text.toString().trim()
        val termsAccepted = checkboxTerms.isChecked

        if (name.isEmpty()) {
            signupName.error = "Name is required"
            return
        }

        if (email.isEmpty()) {
            signupEmail.error = "Email is required"
            return
        }

        if (password.isEmpty()) {
            signupPassword.error = "Password is required"
            return
        }

        if (!termsAccepted) {
            Toast.makeText(this, "Please accept the Terms of Service", Toast.LENGTH_SHORT).show()
            return
        }

        btnSignup.text = "Creating Account..."
        btnSignup.isEnabled = false

        CoroutineScope(Dispatchers.IO).launch {
            Log.d(TAG, "Attempting signup with email: $email and password: $password")
            try {
                val result = supabase.auth.signUpWith(Email) {
                    this.email = email
                    this.password = password
                }
                Log.d(TAG, "✅ Sign-up success: $result")
                runOnUiThread {
                    Toast.makeText(this@AuthActivity, "Account created successfully", Toast.LENGTH_SHORT).show()
                    btnSignup.text = "Create Account"
                    btnSignup.isEnabled = true
                    switchToLogin()
                }
            } catch (e: BadRequestRestException) {
                Log.e(TAG, "❌ Sign-up failed: ${e.message}")
                runOnUiThread {
                    Toast.makeText(this@AuthActivity, "Sign-up failed: ${e.message}", Toast.LENGTH_SHORT).show()
                    btnSignup.text = "Create Account"
                    btnSignup.isEnabled = true
                }
            } catch (e: Exception) {
                Log.e(TAG, "⚠️ Unexpected error: ${e.message}")
                runOnUiThread {
                    Toast.makeText(this@AuthActivity, "Unexpected error: ${e.message}", Toast.LENGTH_SHORT).show()
                    btnSignup.text = "Create Account"
                    btnSignup.isEnabled = true
                }
            }
        }
    }

    private fun handleGoogleSignIn() {
        btnGoogleSignin.text = "Connecting..."
        btnGoogleSignin.isEnabled = false

        Toast.makeText(this, "Google Sign-In clicked", Toast.LENGTH_SHORT).show()

        btnGoogleSignin.postDelayed({
            btnGoogleSignin.text = "Continue with Google"
            btnGoogleSignin.isEnabled = true
        }, 2000)
    }

    private fun handleForgotPassword() {
        Toast.makeText(this, "Forgot Password clicked", Toast.LENGTH_SHORT).show()
    }

    override fun onBackPressed() {
        super.onBackPressed()
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }
}
