package com.example.ementalcare.utils

import android.content.Context
import android.content.SharedPreferences

class SessionManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("user_session", Context.MODE_PRIVATE)

    fun saveUserSession(userId: String, email: String, accessToken: String, expiresAt: String) {
        val editor = prefs.edit()
        editor.putString("userId", userId)
        editor.putString("email", email)
        editor.putString("accessToken", accessToken)
        editor.putString("expiresAt", expiresAt)
        editor.apply()
    }

    fun getUserId(): String? = prefs.getString("userId", null)
    fun getEmail(): String? = prefs.getString("email", null)
    fun getAccessToken(): String? = prefs.getString("accessToken", null)
    fun getExpiresAt(): String? = prefs.getString("expiresAt", null)

    fun clearSession() {
        prefs.edit().clear().apply()
    }
}