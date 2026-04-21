package com.botsheloramela.basicweatherapp.ui.views

import android.Manifest
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.isEmpty
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.botsheloramela.basicweatherapp.R
import com.botsheloramela.basicweatherapp.data.model.CurrentWeather
import com.botsheloramela.basicweatherapp.data.model.WeatherItem
import com.botsheloramela.basicweatherapp.ui.components.HourlyForecastCard
import com.botsheloramela.basicweatherapp.ui.components.MainWeatherCard
import com.botsheloramela.basicweatherapp.ui.components.WeatherItemCard
import com.botsheloramela.basicweatherapp.ui.theme.BasicWeatherAppTheme
import com.botsheloramela.basicweatherapp.ui.viewmodel.HomeViewModel
import com.botsheloramela.basicweatherapp.utils.Constants.SCREEN_PADDING
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState

@OptIn(ExperimentalPermissionsApi::class)
@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun HomeView(
    viewModel: HomeViewModel
) {
    val location by viewModel.locationState
    val currentWeather by viewModel.currentWeatherState
    val searchQuery by viewModel.searchQuery // Get the search query from VM
    val permissionState = rememberPermissionState(permission = Manifest.permission.ACCESS_FINE_LOCATION)

    LaunchedEffect(Unit) {
        if (permissionState.status.isGranted) {
            viewModel.getDeviceLocation()
        } else {
            permissionState.launchPermissionRequest()
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top // Changed to Top to accommodate search bar
    ) {
        // 1. Always show the Search Bar at the top
        SearchBarSection(
            query = searchQuery,
            onQueryChange = { viewModel.onSearchQueryChange(it) },
            onSearch = { viewModel.searchByCity(it) }
        )

        // 2. Logic to display content
        if (currentWeather != null) {
            val hourlyForecast = viewModel.getCurrentAndNextForecasts()
            HomeScreenContent(currentWeather = currentWeather!!, hourlyForecast = hourlyForecast)
        } else {
            // Loading/Error States
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (location == null && searchQuery.isEmpty()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
                        Text("Fetching location...", color = Color.White)
                    }
                } else {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
                }
            }
        }
    }

    // Trigger initial load when location is found
    LaunchedEffect(location) {
        if (location != null) {
            viewModel.getWeatherForecast()
            viewModel.getCurrentWeather()
        }
    }
}

@Composable
fun SearchBarSection(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit
) {
    val keyboardController = LocalSoftwareKeyboardController.current

    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        placeholder = { Text("Search city (e.g. London)", color = Color.LightGray) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color.White) },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedBorderColor = Color.White,
            unfocusedBorderColor = Color.Gray
        ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = {
            if (query.isNotEmpty()) {
                onSearch(query)
                keyboardController?.hide()
            }
        })
    )
}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun HomeScreenContent(
    currentWeather: CurrentWeather,
    hourlyForecast: List<WeatherItem>?
) {
    var weatherIconIds: List<Int> = emptyList()
    var hourlyTemps: List<Int> = emptyList()
    var hourlyTimes: List<String> = emptyList()

    if (hourlyForecast != null) {
        hourlyTemps = hourlyForecast.map { it.main.temp.toInt() }
        hourlyTimes = hourlyForecast.map { it.dt_txt }
        weatherIconIds = hourlyForecast.map { it.weather[0].id }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = SCREEN_PADDING)
    ) {
        MainWeatherCard(
            currentTemp = currentWeather.main.temp.toInt(),
            feelsLikeTemp = currentWeather.main.feels_like.toInt(),
            weatherType = currentWeather.weather[0].main,
            location = currentWeather.name
        )
        Spacer(modifier = Modifier.height(12.dp))
        WeatherItems(currentWeather)
        Spacer(modifier = Modifier.height(12.dp))
        HourlyForecastCard(
            weatherIcons = weatherIconIds,
            hourlyTemps = hourlyTemps,
            hourlyTimes = hourlyTimes
        )
    }
}

@Composable
fun WeatherItems(currentWeather: CurrentWeather) {
    val spacing = 12.dp
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        horizontalArrangement = Arrangement.spacedBy(spacing),
        modifier = Modifier.height(120.dp) // Fixed height for the grid
    ) {
        items(3) { index ->
            WeatherItemCard(
                icon = when(index) {
                    0 -> R.drawable.wind
                    1 -> R.drawable.pressure
                    else -> R.drawable.humidity
                },
                title = when(index) {
                    0 -> "Wind"
                    1 -> "Pressure"
                    else -> "Humidity"
                },
                value = when(index) {
                    0 -> "${currentWeather.wind.speed} m/s"
                    1 -> "${currentWeather.main.pressure} hPa"
                    else -> "${currentWeather.main.humidity}%"
                }
            )
        }
    }
}