package com.inventory.stockpulse.data.repository

import com.inventory.stockpulse.data.model.PoStatus
import com.inventory.stockpulse.data.model.Product
import com.inventory.stockpulse.data.model.PurchaseOrder
import com.inventory.stockpulse.data.model.PurchaseOrderInsert
import com.inventory.stockpulse.data.model.PurchaseOrderItem
import com.inventory.stockpulse.data.model.PurchaseOrderItemInsert
import com.inventory.stockpulse.data.model.PurchaseOrderWithItems
import com.inventory.stockpulse.data.model.Supplier
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PurchaseOrderRepository @Inject constructor(
    private val supabase: SupabaseClient,
    private val authRepository: AuthRepository
) {
    suspend fun getPurchaseOrdersWithItems(): Result<List<PurchaseOrderWithItems>> = runCatching {
        val orders = supabase.from("purchase_orders")
            .select { order("created_at", Order.DESCENDING) }
            .decodeList<PurchaseOrder>()

        val suppliers = supabase.from("suppliers").select().decodeList<Supplier>()
            .associate { it.id to it.name }

        val products = supabase.from("products").select().decodeList<Product>()
            .associate { it.id to it.name }

        val allItems = supabase.from("purchase_order_items")
            .select()
            .decodeList<PurchaseOrderItem>()
            .groupBy { it.purchaseOrderId }

        orders.map { po ->
            PurchaseOrderWithItems(
                order = po,
                supplierName = suppliers[po.supplierId] ?: "Unknown Supplier",
                items = allItems[po.id].orEmpty(),
                productNames = products
            )
        }
    }

    suspend fun createPurchaseOrder(
        poNumber: String,
        supplierId: String,
        expectedDate: String?,
        notes: String?,
        lineItems: List<Triple<String, Int, Double>> // productId, qty, unitCost
    ): Result<PurchaseOrder> = runCatching {
        require(lineItems.isNotEmpty()) { "Add at least one product line item" }
        val total = lineItems.sumOf { it.second * it.third }

        val createdPo = supabase.from("purchase_orders")
            .insert(
                PurchaseOrderInsert(
                    poNumber = poNumber.trim(),
                    supplierId = supplierId,
                    status = PoStatus.ORDERED,
                    expectedDate = expectedDate?.takeIf { it.isNotBlank() },
                    totalAmount = total,
                    notes = notes?.trim()?.takeIf { it.isNotBlank() },
                    createdBy = authRepository.currentUserId
                )
            ) { select() }
            .decodeSingle<PurchaseOrder>()

        val inserts = lineItems.map { (productId, qty, cost) ->
            PurchaseOrderItemInsert(
                purchaseOrderId = createdPo.id,
                productId = productId,
                orderedQty = qty,
                unitCost = cost
            )
        }
        supabase.from("purchase_order_items").insert(inserts)
        createdPo
    }

    suspend fun receivePurchaseOrder(poId: String): Result<Unit> = runCatching {
        supabase.postgrest.rpc(
            function = "receive_purchase_order",
            parameters = buildJsonObject {
                put("p_po_id", poId)
            }
        )
    }

    suspend fun cancelPurchaseOrder(poId: String): Result<Unit> = runCatching {
        supabase.from("purchase_orders")
            .update({ set("status", PoStatus.CANCELLED.dbValue) }) {
                filter { eq("id", poId) }
            }
    }
}
