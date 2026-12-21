package com.inventory.stockpulse.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

enum class StockStatus(val label: String) {
    IN_STOCK("In Stock"),
    LOW_STOCK("Low Stock"),
    OUT_OF_STOCK("Out of Stock")
}

@Serializable
data class Product(
    val id: String = "",
    val sku: String,
    val barcode: String? = null,
    val name: String,
    val description: String? = null,
    @SerialName("category_id") val categoryId: String? = null,
    @SerialName("supplier_id") val supplierId: String? = null,
    val unit: String = "pcs",
    @SerialName("cost_price") val costPrice: Double = 0.0,
    @SerialName("unit_price") val unitPrice: Double = 0.0,
    val quantity: Int = 0,
    @SerialName("reorder_level") val reorderLevel: Int = 10,
    @SerialName("location_bin") val locationBin: String? = null,
    @SerialName("image_url") val imageUrl: String? = null,
    @SerialName("is_active") val isActive: Boolean = true,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
) {
    val stockStatus: StockStatus
        get() = when {
            quantity <= 0 -> StockStatus.OUT_OF_STOCK
            quantity <= reorderLevel -> StockStatus.LOW_STOCK
            else -> StockStatus.IN_STOCK
        }

    val totalRetailValue: Double get() = quantity * unitPrice
    val totalCostValue: Double get() = quantity * costPrice
}

@Serializable
data class ProductInsert(
    val sku: String,
    val barcode: String? = null,
    val name: String,
    val description: String? = null,
    @SerialName("category_id") val categoryId: String? = null,
    @SerialName("supplier_id") val supplierId: String? = null,
    val unit: String = "pcs",
    @SerialName("cost_price") val costPrice: Double = 0.0,
    @SerialName("unit_price") val unitPrice: Double = 0.0,
    val quantity: Int = 0,
    @SerialName("reorder_level") val reorderLevel: Int = 10,
    @SerialName("location_bin") val locationBin: String? = null,
    @SerialName("image_url") val imageUrl: String? = null,
    @SerialName("is_active") val isActive: Boolean = true,
    @SerialName("created_by") val createdBy: String? = null
)

@Serializable
data class ProductUpdate(
    val sku: String,
    val barcode: String? = null,
    val name: String,
    val description: String? = null,
    @SerialName("category_id") val categoryId: String? = null,
    @SerialName("supplier_id") val supplierId: String? = null,
    val unit: String = "pcs",
    @SerialName("cost_price") val costPrice: Double = 0.0,
    @SerialName("unit_price") val unitPrice: Double = 0.0,
    @SerialName("reorder_level") val reorderLevel: Int = 10,
    @SerialName("location_bin") val locationBin: String? = null,
    @SerialName("image_url") val imageUrl: String? = null,
    @SerialName("is_active") val isActive: Boolean = true
)
