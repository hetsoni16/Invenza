package com.inventory.stockpulse.ui.navigation

import android.net.Uri

object Routes {
    // Auth
    const val LOGIN = "login"
    const val SIGN_UP = "sign_up"

    // Main Bottom Nav Tabs
    const val DASHBOARD = "dashboard"
    const val PRODUCTS = "products"
    const val SCANNER = "scanner"
    const val MOVEMENTS = "movements"
    const val MORE = "more"

    // Nested Screens
    const val PRODUCT_DETAIL = "product_detail/{productId}"
    const val ADD_PRODUCT = "add_product?barcode={barcode}"
    const val EDIT_PRODUCT = "edit_product/{productId}"
    const val CATEGORIES = "categories"
    const val SUPPLIERS = "suppliers"
    const val ALERTS = "alerts"
    const val PURCHASE_ORDERS = "purchase_orders"
    const val CREATE_PO = "create_po"
    const val ADMIN_PANEL = "admin_panel"

    fun productDetail(productId: String) = "product_detail/${Uri.encode(productId)}"
    fun addProduct(barcode: String? = null) =
        if (barcode.isNullOrBlank()) "add_product" else "add_product?barcode=${Uri.encode(barcode)}"
    fun editProduct(productId: String) = "edit_product/${Uri.encode(productId)}"
}
