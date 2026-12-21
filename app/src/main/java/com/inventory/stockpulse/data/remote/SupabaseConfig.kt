package com.inventory.stockpulse.data.remote

import com.inventory.stockpulse.BuildConfig

object SupabaseConfig {
    val url: String get() = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
    val key: String get() = BuildConfig.SUPABASE_KEY.trim()

    val isConfigured: Boolean
        get() = url.startsWith("https://") &&
            !url.contains("YOUR_PROJECT_REF") &&
            key.isNotBlank() &&
            !key.contains("YOUR_SUPABASE_")

    // Safe fallback URL prevents IllegalArgumentException during Hilt injection
    // when a developer opens the project before adding local.properties keys.
    val safeUrl: String get() = if (isConfigured) url else "https://placeholder.supabase.co"
    val safeKey: String get() = if (isConfigured) key else "placeholder-key"

    const val PRODUCT_IMAGES_BUCKET = "product-images"
}
