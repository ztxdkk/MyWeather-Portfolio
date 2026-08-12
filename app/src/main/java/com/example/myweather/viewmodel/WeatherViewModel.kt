package com.example.myweather.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myweather.BuildConfig
import com.example.myweather.domain.CityValidation
import com.example.myweather.domain.CityValidator
import com.example.myweather.domain.WeatherFailure
import com.example.myweather.domain.WeatherSnapshot
import com.example.myweather.repository.WeatherRepository
import com.example.myweather.repository.WeatherRepositoryContract
import kotlinx.coroutines.launch

class WeatherViewModel(
    private val repository: WeatherRepositoryContract = WeatherRepository()
) : ViewModel() {
    private val _uiState = MutableLiveData<WeatherUiState>(WeatherUiState.Idle)
    val uiState: LiveData<WeatherUiState> = _uiState

    fun search(input: String, apiKey: String = BuildConfig.WEATHER_API_KEY) {
        val city = when (val validation = CityValidator.validate(input)) {
            is CityValidation.Valid -> validation.city
            is CityValidation.Invalid -> {
                _uiState.value = WeatherUiState.Error(
                    message = validation.message,
                    inputRelated = true
                )
                return
            }
        }

        viewModelScope.launch {
            _uiState.value = WeatherUiState.Loading
            repository.getWeather(city, apiKey)
                .onSuccess { _uiState.value = WeatherUiState.Success(it) }
                .onFailure { failure ->
                    _uiState.value = when (failure) {
                        is WeatherFailure.NotFound, is WeatherFailure.Empty ->
                            WeatherUiState.Empty(failure.message.orEmpty())
                        else -> WeatherUiState.Error(
                            failure.message ?: "发生未知错误，请稍后重试"
                        )
                    }
                }
        }
    }
}

sealed interface WeatherUiState {
    data object Idle : WeatherUiState
    data object Loading : WeatherUiState
    data class Success(val weather: WeatherSnapshot) : WeatherUiState
    data class Empty(val message: String) : WeatherUiState
    data class Error(val message: String, val inputRelated: Boolean = false) : WeatherUiState
}
