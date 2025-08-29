// data/user/UserProfileRepository.kt
package com.example.ementalcare.data.user

import com.example.ementalcare.SupabaseProvider
import io.github.jan.supabase.auth.auth
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

// repository bridging Supabase auth and local Room cache
class UserProfileRepository(private val dao: UserProfileDao) {
    private val supabase = SupabaseProvider.client

    // get cached profile
    suspend fun getProfile(): UserProfileEntity? = dao.getProfile()

    // update username in Supabase and local cache
    suspend fun updateUsername(newName: String) {
        supabase.auth.updateUser {
            data = buildJsonObject { put("username", newName) }
        }
        dao.getProfile()?.let { old -> dao.upsertProfile(old.copy(name = newName)) }
    }

    // update password in Supabase only
    suspend fun updatePassword(newPassword: String) {
        supabase.auth.updateUser { password = newPassword }
    }
}
