package com.example.ementalcare

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest

object SupabaseProvider {
    val client: SupabaseClient by lazy {
        createSupabaseClient(
            supabaseUrl = "https://yztspeskblhshmumsksk.supabase.co",
            supabaseKey = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Inl6dHNwZXNrYmxoc2htdW1za3NrIiwicm9sZSI6ImFub24iLCJpYXQiOjE3NTA2NzI4ODgsImV4cCI6MjA2NjI0ODg4OH0.vyMuOj94ZMMm7ETiW2Q-tiP5_AQFWbdINIXlY3gAUAQ"
        ) {
            install(Auth) {
                alwaysAutoRefresh = true // default: true
                autoLoadFromStorage = true // default: true
            }
            install(Postgrest)
        }
    }
}
