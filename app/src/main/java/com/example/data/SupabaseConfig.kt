package com.example.data

import com.example.BuildConfig

object SupabaseConfig {
    val url: String
        get() = runCatching { BuildConfig.SUPABASE_URL }.getOrNull()
            ?.takeIf { it.isNotBlank() && !it.startsWith("YOUR_") }
            ?: "https://vblyvmikofbcxgqclzrn.supabase.co"

    val anonKey: String
        get() = normalizeKey(runCatching { BuildConfig.SUPABASE_ANON_KEY }.getOrNull().orEmpty())

    val bucket: String
        get() = runCatching { BuildConfig.SUPABASE_BUCKET }.getOrNull()
            ?.trim()
            ?.trim('"', '\'')
            ?.takeIf { it.isNotBlank() && !it.startsWith("YOUR_", ignoreCase = true) }
            ?: "school-files"

    val isConfigured: Boolean
        get() = validateKeyFormat(anonKey)

    fun normalizeKey(raw: String): String =
        raw.trim().trim('"', '\'').trim()

    fun validateKeyFormat(raw: String): Boolean {
        val k = normalizeKey(raw)
        if (k.isBlank()) return false
        val upper = k.uppercase()
        if (upper.startsWith("YOUR_") || upper.startsWith("MY_") || upper == "PLACEHOLDER" || upper == "NULL") {
            return false
        }
        return k.length > 20
    }

    fun isBackendKeyIssue(error: Throwable?): Boolean {
        if (!isConfigured) return true
        if (error is SupabaseKeyMissingException) return true
        val msg = error?.message.orEmpty()
        val lower = msg.lowercase()
        if (lower.contains("supabase_anon_key") || lower.contains("invalid api key") || lower.contains("no api key found")) {
            return true
        }
        if (error is SupabaseException && (error.code == 401 || error.code == 403) &&
            (lower.contains("apikey") || lower.contains("jwt") || lower.contains("unauthorized"))
        ) {
            return true
        }
        return false
    }
}

