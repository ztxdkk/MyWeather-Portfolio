package com.example.myweather.domain

data class WeatherSnapshot(
    val cityName: String,
    val temperature: String,
    val feelsLike: String,
    val condition: String,
    val windDirection: String,
    val windScale: String
)
