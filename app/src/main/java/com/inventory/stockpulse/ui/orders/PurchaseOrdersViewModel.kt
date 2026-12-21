package com.inventory.stockpulse.ui.orders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.inventory.stockpulse.data.model.Product
import com.inventory.stockpulse.data.model.Profile
import com.inventory.stockpulse.data.model.PurchaseOrderWithItems
import com.inventory.stockpulse.data.model.Supplier
import com.inventory.stockpulse.data.repository.AuthRepository
import com.inventory.stockpulse.data.repository.InventoryRepository
import com.inventory.stockpulse.data.repository.PurchaseOrderRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PurchaseOrdersUiState(
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val orders: List<PurchaseOrderWithItems> = emptyList(),
    val suppliers: List<Supplier> = emptyList(),
    val products: List<Product> = emptyList(),
    val error: String? = null,
    val message: String? = null
)

@HiltViewModel
class PurchaseOrdersViewModel @Inject constructor(
    private val poRepository: PurchaseOrderRepository,
    private val inventoryRepository: InventoryRepository,
    authRepository: AuthRepository
) : ViewModel() {
    val currentProfile: StateFlow<Profile?> = authRepository.currentProfile

    private val _uiState = MutableStateFlow(PurchaseOrdersUiState())
    val uiState: StateFlow<PurchaseOrdersUiState> = _uiState.asStateFlow()

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = it.orders.isEmpty(), error = null) }
            val poRes = poRepository.getPurchaseOrdersWithItems()
            val supRes = inventoryRepository.getSuppliers()
            val prodRes = inventoryRepository.getProducts()
            _uiState.update {
                it.copy(
                    isLoading = false,
                    orders = poRes.getOrDefault(it.orders),
                    suppliers = supRes.getOrDefault(it.suppliers),
                    products = prodRes.getOrDefault(it.products),
                    error = poRes.exceptionOrNull()?.localizedMessage
                )
            }
        }
    }

    fun receiveOrder(poId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null, message = null) }
            poRepository.receivePurchaseOrder(poId)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            message = "PO received! Product stock quantities updated automatically."
                        )
                    }
                    refresh()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isSaving = false, error = err.localizedMessage) }
                }
        }
    }

    fun cancelOrder(poId: String) {
        viewModelScope.launch {
            poRepository.cancelPurchaseOrder(poId)
                .onSuccess { refresh() }
                .onFailure { err -> _uiState.update { it.copy(error = err.localizedMessage) } }
        }
    }

    fun createOrder(
        poNumber: String,
        supplierId: String,
        expectedDate: String?,
        notes: String?,
        lineItems: List<Triple<String, Int, Double>>,
        onCreated: () -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }
            poRepository.createPurchaseOrder(poNumber, supplierId, expectedDate, notes, lineItems)
                .onSuccess {
                    _uiState.update { it.copy(isSaving = false) }
                    refresh()
                    onCreated()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isSaving = false, error = err.localizedMessage) }
                }
        }
    }

    fun clearMessage() = _uiState.update { it.copy(message = null, error = null) }
}
