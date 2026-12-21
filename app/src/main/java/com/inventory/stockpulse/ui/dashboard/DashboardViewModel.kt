package com.inventory.stockpulse.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.inventory.stockpulse.data.model.DashboardSummary
import com.inventory.stockpulse.data.model.Profile
import com.inventory.stockpulse.data.repository.AuthRepository
import com.inventory.stockpulse.data.repository.InventoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DashboardUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val summary: DashboardSummary = DashboardSummary(),
    val error: String? = null
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val inventoryRepository: InventoryRepository,
    authRepository: AuthRepository
) : ViewModel() {

    val currentProfile: StateFlow<Profile?> = authRepository.currentProfile

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        load(initial = true)
        observeRealtime()
    }

    fun refresh() = load(initial = false)

    private fun load(initial: Boolean) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = initial,
                    isRefreshing = !initial,
                    error = null
                )
            }
            inventoryRepository.getDashboardSummary()
                .onSuccess { summary ->
                    _uiState.update {
                        it.copy(
                            summary = summary,
                            isLoading = false,
                            isRefreshing = false
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            error = err.localizedMessage ?: "Failed to load dashboard."
                        )
                    }
                }
        }
    }

    private fun observeRealtime() {
        viewModelScope.launch {
            inventoryRepository.observeProductChanges().collect {
                load(initial = false)
            }
        }
    }
}
