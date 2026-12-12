package com.example.data.remote

import com.example.BuildConfig

object SupabaseConfig {
    val url: String
        get() = BuildConfig.SUPABASE_URL.trim().trimEnd('/')

    val anonKey: String
        get() = BuildConfig.SUPABASE_ANON_KEY.trim()

    val isConfigured: Boolean
        get() = url.startsWith("https://") &&
            !url.contains("your-project-ref", ignoreCase = true) &&
            anonKey.isNotBlank() &&
            !anonKey.startsWith("YOUR_", ignoreCase = true)
}
