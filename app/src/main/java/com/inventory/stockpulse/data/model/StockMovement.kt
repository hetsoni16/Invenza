package com.inventory.stockpulse.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class MovementType(val dbValue: String, val label: String) {
    @SerialName("stock_in") STOCK_IN("stock_in", "Stock In"),
    @SerialName("stock_out") STOCK_OUT("stock_out", "Stock Out"),
    @SerialName("adjustment") ADJUSTMENT("adjustment", "Adjustment"),
    @SerialName("po_receive") PO_RECEIVE("po_receive", "PO Receive")
}

@Serializable
data class StockMovement(
    val id: String = "",
    @SerialName("product_id") val productId: String,
    @SerialName("movement_type") val movementType: MovementType,
    @SerialName("quantity_delta") val quantityDelta: Int,
    @SerialName("previous_qty") val previousQty: Int,
    @SerialName("new_qty") val newQty: Int,
    @SerialName("unit_cost") val unitCost: Double? = null,
    val reason: String = "",
    @SerialName("reference_id") val referenceId: String? = null,
    @SerialName("performed_by") val performedBy: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class AdjustStockParams(
    @SerialName("p_product_id") val productId: String,
    @SerialName("p_type") val type: String,
    @SerialName("p_quantity") val quantity: Int,
    @SerialName("p_reason") val reason: String
)

@Serializable
data class AdjustStockResult(
    @SerialName("movement_id") val movementId: String,
    @SerialName("product_id") val productId: String,
    @SerialName("previous_qty") val previousQty: Int,
    @SerialName("new_qty") val newQty: Int,
    @SerialName("quantity_delta") val quantityDelta: Int
)
