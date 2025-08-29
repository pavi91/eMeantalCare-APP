// data/user/UserProfileEntity.kt
package com.example.ementalcare.data.user

import androidx.room.Entity
import androidx.room.PrimaryKey

// entity representing cached user profile
@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val userId: String,
    val name: String,
    val email: String,
    val avatarUrl: String? = null
)
