package com.inventory.stockpulse.data.repository

import com.inventory.stockpulse.data.model.AdjustStockResult
import com.inventory.stockpulse.data.model.Category
import com.inventory.stockpulse.data.model.CategoryUpsert
import com.inventory.stockpulse.data.model.CategoryValuation
import com.inventory.stockpulse.data.model.DashboardSummary
import com.inventory.stockpulse.data.model.MovementType
import com.inventory.stockpulse.data.model.Product
import com.inventory.stockpulse.data.model.ProductInsert
import com.inventory.stockpulse.data.model.ProductUpdate
import com.inventory.stockpulse.data.model.Profile
import com.inventory.stockpulse.data.model.PurchaseOrder
import com.inventory.stockpulse.data.model.PoStatus
import com.inventory.stockpulse.data.model.StockMovement
import com.inventory.stockpulse.data.model.StockStatus
import com.inventory.stockpulse.data.model.Supplier
import com.inventory.stockpulse.data.model.SupplierUpsert
import com.inventory.stockpulse.data.model.UserRole
import com.inventory.stockpulse.data.remote.SupabaseConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InventoryRepository @Inject constructor(
    private val supabase: SupabaseClient,
    private val authRepository: AuthRepository
) {
    // ------------------------------------------------------------------------
    // Products
    // ------------------------------------------------------------------------

    suspend fun getProducts(includeInactive: Boolean = false): Result<List<Product>> = runCatching {
        supabase.from("products")
            .select {
                if (!includeInactive) {
                    filter { eq("is_active", true) }
                }
                order("name", Order.ASCENDING)
            }
            .decodeList<Product>()
    }

    suspend fun getProductById(id: String): Result<Product?> = runCatching {
        supabase.from("products")
            .select {
                filter { eq("id", id) }
            }
            .decodeSingleOrNull<Product>()
    }

    suspend fun getProductByBarcode(barcode: String): Result<Product?> = runCatching {
        supabase.from("products")
            .select {
                filter {
                    eq("barcode", barcode.trim())
                    eq("is_active", true)
                }
            }
            .decodeSingleOrNull<Product>()
    }

    suspend fun createProduct(input: ProductInsert): Result<Product> = runCatching {
        val payload = input.copy(createdBy = authRepository.currentUserId)
        val created = supabase.from("products")
            .insert(payload) { select() }
            .decodeSingle<Product>()

        // Log opening stock if > 0
        if (created.quantity > 0) {
            runCatching {
                supabase.from("stock_movements").insert(
                    StockMovement(
                        productId = created.id,
                        movementType = MovementType.STOCK_IN,
                        quantityDelta = created.quantity,
                        previousQty = 0,
                        newQty = created.quantity,
                        unitCost = created.costPrice,
                        reason = "Opening stock",
                        performedBy = authRepository.currentUserId
                    )
                )
            }
        }
        created
    }

    suspend fun updateProduct(id: String, update: ProductUpdate): Result<Product> = runCatching {
        supabase.from("products")
            .update(update) {
                filter { eq("id", id) }
                select()
            }
            .decodeSingle<Product>()
    }

    suspend fun archiveProduct(id: String): Result<Unit> = runCatching {
        supabase.from("products")
            .update({ set("is_active", false) }) {
                filter { eq("id", id) }
            }
    }

    suspend fun restoreProduct(id: String): Result<Unit> = runCatching {
        supabase.from("products")
            .update({ set("is_active", true) }) {
                filter { eq("id", id) }
            }
    }

    // ------------------------------------------------------------------------
    // Admin: Team & Role Management
    // ------------------------------------------------------------------------

    suspend fun getAllProfiles(): Result<List<Profile>> = runCatching {
        supabase.from("profiles")
            .select { order("created_at", Order.ASCENDING) }
            .decodeList<Profile>()
    }

    suspend fun updateUserRole(userId: String, newRole: UserRole): Result<Unit> = runCatching {
        supabase.from("profiles")
            .update({ set("role", newRole.name.lowercase()) }) {
                filter { eq("id", userId) }
            }
    }

    suspend fun deleteProduct(id: String): Result<Unit> = runCatching {
        supabase.from("products").delete {
            filter { eq("id", id) }
        }
    }

    // ------------------------------------------------------------------------
    // Atomic Stock Adjustment (RPC)
    // ------------------------------------------------------------------------

    suspend fun adjustStock(
        productId: String,
        type: MovementType,
        quantity: Int,
        reason: String
    ): Result<AdjustStockResult> = runCatching {
        supabase.postgrest.rpc(
            function = "adjust_stock",
            parameters = buildJsonObject {
                put("p_product_id", productId)
                put("p_type", type.dbValue)
                put("p_quantity", quantity)
                put("p_reason", reason.trim())
            }
        ).decodeAs<AdjustStockResult>()
    }

    // ------------------------------------------------------------------------
    // Stock Movements
    // ------------------------------------------------------------------------

    suspend fun getStockMovements(
        productId: String? = null,
        limit: Long = 100
    ): Result<List<StockMovement>> = runCatching {
        supabase.from("stock_movements")
            .select {
                if (productId != null) {
                    filter { eq("product_id", productId) }
                }
                order("created_at", Order.DESCENDING)
                limit(limit)
            }
            .decodeList<StockMovement>()
    }

    // ------------------------------------------------------------------------
    // Categories
    // ------------------------------------------------------------------------

    suspend fun getCategories(): Result<List<Category>> = runCatching {
        supabase.from("categories")
            .select { order("name", Order.ASCENDING) }
            .decodeList<Category>()
    }

    suspend fun createCategory(name: String, description: String?, colorHex: String): Result<Category> =
        runCatching {
            supabase.from("categories")
                .insert(CategoryUpsert(name.trim(), description?.trim(), colorHex)) { select() }
                .decodeSingle<Category>()
        }

    suspend fun updateCategory(id: String, name: String, description: String?, colorHex: String): Result<Category> =
        runCatching {
            supabase.from("categories")
                .update(CategoryUpsert(name.trim(), description?.trim(), colorHex)) {
                    filter { eq("id", id) }
                    select()
                }
                .decodeSingle<Category>()
        }

    suspend fun deleteCategory(id: String): Result<Unit> = runCatching {
        supabase.from("categories").delete {
            filter { eq("id", id) }
        }
    }

    // ------------------------------------------------------------------------
    // Suppliers
    // ------------------------------------------------------------------------

    suspend fun getSuppliers(): Result<List<Supplier>> = runCatching {
        supabase.from("suppliers")
            .select { order("name", Order.ASCENDING) }
            .decodeList<Supplier>()
    }

    suspend fun createSupplier(input: SupplierUpsert): Result<Supplier> = runCatching {
        supabase.from("suppliers")
            .insert(input) { select() }
            .decodeSingle<Supplier>()
    }

    suspend fun updateSupplier(id: String, input: SupplierUpsert): Result<Supplier> = runCatching {
        supabase.from("suppliers")
            .update(input) {
                filter { eq("id", id) }
                select()
            }
            .decodeSingle<Supplier>()
    }

    suspend fun deleteSupplier(id: String): Result<Unit> = runCatching {
        supabase.from("suppliers").delete {
            filter { eq("id", id) }
        }
    }

    // ------------------------------------------------------------------------
    // Dashboard Summary
    // ------------------------------------------------------------------------

    suspend fun getDashboardSummary(): Result<DashboardSummary> = runCatching {
        val products = getProducts().getOrThrow()
        val movements = getStockMovements(limit = 8).getOrElse { emptyList() }
        val valuations = runCatching {
            supabase.from("v_category_valuation")
                .select()
                .decodeList<CategoryValuation>()
        }.getOrElse { emptyList() }

        val openPoCount = runCatching {
            supabase.from("purchase_orders")
                .select {
                    filter { eq("status", PoStatus.ORDERED.dbValue) }
                }
                .decodeList<PurchaseOrder>()
                .size
        }.getOrElse { 0 }

        DashboardSummary(
            totalProducts = products.size,
            totalUnits = products.sumOf { it.quantity },
            totalRetailValue = products.sumOf { it.totalRetailValue },
            totalCostValue = products.sumOf { it.totalCostValue },
            inStockCount = products.count { it.stockStatus == StockStatus.IN_STOCK },
            lowStockCount = products.count { it.stockStatus == StockStatus.LOW_STOCK },
            outOfStockCount = products.count { it.stockStatus == StockStatus.OUT_OF_STOCK },
            openPoCount = openPoCount,
            categoryValuations = valuations,
            recentMovements = movements,
            productNameMap = products.associate { it.id to it.name }
        )
    }

    // ------------------------------------------------------------------------
    // Storage: Product Image Upload
    // ------------------------------------------------------------------------

    suspend fun uploadProductImage(bytes: ByteArray, extension: String = "jpg"): Result<String> =
        runCatching {
            val filePath = "products/${UUID.randomUUID()}.$extension"
            val bucket = supabase.storage.from(SupabaseConfig.PRODUCT_IMAGES_BUCKET)
            bucket.upload(filePath, bytes) {
                upsert = true
            }
            bucket.publicUrl(filePath)
        }

    // ------------------------------------------------------------------------
    // Realtime Change Signal
    // ------------------------------------------------------------------------

    suspend fun observeProductChanges(): Flow<Unit> {
        if (!SupabaseConfig.isConfigured) return emptyFlow()
        return runCatching {
            val channel = supabase.realtime.channel("products-live")
            val flow = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
                table = "products"
            }
            channel.subscribe()
            flow.map { Unit }
        }.getOrElse { emptyFlow() }
    }
}
