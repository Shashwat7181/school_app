package com.example.data

import com.example.BuildConfig

object SupabaseConfig {
    val url: String
        get() = runCatching { BuildConfig.SUPABASE_URL }.getOrNull()
            ?.takeIf { it.isNotBlank() && !it.startsWith("YOUR_") }
            ?: "https://vblyvmikofbcxgqclzrn.supabase.co"

    val anonKey: String
        get() = runCatching { BuildConfig.SUPABASE_ANON_KEY }.getOrNull()?.trim().orEmpty()

    val bucket: String
        get() = runCatching { BuildConfig.SUPABASE_BUCKET }.getOrNull()
            ?.takeIf { it.isNotBlank() && !it.startsWith("YOUR_") }
            ?: "school-files"

    val isConfigured: Boolean
        get() {
            val k = anonKey
            return k.isNotBlank() &&
                !k.startsWith("YOUR_") &&
                !k.startsWith("MY_") &&
                k.length > 20
        }
}
