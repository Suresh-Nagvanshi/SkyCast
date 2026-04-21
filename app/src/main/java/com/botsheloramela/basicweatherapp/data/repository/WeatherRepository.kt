package com.botsheloramela.basicweatherapp.data.repository

import com.botsheloramela.basicweatherapp.data.model.CurrentWeather
import com.botsheloramela.basicweatherapp.data.model.WeatherForecast

/**
 * Repository for weather data.
 */
interface WeatherRepository {

    suspend fun getWeatherForecast(latitude: Double, longitude: Double): WeatherForecast

    suspend fun getCurrentWeather(latitude: Double, longitude: Double): CurrentWeather

    // ADD THESE TWO LINES:
    suspend fun getWeatherForecastByCity(cityName: String): WeatherForecast

    suspend fun getCurrentWeatherByCity(cityName: String): CurrentWeather
}