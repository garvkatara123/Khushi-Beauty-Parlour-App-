package com.example.data.api

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {
    const val DEFAULT_BASE_URL = "https://YOUR-BACKEND-DOMAIN/"

    @Volatile
    private var currentBaseUrl: String = DEFAULT_BASE_URL

    @Volatile
    private var apiService: ParlourApiService? = null

    private val moshi: Moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    fun getBaseUrl(): String = currentBaseUrl

    fun isConfigured(): Boolean {
        return currentBaseUrl.isNotBlank() &&
                !currentBaseUrl.contains("YOUR-BACKEND-DOMAIN", ignoreCase = true)
    }

    fun updateBaseUrl(newUrl: String) {
        val sanitized = if (newUrl.endsWith("/")) newUrl else "$newUrl/"
        if (sanitized != currentBaseUrl) {
            currentBaseUrl = sanitized
            apiService = createService(sanitized)
        }
    }

    fun getService(): ParlourApiService {
        return apiService ?: synchronized(this) {
            apiService ?: createService(currentBaseUrl).also { apiService = it }
        }
    }

    private fun createService(baseUrl: String): ParlourApiService {
        val validUrl = try {
            if (baseUrl.startsWith("http://") || baseUrl.startsWith("https://")) baseUrl
            else "https://$baseUrl"
        } catch (e: Exception) {
            DEFAULT_BASE_URL
        }

        return Retrofit.Builder()
            .baseUrl(validUrl)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(ParlourApiService::class.java)
    }
}
