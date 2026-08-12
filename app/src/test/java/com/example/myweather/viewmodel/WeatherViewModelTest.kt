package com.example.myweather.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.Observer
import com.example.myweather.domain.WeatherFailure
import com.example.myweather.domain.WeatherSnapshot
import com.example.myweather.repository.WeatherRepositoryContract
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WeatherViewModelTest {
    @get:Rule
    val instantExecutorRule = InstantTaskExecutorRule()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `success emits loading then success`() = runTest(mainDispatcherRule.dispatcher) {
        val snapshot = sampleWeather()
        val viewModel = WeatherViewModel(FakeRepository(Result.success(snapshot)))
        val states = mutableListOf<WeatherUiState>()
        val observer = Observer<WeatherUiState>(states::add)
        viewModel.uiState.observeForever(observer)

        viewModel.search("北京", "test-key")
        advanceUntilIdle()

        assertEquals(
            listOf(
                WeatherUiState.Idle,
                WeatherUiState.Loading,
                WeatherUiState.Success(snapshot)
            ),
            states
        )
        viewModel.uiState.removeObserver(observer)
    }

    @Test
    fun `failure ends loading and emits error`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = WeatherViewModel(
            FakeRepository(Result.failure(WeatherFailure.Network(Exception("offline"))))
        )
        val states = mutableListOf<WeatherUiState>()
        val observer = Observer<WeatherUiState>(states::add)
        viewModel.uiState.observeForever(observer)

        viewModel.search("北京", "test-key")
        advanceUntilIdle()

        assertEquals(WeatherUiState.Loading, states[1])
        assertEquals(
            WeatherUiState.Error("网络连接失败，请稍后重试"),
            states.last()
        )
        viewModel.uiState.removeObserver(observer)
    }

    @Test
    fun `invalid input emits error without repository call`() =
        runTest(mainDispatcherRule.dispatcher) {
            val repository = FakeRepository(Result.success(sampleWeather()))
            val viewModel = WeatherViewModel(repository)

            viewModel.search("123", "test-key")

            assertEquals(0, repository.calls)
            assertEquals(
                WeatherUiState.Error(
                    message = "城市名包含不支持的字符",
                    inputRelated = true
                ),
                viewModel.uiState.value
            )
        }

    private fun sampleWeather() = WeatherSnapshot(
        cityName = "北京",
        temperature = "25",
        feelsLike = "24",
        condition = "晴",
        windDirection = "东北风",
        windScale = "2"
    )

    private class FakeRepository(
        private val result: Result<WeatherSnapshot>
    ) : WeatherRepositoryContract {
        var calls = 0

        override suspend fun getWeather(city: String, apiKey: String): Result<WeatherSnapshot> {
            calls++
            return result
        }
    }
}
