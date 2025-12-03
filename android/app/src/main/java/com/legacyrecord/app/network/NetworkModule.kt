package com.legacyrecord.app.network

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Network Module for Legacy Record
 * Configures Retrofit for local server communication via Hotspot
 */
object NetworkModule {
    
    /**
     * For physical device on hotspot: use laptop's WiFi IP
     * For emulator: use 10.0.2.2
     */
    const val BASE_URL = "http://10.93.78.91:8000/"
    
/**
 * OkHttp client with logging and timeout configuration
 */
private val okHttpClient: OkHttpClient by lazy {
    val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }
    
    // Error logging interceptor
    val errorInterceptor = Interceptor { chain ->
        val request = chain.request()
        try {
            val response = chain.proceed(request)
            if (!response.isSuccessful) {
                android.util.Log.e(
                    "NetworkModule",
                    "HTTP Error ${response.code}: ${response.message} for ${request.url}"
                )
            }
            response
        } catch (e: Exception) {
            android.util.Log.e("NetworkModule", "Network request failed: ${e.message}", e)
            throw e
        }
    }
    
    OkHttpClient.Builder()
        .addInterceptor(errorInterceptor)
        .addInterceptor(loggingInterceptor)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()
}    /**
     * Retrofit instance for API calls
     */
    val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
    
    /**
     * API Service instance
     */
    val apiService: LegacyRecordApi by lazy {
        retrofit.create(LegacyRecordApi::class.java)
    }
}
