package com.inventory.stockpulse.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.inventory.stockpulse.data.model.Profile
import com.inventory.stockpulse.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val infoMessage: String? = null,
    val isConfigured: Boolean = true
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    val sessionStatus: StateFlow<SessionStatus> = authRepository.sessionStatus
    val currentProfile: StateFlow<Profile?> = authRepository.currentProfile

    private val _uiState = MutableStateFlow(AuthUiState(isConfigured = authRepository.isConfigured))
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            sessionStatus.collect { status ->
                if (status is SessionStatus.Authenticated) {
                    authRepository.refreshProfile()
                }
            }
        }
    }

    fun signIn(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _uiState.update { it.copy(error = "Please enter both email and password.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, infoMessage = null) }
            authRepository.signIn(email, password)
                .onFailure { err ->
                    _uiState.update { it.copy(error = err.localizedMessage ?: "Sign-in failed.") }
                }
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    fun signUp(fullName: String, email: String, password: String) {
        if (fullName.isBlank() || email.isBlank() || password.length < 6) {
            _uiState.update {
                it.copy(error = "Enter your full name, valid email, and a password of at least 6 characters.")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, infoMessage = null) }
            authRepository.signUp(fullName, email, password)
                .onSuccess { signedInImmediately ->
                    if (!signedInImmediately) {
                        _uiState.update {
                            it.copy(infoMessage = "Account created! Check your email to confirm, then sign in.")
                        }
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(error = err.localizedMessage ?: "Sign-up failed.") }
                }
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            authRepository.signOut()
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(error = null, infoMessage = null) }
    }
}
