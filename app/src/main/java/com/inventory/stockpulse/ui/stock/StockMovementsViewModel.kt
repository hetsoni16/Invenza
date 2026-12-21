package com.inventory.stockpulse.ui.stock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.inventory.stockpulse.data.model.MovementType
import com.inventory.stockpulse.data.model.StockMovement
import com.inventory.stockpulse.data.repository.InventoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class StockMovementsUiState(
    val isLoading: Boolean = true,
    val movements: List<StockMovement> = emptyList(),
    val productNames: Map<String, String> = emptyMap(),
    val filterType: MovementType? = null,
    val error: String? = null
) {
    val filtered: List<StockMovement>
        get() = if (filterType == null) movements else movements.filter { it.movementType == filterType }
}

@HiltViewModel
class StockMovementsViewModel @Inject constructor(
    private val repository: InventoryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(StockMovementsUiState())
    val uiState: StateFlow<StockMovementsUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = it.movements.isEmpty(), error = null) }
            val movRes = repository.getStockMovements(limit = 150)
            val products = repository.getProducts(includeInactive = true).getOrDefault(emptyList())
            _uiState.update {
                it.copy(
                    isLoading = false,
                    movements = movRes.getOrDefault(it.movements),
                    productNames = products.associate { p -> p.id to p.name },
                    error = movRes.exceptionOrNull()?.localizedMessage
                )
            }
        }
    }

    fun setFilter(type: MovementType?) = _uiState.update { it.copy(filterType = type) }
}
