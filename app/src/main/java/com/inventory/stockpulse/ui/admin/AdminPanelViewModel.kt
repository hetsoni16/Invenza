package com.inventory.stockpulse.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.inventory.stockpulse.data.model.Product
import com.inventory.stockpulse.data.model.Profile
import com.inventory.stockpulse.data.model.StockMovement
import com.inventory.stockpulse.data.model.UserRole
import com.inventory.stockpulse.data.repository.AuthRepository
import com.inventory.stockpulse.data.repository.InventoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AdminPanelUiState(
    val isLoading: Boolean = true,
    val isBusy: Boolean = false,
    val profiles: List<Profile> = emptyList(),
    val movements: List<StockMovement> = emptyList(),
    val archivedProducts: List<Product> = emptyList(),
    val productNames: Map<String, String> = emptyMap(),
    val othersOnly: Boolean = true,
    val currentUserId: String? = null,
    val error: String? = null,
    val message: String? = null
) {
    val profileMap: Map<String, Profile>
        get() = profiles.associateBy { it.id }

    val displayedActivity: List<StockMovement>
        get() = if (othersOnly && currentUserId != null) {
            movements.filter { it.performedBy != currentUserId }
        } else {
            movements
        }

    val otherUsersActivityCount: Int
        get() = if (currentUserId != null) {
            movements.count { it.performedBy != currentUserId }
        } else {
            movements.size
        }
}

@HiltViewModel
class AdminPanelViewModel @Inject constructor(
    private val repository: InventoryRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    val currentProfile: StateFlow<Profile?> = authRepository.currentProfile

    private val _uiState = MutableStateFlow(
        AdminPanelUiState(currentUserId = authRepository.currentUserId)
    )
    val uiState: StateFlow<AdminPanelUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = it.profiles.isEmpty() && it.movements.isEmpty(),
                    currentUserId = authRepository.currentUserId,
                    error = null
                )
            }
            val profilesRes = repository.getAllProfiles()
            val movementsRes = repository.getStockMovements(limit = 150)
            val productsRes = repository.getProducts(includeInactive = true)

            val allProducts = productsRes.getOrDefault(emptyList())
            val firstError = profilesRes.exceptionOrNull()
                ?: movementsRes.exceptionOrNull()
                ?: productsRes.exceptionOrNull()

            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    profiles = profilesRes.getOrDefault(state.profiles),
                    movements = movementsRes.getOrDefault(state.movements),
                    archivedProducts = allProducts.filter { !it.isActive },
                    productNames = allProducts.associate { it.id to it.name },
                    error = firstError?.localizedMessage
                )
            }
        }
    }

    fun setOthersOnly(onlyOthers: Boolean) {
        _uiState.update { it.copy(othersOnly = onlyOthers) }
    }

    fun updateUserRole(target: Profile, newRole: UserRole) {
        if (target.id == authRepository.currentUserId) {
            _uiState.update { it.copy(error = "You cannot change your own Admin role here.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, error = null, message = null) }
            repository.updateUserRole(target.id, newRole)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            message = "${target.fullName.ifBlank { target.email }} is now ${newRole.displayName}."
                        )
                    }
                    refresh()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(isBusy = false, error = err.localizedMessage ?: "Failed to update role.")
                    }
                }
        }
    }

    fun restoreProduct(product: Product) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, error = null, message = null) }
            repository.restoreProduct(product.id)
                .onSuccess {
                    _uiState.update {
                        it.copy(isBusy = false, message = "Restored ${product.name} to active inventory.")
                    }
                    refresh()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(isBusy = false, error = err.localizedMessage ?: "Failed to restore product.")
                    }
                }
        }
    }

    fun deletePermanently(product: Product) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, error = null, message = null) }
            repository.deleteProduct(product.id)
                .onSuccess {
                    _uiState.update {
                        it.copy(isBusy = false, message = "Deleted ${product.name} permanently.")
                    }
                    refresh()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(isBusy = false, error = err.localizedMessage ?: "Failed to delete product.")
                    }
                }
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null, error = null) }
    }
}
