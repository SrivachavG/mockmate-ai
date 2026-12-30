package com.mockmate.ai.data.remote

import com.mockmate.ai.BuildConfig
import com.mockmate.ai.data.local.UserPreferencesDataStore
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

class SupabaseAuthInterceptor(
    private val prefs: UserPreferencesDataStore
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): okhttp3.Response {
        val original = chain.request()
        val token = runBlocking { prefs.getAccessToken() } ?: SupabaseConfig.anonKey
        val builder = original.newBuilder()
            .header("apikey", SupabaseConfig.anonKey)
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
        return chain.proceed(builder.build())
    }
}

class RetrofitClient(prefs: UserPreferencesDataStore) {
    private val logging = HttpLoggingInterceptor().apply {
        level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(SupabaseAuthInterceptor(prefs))
        .addInterceptor(logging)
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val baseUrl = if (SupabaseConfig.isConfigured) {
        SupabaseConfig.url + "/"
    } else {
        "https://placeholder.supabase.co/"
    }

    private val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val authApi: SupabaseAuthApi = retrofit.create(SupabaseAuthApi::class.java)
    val restApi: SupabaseRestApi = retrofit.create(SupabaseRestApi::class.java)
    val edgeFunctionsApi: EdgeFunctionsApi = retrofit.create(EdgeFunctionsApi::class.java)
}
