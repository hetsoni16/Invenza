package com.inventory.stockpulse.data.repository

import com.inventory.stockpulse.data.model.Profile
import com.inventory.stockpulse.data.remote.SupabaseConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val supabase: SupabaseClient
) {
    private val _currentProfile = MutableStateFlow<Profile?>(null)
    val currentProfile: StateFlow<Profile?> = _currentProfile.asStateFlow()

    val sessionStatus: StateFlow<SessionStatus> get() = supabase.auth.sessionStatus

    val currentUserId: String?
        get() = supabase.auth.currentUserOrNull()?.id

    val isConfigured: Boolean
        get() = SupabaseConfig.isConfigured

    suspend fun signIn(email: String, password: String): Result<Unit> = runCatching {
        requireConfigured()
        supabase.auth.signInWith(Email) {
            this.email = email.trim()
            this.password = password
        }
        refreshProfile()
    }

    suspend fun signUp(fullName: String, email: String, password: String): Result<Boolean> = runCatching {
        requireConfigured()
        supabase.auth.signUpWith(Email) {
            this.email = email.trim()
            this.password = password
            data = buildJsonObject {
                put("full_name", fullName.trim())
            }
        }
        val hasActiveSession = supabase.auth.currentSessionOrNull() != null
        if (hasActiveSession) {
            refreshProfile()
        }
        // Returns true if user is immediately signed in; false if email confirmation is required
        hasActiveSession
    }

    suspend fun signOut(): Result<Unit> = runCatching {
        if (isConfigured) {
            supabase.auth.signOut()
        }
        _currentProfile.value = null
    }

    suspend fun refreshProfile(): Profile? {
        if (!isConfigured) return null
        val userId = currentUserId ?: run {
            _currentProfile.value = null
            return null
        }
        return runCatching {
            val profile = supabase.from("profiles")
                .select {
                    filter { eq("id", userId) }
                }
                .decodeSingleOrNull<Profile>()
            _currentProfile.value = profile
            profile
        }.getOrNull()
    }

    private fun requireConfigured() {
        if (!isConfigured) {
            error("Supabase URL and Key are not set yet. Add SUPABASE_URL and SUPABASE_KEY to local.properties and rebuild.")
        }
    }
}
