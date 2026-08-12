package com.example.myweather.network

import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class WeatherApiContractTest {
    private lateinit var server: MockWebServer
    private lateinit var api: WeatherApi

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(WeatherApi::class.java)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `city lookup uses current path query and API key header`() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """{"code":"200","location":[{"id":"101010100","name":"北京"}]}"""
            )
        )

        val response = api.searchCity("北京", "test-key")
        val request = server.takeRequest()

        assertEquals("/geo/v2/city/lookup?location=%E5%8C%97%E4%BA%AC", request.path)
        assertEquals("test-key", request.getHeader("X-QW-Api-Key"))
        assertEquals("北京", response.location.single().name)
    }

    @Test
    fun `current weather uses v7 path and parses response`() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """{"code":"200","now":{"temp":"25","feelsLike":"24","text":"晴","windDir":"东北风","windScale":"2"}}"""
            )
        )

        val response = api.getNowWeather("101010100", "test-key")
        val request = server.takeRequest()

        assertEquals("/v7/weather/now?location=101010100", request.path)
        assertEquals("test-key", request.getHeader("X-QW-Api-Key"))
        assertEquals("25", response.now?.temp)
    }
}
