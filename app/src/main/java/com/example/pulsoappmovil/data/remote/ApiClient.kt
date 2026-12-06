package com.example.pulsoappmovil.data.remote

import android.content.Context
import android.util.Log
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object ApiClient {

    fun createService(context: Context): PulsoApiService {
        val prefs = context.getSharedPreferences("pulso_prefs", Context.MODE_PRIVATE)

        val authInterceptor = Interceptor { chain ->
            val token = prefs.getString("auth_token", "") ?: ""
            val email = prefs.getString("user_email", "")?.lowercase()?.trim()?.ifBlank { "admin@pulso.com" } ?: "admin@pulso.com"

            Log.d("PULSO_API", "Interceptor OkHttp -> x-user-email: $email")

            val requestBuilder = chain.request().newBuilder()
                .addHeader("Accept", "application/json")
                .addHeader("Content-Type", "application/json")
                .addHeader("Cache-Control", "no-cache, no-store, must-revalidate")
                .addHeader("Pragma", "no-cache")
                .addHeader("x-user-email", email)

            if (token.isNotBlank()) {
                requestBuilder.addHeader("Authorization", "Bearer $token")
            }

            chain.proceed(requestBuilder.build())
        }

        val loggingInterceptor = HttpLoggingInterceptor { message ->
            val sanitized = message.replace(Regex("(?i)(password|token|heartRate|spo2|bp|glucose|medical)[^\"]*\"?[:=][^\",]+"), "$1=REDACTED")
            Log.d("PULSO_API", sanitized)
        }.apply {
            level = HttpLoggingInterceptor.Level.BODY
        }

        // Timeouts configurados a 30 segundos exactos sin caché HTTP
        val client = OkHttpClient.Builder()
            .cache(null)
            .addInterceptor(authInterceptor)
            .addInterceptor(loggingInterceptor)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()

        val savedUrl = prefs.getString("base_url", "") ?: ""
        val baseUrl = if (savedUrl.isNotBlank()) savedUrl else ApiConfig.BASE_URL

        val retrofit = Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        return retrofit.create(PulsoApiService::class.java)
    }
}
