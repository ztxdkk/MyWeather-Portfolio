package com.example.myweather.repository

import com.example.myweather.bean.CityLocation
import com.example.myweather.bean.CitySearchResponse
import com.example.myweather.bean.Now
import com.example.myweather.bean.NowWeatherResponse
import com.example.myweather.domain.WeatherFailure
import com.example.myweather.network.WeatherApi
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class WeatherRepositoryTest {
    @Test
    fun `successful city and weather responses become snapshot`() = runTest {
        val geo = FakeWeatherApi(cityResponse = { successfulCity() })
        val weather = FakeWeatherApi(weatherResponse = { successfulWeather() })
        val repository = WeatherRepository(
            weather,
            geo,
            configurationReady = true,
            delayAction = {}
        )

        val result = repository.getWeather("北京", "test-key")

        assertTrue(result.isSuccess)
        assertEquals("北京", result.getOrThrow().cityName)
        assertEquals("25", result.getOrThrow().temperature)
    }

    @Test
    fun `empty city result becomes not found`() = runTest {
        val geo = FakeWeatherApi(cityResponse = {
            CitySearchResponse(code = "200", location = emptyList())
        })
        val repository = WeatherRepository(
            FakeWeatherApi(),
            geo,
            configurationReady = true,
            delayAction = {}
        )

        val failure = repository.getWeather("不存在", "test-key").exceptionOrNull()

        assertTrue(failure is WeatherFailure.NotFound)
    }

    @Test
    fun `IO errors retry with capped exponential delays`() = runTest {
        var attempts = 0
        val delays = mutableListOf<Long>()
        val geo = FakeWeatherApi(cityResponse = {
            attempts++
            if (attempts < 3) throw IOException("offline")
            successfulCity()
        })
        val repository = WeatherRepository(
            weatherApi = FakeWeatherApi(weatherResponse = { successfulWeather() }),
            geoApi = geo,
            configurationReady = true,
            delayAction = delays::add
        )

        val result = repository.getWeather("北京", "test-key")

        assertTrue(result.isSuccess)
        assertEquals(3, attempts)
        assertEquals(listOf(400L, 800L), delays)
    }

    @Test
    fun `non retryable HTTP error fails immediately`() = runTest {
        var attempts = 0
        val weather = FakeWeatherApi(weatherResponse = {
            attempts++
            throw httpException(400)
        })
        val repository = WeatherRepository(
            weather,
            FakeWeatherApi(cityResponse = { successfulCity() }),
            configurationReady = true,
            delayAction = {}
        )

        val failure = repository.getWeather("北京", "test-key").exceptionOrNull()

        assertEquals(1, attempts)
        assertTrue(failure is WeatherFailure.Http)
        assertEquals(400, (failure as WeatherFailure.Http).statusCode)
    }

    @Test
    fun `invalid city HTTP response becomes not found`() = runTest {
        val geo = FakeWeatherApi(cityResponse = { throw httpException(400) })
        val repository = WeatherRepository(
            FakeWeatherApi(),
            geo,
            configurationReady = true,
            delayAction = {}
        )

        val failure = repository.getWeather("ThisCityDoesNotExistXYZ", "test-key")
            .exceptionOrNull()

        assertTrue(failure is WeatherFailure.NotFound)
    }

    @Test
    fun `blank key fails before a network call`() = runTest {
        val geo = FakeWeatherApi(cityResponse = { successfulCity() })
        val repository = WeatherRepository(
            FakeWeatherApi(),
            geo,
            configurationReady = true,
            delayAction = {}
        )

        val failure = repository.getWeather("北京", "").exceptionOrNull()

        assertTrue(failure is WeatherFailure.Configuration)
        assertEquals(0, geo.cityCalls)
    }

    @Test(expected = CancellationException::class)
    fun `coroutine cancellation is propagated`() = runTest {
        val geo = FakeWeatherApi(cityResponse = { throw CancellationException("cancelled") })
        val repository = WeatherRepository(
            FakeWeatherApi(),
            geo,
            configurationReady = true,
            delayAction = {}
        )

        repository.getWeather("北京", "test-key")
    }

    private fun successfulCity() = CitySearchResponse(
        code = "200",
        location = listOf(CityLocation(id = "101010100", name = "北京"))
    )

    private fun successfulWeather() = NowWeatherResponse(
        code = "200",
        now = Now(
            temp = "25",
            feelsLike = "24",
            text = "晴",
            windDir = "东北风",
            windScale = "2"
        )
    )

    private fun httpException(code: Int): HttpException = HttpException(
        Response.error<Any>(code, "error".toResponseBody())
    )

    private class FakeWeatherApi(
        private val cityResponse: suspend () -> CitySearchResponse = {
            error("Unexpected city call")
        },
        private val weatherResponse: suspend () -> NowWeatherResponse = {
            error("Unexpected weather call")
        }
    ) : WeatherApi {
        var cityCalls = 0

        override suspend fun searchCity(query: String, key: String): CitySearchResponse {
            cityCalls++
            return cityResponse()
        }

        override suspend fun getNowWeather(
            locationId: String,
            key: String
        ): NowWeatherResponse = weatherResponse()
    }
}
