package com.inventory.stockpulse.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class UserRole {
    @SerialName("admin") ADMIN,
    @SerialName("manager") MANAGER,
    @SerialName("staff") STAFF;

    val displayName: String
        get() = when (this) {
            ADMIN -> "Admin"
            MANAGER -> "Manager"
            STAFF -> "Staff"
        }

    val canManageCatalog: Boolean
        get() = this == ADMIN || this == MANAGER

    val canDelete: Boolean
        get() = this == ADMIN
}

@Serializable
data class Profile(
    val id: String,
    @SerialName("full_name") val fullName: String = "",
    val email: String = "",
    val role: UserRole = UserRole.STAFF,
    val phone: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)
