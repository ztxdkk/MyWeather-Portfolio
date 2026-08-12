package com.example.myweather.repository

import com.example.myweather.domain.WeatherFailure
import com.example.myweather.domain.WeatherSnapshot
import com.example.myweather.BuildConfig
import com.example.myweather.network.RetrofitManager
import com.example.myweather.network.WeatherApi
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import retrofit2.HttpException

interface WeatherRepositoryContract {
    suspend fun getWeather(city: String, apiKey: String): Result<WeatherSnapshot>
}

class WeatherRepository(
    private val weatherApi: WeatherApi = RetrofitManager.api,
    private val geoApi: WeatherApi = RetrofitManager.api,
    private val configurationReady: Boolean = BuildConfig.QWEATHER_API_HOST.isNotBlank(),
    private val maxAttempts: Int = 3,
    private val delayAction: suspend (Long) -> Unit = { delay(it) }
) : WeatherRepositoryContract {

    override suspend fun getWeather(city: String, apiKey: String): Result<WeatherSnapshot> {
        return try {
            if (!configurationReady || apiKey.isBlank()) throw WeatherFailure.Configuration()

            val cityResponse = try {
                retryingRequest { geoApi.searchCity(city, apiKey) }
            } catch (httpError: HttpException) {
                if (httpError.code() == 400 || httpError.code() == 404) {
                    throw WeatherFailure.NotFound()
                }
                throw httpError
            }
            if (cityResponse.code == NOT_FOUND_CODE) throw WeatherFailure.NotFound()
            if (cityResponse.code != SUCCESS_CODE) throw WeatherFailure.Service(cityResponse.code)
            val location = cityResponse.location.firstOrNull() ?: throw WeatherFailure.NotFound()

            val weatherResponse = retryingRequest { weatherApi.getNowWeather(location.id, apiKey) }
            if (weatherResponse.code != SUCCESS_CODE) throw WeatherFailure.Service(weatherResponse.code)
            val now = weatherResponse.now ?: throw WeatherFailure.Empty()

            Result.success(
                WeatherSnapshot(
                    cityName = location.name,
                    temperature = now.temp,
                    feelsLike = now.feelsLike,
                    condition = now.text,
                    windDirection = now.windDir,
                    windScale = now.windScale
                )
            )
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (throwable: Throwable) {
            Result.failure(throwable.toWeatherFailure())
        }
    }

    private suspend fun <T> retryingRequest(block: suspend () -> T): T {
        require(maxAttempts > 0) { "maxAttempts must be positive" }
        repeat(maxAttempts - 1) { retryIndex ->
            try {
                return block()
            } catch (throwable: Throwable) {
                if (!throwable.isRetryable()) throw throwable
                delayAction(INITIAL_RETRY_DELAY_MS shl retryIndex)
            }
        }
        return block()
    }

    private fun Throwable.isRetryable(): Boolean =
        this is IOException || (this is HttpException && (code() == 429 || code() >= 500))

    private fun Throwable.toWeatherFailure(): WeatherFailure = when (this) {
        is WeatherFailure -> this
        is IOException -> WeatherFailure.Network(this)
        is HttpException -> WeatherFailure.Http(code(), this)
        else -> WeatherFailure.Unexpected(this)
    }

    private companion object {
        const val SUCCESS_CODE = "200"
        const val NOT_FOUND_CODE = "404"
        const val INITIAL_RETRY_DELAY_MS = 400L
    }
}
