package com.inventory.stockpulse.ui.products

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.inventory.stockpulse.data.model.Category
import com.inventory.stockpulse.data.model.MovementType
import com.inventory.stockpulse.data.model.Product
import com.inventory.stockpulse.data.model.ProductInsert
import com.inventory.stockpulse.data.model.ProductUpdate
import com.inventory.stockpulse.data.model.Profile
import com.inventory.stockpulse.data.model.StockMovement
import com.inventory.stockpulse.data.model.StockStatus
import com.inventory.stockpulse.data.model.Supplier
import com.inventory.stockpulse.data.repository.AuthRepository
import com.inventory.stockpulse.data.repository.InventoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class ProductSort(val label: String) {
    NAME("Name A–Z"),
    QTY_ASC("Lowest Qty"),
    PRICE_DESC("Highest Price"),
    RECENT("Recently Added")
}

data class ProductsUiState(
    val isLoading: Boolean = true,
    val products: List<Product> = emptyList(),
    val existingSkuOwners: Map<String, String> = emptyMap(),
    val categories: List<Category> = emptyList(),
    val suppliers: List<Supplier> = emptyList(),
    val searchQuery: String = "",
    val selectedCategoryId: String? = null,
    val selectedStatus: StockStatus? = null,
    val sort: ProductSort = ProductSort.NAME,
    val error: String? = null,
    val selectedProduct: Product? = null,
    val selectedProductMovements: List<StockMovement> = emptyList(),
    val isSaving: Boolean = false,
    val actionMessage: String? = null
) {
    val categoryNameMap: Map<String, String>
        get() = categories.associate { it.id to it.name }

    val supplierNameMap: Map<String, String>
        get() = suppliers.associate { it.id to it.name }

    val filteredProducts: List<Product>
        get() = products
            .filter { p ->
                val matchesQuery = searchQuery.isBlank() ||
                    p.name.contains(searchQuery, ignoreCase = true) ||
                    p.sku.contains(searchQuery, ignoreCase = true) ||
                    (p.barcode?.contains(searchQuery, ignoreCase = true) == true)
                val matchesCategory = selectedCategoryId == null || p.categoryId == selectedCategoryId
                val matchesStatus = selectedStatus == null || p.stockStatus == selectedStatus
                matchesQuery && matchesCategory && matchesStatus
            }
            .let { list ->
                when (sort) {
                    ProductSort.NAME -> list.sortedBy { it.name.lowercase() }
                    ProductSort.QTY_ASC -> list.sortedBy { it.quantity }
                    ProductSort.PRICE_DESC -> list.sortedByDescending { it.unitPrice }
                    ProductSort.RECENT -> list.sortedByDescending { it.createdAt.orEmpty() }
                }
            }
}

@HiltViewModel
class ProductsViewModel @Inject constructor(
    private val repository: InventoryRepository,
    authRepository: AuthRepository
) : ViewModel() {

    val currentProfile: StateFlow<Profile?> = authRepository.currentProfile

    private val _uiState = MutableStateFlow(ProductsUiState())
    val uiState: StateFlow<ProductsUiState> = _uiState.asStateFlow()

    init {
        refresh()
        observeRealtime()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = it.products.isEmpty(), error = null) }
            val productsRes = repository.getProducts(includeInactive = true)
            val categoriesRes = repository.getCategories()
            val suppliersRes = repository.getSuppliers()

            _uiState.update { state ->
                val allProducts = productsRes.getOrNull()
                state.copy(
                    isLoading = false,
                    products = allProducts?.filter { it.isActive } ?: state.products,
                    existingSkuOwners = allProducts
                        ?.associate { it.sku.trim().lowercase() to it.id }
                        ?: state.existingSkuOwners,
                    categories = categoriesRes.getOrDefault(state.categories),
                    suppliers = suppliersRes.getOrDefault(state.suppliers),
                    error = productsRes.exceptionOrNull()?.localizedMessage
                )
            }
        }
    }

    fun isDuplicateSku(sku: String, editingId: String?): Boolean {
        val normalized = sku.trim().lowercase()
        if (normalized.isBlank()) return false
        val ownerId = _uiState.value.existingSkuOwners[normalized] ?: return false
        return ownerId != editingId
    }

    fun generateUniqueSku(categoryId: String?, productName: String = ""): String {
        val categoryName = _uiState.value.categoryNameMap[categoryId]
        val baseSource = categoryName?.takeIf { it.isNotBlank() } ?: productName.ifBlank { "PRD" }
        val prefix = baseSource
            .filter { it.isLetter() }
            .uppercase()
            .take(3)
            .ifBlank { "PRD" }

        val taken = _uiState.value.existingSkuOwners.keys
        var number = 1001
        while (taken.contains("$prefix-$number".lowercase())) {
            number++
        }
        return "$prefix-$number"
    }

    fun updateSearch(query: String) = _uiState.update { it.copy(searchQuery = query) }
    fun selectCategory(id: String?) = _uiState.update { it.copy(selectedCategoryId = id) }
    fun selectStatus(status: StockStatus?) = _uiState.update { it.copy(selectedStatus = status) }
    fun updateSort(sort: ProductSort) = _uiState.update { it.copy(sort = sort) }
    fun clearMessages() = _uiState.update { it.copy(actionMessage = null, error = null) }

    fun loadProductDetail(productId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val product = repository.getProductById(productId).getOrNull()
            val movements = repository.getStockMovements(productId = productId, limit = 30)
                .getOrDefault(emptyList())
            val categories = repository.getCategories().getOrDefault(_uiState.value.categories)
            val suppliers = repository.getSuppliers().getOrDefault(_uiState.value.suppliers)

            _uiState.update {
                it.copy(
                    isLoading = false,
                    selectedProduct = product,
                    selectedProductMovements = movements,
                    categories = categories,
                    suppliers = suppliers,
                    error = if (product == null) "Product not found." else null
                )
            }
        }
    }

    fun adjustStock(productId: String, type: MovementType, quantity: Int, reason: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null, actionMessage = null) }
            repository.adjustStock(productId, type, quantity, reason)
                .onSuccess { result ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            actionMessage = "Stock updated: ${result.previousQty} → ${result.newQty}"
                        )
                    }
                    loadProductDetail(productId)
                    refresh()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(isSaving = false, error = err.localizedMessage ?: "Stock update failed.")
                    }
                }
        }
    }

    fun saveProduct(
        editingId: String?,
        sku: String,
        barcode: String?,
        name: String,
        description: String?,
        categoryId: String?,
        supplierId: String?,
        unit: String,
        costPrice: Double,
        unitPrice: Double,
        quantity: Int,
        reorderLevel: Int,
        locationBin: String?,
        existingImageUrl: String?,
        newImageBytes: ByteArray?,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }
            val uploadedUrl = if (newImageBytes != null) {
                repository.uploadProductImage(newImageBytes)
                    .getOrElse { err ->
                        _uiState.update {
                            it.copy(isSaving = false, error = "Image upload failed: ${err.localizedMessage}")
                        }
                        return@launch
                    }
            } else {
                existingImageUrl
            }

            val result = if (editingId == null) {
                repository.createProduct(
                    ProductInsert(
                        sku = sku.trim(),
                        barcode = barcode?.trim()?.takeIf { it.isNotBlank() },
                        name = name.trim(),
                        description = description?.trim()?.takeIf { it.isNotBlank() },
                        categoryId = categoryId,
                        supplierId = supplierId,
                        unit = unit.trim().ifBlank { "pcs" },
                        costPrice = costPrice,
                        unitPrice = unitPrice,
                        quantity = quantity,
                        reorderLevel = reorderLevel,
                        locationBin = locationBin?.trim()?.takeIf { it.isNotBlank() },
                        imageUrl = uploadedUrl
                    )
                )
            } else {
                repository.updateProduct(
                    editingId,
                    ProductUpdate(
                        sku = sku.trim(),
                        barcode = barcode?.trim()?.takeIf { it.isNotBlank() },
                        name = name.trim(),
                        description = description?.trim()?.takeIf { it.isNotBlank() },
                        categoryId = categoryId,
                        supplierId = supplierId,
                        unit = unit.trim().ifBlank { "pcs" },
                        costPrice = costPrice,
                        unitPrice = unitPrice,
                        reorderLevel = reorderLevel,
                        locationBin = locationBin?.trim()?.takeIf { it.isNotBlank() },
                        imageUrl = uploadedUrl
                    )
                )
            }

            result.onSuccess {
                _uiState.update { it.copy(isSaving = false) }
                refresh()
                onSaved()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(isSaving = false, error = friendlySaveError(err))
                }
            }
        }
    }

    private fun friendlySaveError(err: Throwable): String {
        val msg = err.message.orEmpty()
        return when {
            msg.contains("23505") && msg.contains("sku", ignoreCase = true) ->
                "This SKU already exists. Please enter a unique SKU or tap Auto-Generate."
            msg.contains("products_sku_key", ignoreCase = true) ||
                msg.contains("idx_products_sku_unique_ci", ignoreCase = true) ->
                "This SKU already exists. Please enter a unique SKU or tap Auto-Generate."
            msg.contains("23505") && msg.contains("barcode", ignoreCase = true) ->
                "This barcode is already assigned to another product."
            msg.contains("products_barcode_key", ignoreCase = true) ->
                "This barcode is already assigned to another product."
            msg.contains("chk_products_sku_not_blank", ignoreCase = true) ->
                "SKU cannot be blank or spaces only."
            else -> err.localizedMessage ?: "Failed to save product."
        }
    }

    fun archiveProduct(productId: String, onDone: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }
            repository.archiveProduct(productId)
                .onSuccess {
                    _uiState.update { it.copy(isSaving = false) }
                    refresh()
                    onDone()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isSaving = false, error = err.localizedMessage) }
                }
        }
    }

    private fun observeRealtime() {
        viewModelScope.launch {
            repository.observeProductChanges().collect {
                refresh()
            }
        }
    }
}
