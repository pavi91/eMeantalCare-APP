// ProfileViewModel.kt
package com.example.ementalcare.viewmodel

import android.app.Application
import androidx.lifecycle.*
import com.example.ementalcare.data.AppDatabase
import com.example.ementalcare.data.user.UserProfileRepository
import com.example.ementalcare.data.user.UserProfileEntity
import kotlinx.coroutines.launch

class ProfileViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = UserProfileRepository(
        AppDatabase.getDatabase(application).userProfileDao()
    )

    private val _profile = MutableLiveData<UserProfileEntity?>()
    val profile: LiveData<UserProfileEntity?> = _profile

    fun loadProfile() {
        viewModelScope.launch {
            _profile.value = repo.getProfile()
        }
    }

    fun changeUsername(newName: String) {
        viewModelScope.launch {
            repo.updateUsername(newName)
            // reload
            loadProfile()
        }
    }

    fun changePassword(newPassword: String, onResult: (Boolean,String?)->Unit) {
        viewModelScope.launch {
            try {
                repo.updatePassword(newPassword)
                onResult(true, null)
            } catch (t: Throwable) {
                onResult(false, t.message)
            }
        }
    }
}
