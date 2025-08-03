// UserViewModel.kt
package com.example.ementalcare.viewmodel

import androidx.lifecycle.ViewModel

class UserViewModel : ViewModel() {
    var userId: String? = null
    var email: String? = null
    var accessToken: String? = null
    var expiresAt: String? = null
}
