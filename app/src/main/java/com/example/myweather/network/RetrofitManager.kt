package com.example.myweather.network

import com.example.myweather.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitManager {
    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder().apply {
            if (BuildConfig.DEBUG) {
                addInterceptor(
                    HttpLoggingInterceptor().apply {
                        redactHeader("X-QW-Api-Key")
                        level = HttpLoggingInterceptor.Level.BASIC
                    }
                )
            }
        }.build()
    }

    val api: WeatherApi by lazy { create(BuildConfig.QWEATHER_API_HOST.ifBlank { FALLBACK_HOST }) }

    private fun create(baseUrl: String): WeatherApi = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(WeatherApi::class.java)

    private const val FALLBACK_HOST = "https://example.invalid/"
}
