package com.mockmate.ai.data.remote

import com.mockmate.ai.BuildConfig

object SupabaseConfig {
    val url: String = BuildConfig.SUPABASE_URL.trimEnd('/')
    val anonKey: String = BuildConfig.SUPABASE_ANON_KEY

    val isConfigured: Boolean
        get() = url.startsWith("https://") && anonKey.isNotBlank()
}
