package com.example.myweather.network

import com.example.myweather.bean.CitySearchResponse
import com.example.myweather.bean.NowWeatherResponse
import retrofit2.Call
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

interface WeatherApi {

    @GET("geo/v2/city/lookup")
    suspend fun searchCity(
        @Query("location") query: String,
        @Header("X-QW-Api-Key") key: String
    ): CitySearchResponse

    @GET("v7/weather/now")
    suspend fun getNowWeather(
        @Query("location") locationId: String,
        @Header("X-QW-Api-Key") key: String
    ): NowWeatherResponse
}
