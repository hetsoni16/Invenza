package com.inventory.stockpulse.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Category(
    val id: String = "",
    val name: String,
    val description: String? = null,
    @SerialName("color_hex") val colorHex: String = "#4F46E5",
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class CategoryUpsert(
    val name: String,
    val description: String? = null,
    @SerialName("color_hex") val colorHex: String = "#4F46E5"
)
