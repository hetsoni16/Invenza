package com.inventory.stockpulse.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CategoryValuation(
    @SerialName("category_key") val categoryKey: String = "",
    @SerialName("category_name") val categoryName: String = "Uncategorized",
    @SerialName("color_hex") val colorHex: String = "#4F46E5",
    @SerialName("product_count") val productCount: Int = 0,
    @SerialName("total_units") val totalUnits: Int = 0,
    @SerialName("retail_value") val retailValue: Double = 0.0,
    @SerialName("cost_value") val costValue: Double = 0.0
)

data class DashboardSummary(
    val totalProducts: Int = 0,
    val totalUnits: Int = 0,
    val totalRetailValue: Double = 0.0,
    val totalCostValue: Double = 0.0,
    val inStockCount: Int = 0,
    val lowStockCount: Int = 0,
    val outOfStockCount: Int = 0,
    val openPoCount: Int = 0,
    val categoryValuations: List<CategoryValuation> = emptyList(),
    val recentMovements: List<StockMovement> = emptyList(),
    val productNameMap: Map<String, String> = emptyMap()
)
