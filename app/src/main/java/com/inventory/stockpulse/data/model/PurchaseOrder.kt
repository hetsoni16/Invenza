package com.inventory.stockpulse.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class PoStatus(val dbValue: String, val label: String) {
    @SerialName("draft") DRAFT("draft", "Draft"),
    @SerialName("ordered") ORDERED("ordered", "Ordered"),
    @SerialName("received") RECEIVED("received", "Received"),
    @SerialName("cancelled") CANCELLED("cancelled", "Cancelled")
}

@Serializable
data class PurchaseOrder(
    val id: String = "",
    @SerialName("po_number") val poNumber: String,
    @SerialName("supplier_id") val supplierId: String,
    val status: PoStatus = PoStatus.DRAFT,
    @SerialName("expected_date") val expectedDate: String? = null,
    @SerialName("total_amount") val totalAmount: Double = 0.0,
    val notes: String? = null,
    @SerialName("created_by") val createdBy: String? = null,
    @SerialName("received_by") val receivedBy: String? = null,
    @SerialName("received_at") val receivedAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class PurchaseOrderInsert(
    @SerialName("po_number") val poNumber: String,
    @SerialName("supplier_id") val supplierId: String,
    val status: PoStatus = PoStatus.ORDERED,
    @SerialName("expected_date") val expectedDate: String? = null,
    @SerialName("total_amount") val totalAmount: Double = 0.0,
    val notes: String? = null,
    @SerialName("created_by") val createdBy: String? = null
)

@Serializable
data class PurchaseOrderItem(
    val id: String = "",
    @SerialName("purchase_order_id") val purchaseOrderId: String,
    @SerialName("product_id") val productId: String,
    @SerialName("ordered_qty") val orderedQty: Int,
    @SerialName("received_qty") val receivedQty: Int = 0,
    @SerialName("unit_cost") val unitCost: Double = 0.0
)

@Serializable
data class PurchaseOrderItemInsert(
    @SerialName("purchase_order_id") val purchaseOrderId: String,
    @SerialName("product_id") val productId: String,
    @SerialName("ordered_qty") val orderedQty: Int,
    @SerialName("unit_cost") val unitCost: Double
)

@Serializable
data class ReceivePoParams(
    @SerialName("p_po_id") val poId: String
)

data class PurchaseOrderWithItems(
    val order: PurchaseOrder,
    val supplierName: String,
    val items: List<PurchaseOrderItem>,
    val productNames: Map<String, String>
)
