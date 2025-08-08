// UserProfileRepository.kt
package com.example.ementalcare.data.user

import com.example.ementalcare.SupabaseProvider
import com.example.ementalcare.data.user.UserProfileDao
import com.example.ementalcare.data.user.UserProfileEntity
import io.github.jan.supabase.auth.auth
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class UserProfileRepository(private val dao: UserProfileDao) {
    private val supabase = SupabaseProvider.client

    /** Get the cached profile from Room */
    suspend fun getProfile(): UserProfileEntity? = dao.getProfile()

    /** Update username in Supabase and Room */
    suspend fun updateUsername(newName: String) {
        // 1) Update Supabase metadata
        supabase.auth.updateUser {
            data = buildJsonObject {
                put("username", newName)
            }
        }

        // 2) Update local cache
        dao.getProfile()?.let { old ->
            dao.upsertProfile(old.copy(name = newName))
        }
    }

    /** Update password in Supabase (no Room update needed) */
    suspend fun updatePassword(newPassword: String) {
        supabase.auth.updateUser {
            password = newPassword
        }
    }
}
