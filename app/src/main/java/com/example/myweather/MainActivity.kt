package com.example.myweather

import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.example.myweather.databinding.ActivityMainBinding
import com.example.myweather.domain.WeatherSnapshot
import com.example.myweather.viewmodel.WeatherUiState
import com.example.myweather.viewmodel.WeatherViewModel

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private val viewModel: WeatherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnSearch.setOnClickListener { submitSearch() }
        binding.etCityName.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                submitSearch()
                true
            } else {
                false
            }
        }
        viewModel.uiState.observe(this, ::render)
    }

    private fun submitSearch() {
        binding.etCityName.error = null
        viewModel.search(binding.etCityName.text.toString())
    }

    private fun render(state: WeatherUiState) {
        val loading = state is WeatherUiState.Loading
        binding.pbLoading.visibility = if (loading) View.VISIBLE else View.GONE
        binding.btnSearch.isEnabled = !loading
        binding.etCityName.isEnabled = !loading

        when (state) {
            WeatherUiState.Idle -> binding.tvWeatherInfo.text = getString(R.string.search_prompt)
            WeatherUiState.Loading -> binding.tvWeatherInfo.text = getString(R.string.loading_weather)
            is WeatherUiState.Success -> renderWeather(state.weather)
            is WeatherUiState.Empty -> binding.tvWeatherInfo.text = state.message
            is WeatherUiState.Error -> {
                binding.tvWeatherInfo.text = state.message
                if (state.inputRelated) {
                    binding.etCityName.error = state.message
                }
            }
        }
    }

    private fun renderWeather(weather: WeatherSnapshot) {
        binding.tvWeatherInfo.text = getString(
            R.string.weather_summary,
            weather.cityName,
            weather.temperature,
            weather.feelsLike,
            weather.condition,
            weather.windDirection,
            weather.windScale
        )
        val background = when {
            weather.condition.contains("晴") -> R.color.weather_sunny
            weather.condition.contains("雨") -> R.color.weather_rainy
            weather.condition.contains("雪") -> R.color.weather_snowy
            weather.condition.contains("云") || weather.condition.contains("阴") ->
                R.color.weather_cloudy
            else -> R.color.surface_background
        }
        binding.rootLayout.setBackgroundColor(getColor(background))
    }
}
