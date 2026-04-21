package com.botsheloramela.basicweatherapp.ui.viewmodel

import android.location.Location
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.botsheloramela.basicweatherapp.data.model.CurrentWeather
import com.botsheloramela.basicweatherapp.data.model.WeatherForecast
import com.botsheloramela.basicweatherapp.data.model.WeatherItem
import com.botsheloramela.basicweatherapp.domain.usecase.GetCurrentWeatherUseCase
import com.botsheloramela.basicweatherapp.domain.usecase.GetDeviceLocationUseCase
import com.botsheloramela.basicweatherapp.domain.usecase.GetWeatherForecastUseCase
import com.botsheloramela.basicweatherapp.utils.DateTimeUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.time.Instant
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val getWeatherForecastUseCase: GetWeatherForecastUseCase,
    private val getDeviceLocationUseCase: GetDeviceLocationUseCase,
    private val getCurrentWeatherUseCase: GetCurrentWeatherUseCase
): ViewModel() {

    val locationState = mutableStateOf<Location?>(null)
    private val weatherForecastState = mutableStateOf<WeatherForecast?>(null)
    val currentWeatherState = mutableStateOf<CurrentWeather?>(null)

    // --- SEARCH FUNCTIONALITY ---
    private val _searchQuery = mutableStateOf("")
    val searchQuery: State<String> = _searchQuery

    fun onSearchQueryChange(newQuery: String) {
        _searchQuery.value = newQuery
    }

    /**
     * Search for weather by city name.
     */
    fun searchByCity(cityName: String) {
        if (cityName.isBlank()) return

        viewModelScope.launch {
            try {
                // Fetch both current weather and forecast by city name
                val current = getCurrentWeatherUseCase.byCity(cityName)
                val forecast = getWeatherForecastUseCase.byCity(cityName)

                currentWeatherState.value = current
                weatherForecastState.value = forecast

                // Clear locationState to indicate we are now in "search mode"
                // rather than "GPS mode"
                locationState.value = null
            } catch (e: Exception) {
                // You could add an error state here to show a Toast or Snackbar
                e.printStackTrace()
            }
        }
    }
    // ----------------------------

    /**
     * Fetch the device location.
     */
    fun getDeviceLocation() {
        viewModelScope.launch {
            val location = getDeviceLocationUseCase()
            locationState.value = location
        }
    }

    /**
     * Fetch the weather forecast based on the current location.
     */
    fun getWeatherForecast() {
        viewModelScope.launch {
            val location = locationState.value
            if (location != null) {
                val weatherForecast = getWeatherForecastUseCase(
                    latitude = location.latitude,
                    longitude = location.longitude
                )
                weatherForecastState.value = weatherForecast
            }
        }
    }

    /**
     * Fetch the current weather based on the current location.
     */
    fun getCurrentWeather() {
        viewModelScope.launch {
            val location = locationState.value
            if (location != null) {
                val currentWeather = getCurrentWeatherUseCase(
                    latitude = location.latitude,
                    longitude = location.longitude
                )
                currentWeatherState.value = currentWeather
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    fun getCurrentAndNextForecasts(): List<WeatherItem>? {
        val currentTime = Instant.now().epochSecond

        val sortedForecasts = weatherForecastState.value?.list?.sortedBy {
            DateTimeUtils.parseDtTxtToTimestamp(it.dt_txt)
        }

        val index = sortedForecasts?.indexOfFirst {
            DateTimeUtils.parseDtTxtToTimestamp(it.dt_txt) > currentTime
        }

        return if (index != null && index != -1) {
            // Ensure we don't go out of bounds if the list is short
            val end = (index + 5).coerceAtMost(sortedForecasts.size)
            sortedForecasts.subList(index, end)
        } else {
            emptyList()
        }
    }
}