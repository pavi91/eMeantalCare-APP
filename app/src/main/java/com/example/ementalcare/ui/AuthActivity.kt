package com.example.ementalcare.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.CheckBox
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.ementalcare.R
import com.example.ementalcare.data.AppDatabase
import com.example.ementalcare.data.user.UserProfileEntity
import com.example.ementalcare.SupabaseProvider
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.exceptions.BadRequestRestException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch


class AuthActivity : AppCompatActivity() {

    private lateinit var btnBack: ImageButton
    private lateinit var tabLogin: TextView
    private lateinit var tabSignup: TextView
    private lateinit var loginForm: LinearLayout
    private lateinit var signupForm: LinearLayout

    private lateinit var loginEmailLayout: TextInputLayout
    private lateinit var loginPasswordLayout: TextInputLayout
    private lateinit var loginEmail: TextInputEditText
    private lateinit var loginPassword: TextInputEditText
    private lateinit var btnLogin: MaterialButton
    private lateinit var forgotPassword: TextView

    private lateinit var signupName: TextInputEditText
    private lateinit var signupEmail: TextInputEditText
    private lateinit var signupPassword: TextInputEditText
    private lateinit var checkboxTerms: CheckBox
    private lateinit var btnSignup: MaterialButton

    private val supabase = SupabaseProvider.client
    private val profileDao by lazy {
        AppDatabase.getDatabase(this).userProfileDao()
    }
    private var isLoginMode = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // If already signed in, skip auth
        if (supabase.auth.currentSessionOrNull() != null) {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }

        setContentView(R.layout.activity_auth)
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

        loginEmailLayout = findViewById(R.id.login_email_layout)
        loginPasswordLayout = findViewById(R.id.login_password_layout)
        loginEmail = findViewById(R.id.login_email)
        loginPassword = findViewById(R.id.login_password)
        btnLogin = findViewById(R.id.btn_login)
        forgotPassword = findViewById(R.id.forgot_password)

        signupName = findViewById(R.id.signup_name)
        signupEmail = findViewById(R.id.signup_email)
        signupPassword = findViewById(R.id.signup_password)
        checkboxTerms = findViewById(R.id.checkbox_terms)
        btnSignup = findViewById(R.id.btn_signup)
    }

    private fun setupClickListeners() {
        btnBack.setOnClickListener { onBackPressed() }
        tabLogin.setOnClickListener { switchToLogin() }
        tabSignup.setOnClickListener { switchToSignup() }
        btnLogin.setOnClickListener { handleLogin() }
        btnSignup.setOnClickListener { handleSignup() }
        forgotPassword.setOnClickListener { /* TODO: handle forgot password */ }
    }

    private fun setupAnimations() {
        val authCard = findViewById<View>(R.id.auth_card)
        authCard.translationY = 100f
        authCard.alpha = 0f
        authCard.animate().translationY(0f).alpha(1f).setDuration(800).start()
    }

    private fun switchToLogin() {
        if (!isLoginMode) {
            isLoginMode = true
            tabLogin.setBackgroundResource(R.drawable.tab_active)
            tabSignup.setBackgroundResource(android.R.color.transparent)
            loginForm.visibility = View.VISIBLE
            signupForm.visibility = View.GONE
        }
    }

    private fun switchToSignup() {
        if (isLoginMode) {
            isLoginMode = false
            tabSignup.setBackgroundResource(R.drawable.tab_active)
            tabLogin.setBackgroundResource(android.R.color.transparent)
            signupForm.visibility = View.VISIBLE
            loginForm.visibility = View.GONE
        }
    }

    private fun handleLogin() {
        val email = loginEmail.text.toString().trim()
        val password = loginPassword.text.toString().trim()
        if (email.isEmpty()) { loginEmailLayout.error = "Required"; return }
        if (password.isEmpty()) { loginPasswordLayout.error = "Required"; return }

        btnLogin.text = "Signing In..."
        btnLogin.isEnabled = false

        CoroutineScope(Dispatchers.IO).launch {
            try {
                supabase.auth.signInWith(Email) {
                    this.email = email
                    this.password = password
                }
                // Cache profile
                val user = supabase.auth.currentSessionOrNull()?.user
                if (user != null) {
                    profileDao.upsertProfile(
                        UserProfileEntity(
                            userId = user.id,
                            name   = "",       // user can edit later
                            email  = user.email.orEmpty()
                        )
                    )
                }
                runOnUiThread {
                    startActivity(Intent(this@AuthActivity, MainActivity::class.java))
                    finish()
                }
            } catch (e: BadRequestRestException) {
                runOnUiThread {
                    Toast.makeText(this@AuthActivity, "Login failed: ${e.message}", Toast.LENGTH_SHORT).show()
                    btnLogin.text = "Sign In"
                    btnLogin.isEnabled = true
                }
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this@AuthActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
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
        if (name.isEmpty()) { signupName.error = "Required"; return }
        if (email.isEmpty()) { signupEmail.error = "Required"; return }
        if (password.isEmpty()) { signupPassword.error = "Required"; return }
        if (!checkboxTerms.isChecked) {
            Toast.makeText(this, "Accept Terms", Toast.LENGTH_SHORT).show()
            return
        }

        btnSignup.text = "Creating Account..."
        btnSignup.isEnabled = false

        CoroutineScope(Dispatchers.IO).launch {
            try {
                supabase.auth.signUpWith(Email) {
                    this.email = email
                    this.password = password
                }
                val user = supabase.auth.currentSessionOrNull()?.user
                if (user != null) {
                    profileDao.upsertProfile(
                        UserProfileEntity(
                            userId = user.id,
                            name   = name,
                            email  = user.email.orEmpty()
                        )
                    )
                }
                runOnUiThread {
                    Toast.makeText(this@AuthActivity, "Account created", Toast.LENGTH_SHORT).show()
                    switchToLogin()
                    btnSignup.text = "Create Account"
                    btnSignup.isEnabled = true
                }
            } catch (e: BadRequestRestException) {
                runOnUiThread {
                    Toast.makeText(this@AuthActivity, "Signup failed: ${e.message}", Toast.LENGTH_SHORT).show()
                    btnSignup.text = "Create Account"
                    btnSignup.isEnabled = true
                }
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this@AuthActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                    btnSignup.text = "Create Account"
                    btnSignup.isEnabled = true
                }
            }
        }
    }

    override fun onBackPressed() {
        super.onBackPressed()
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }
}
