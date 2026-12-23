package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SettingsStore
import com.example.data.local.WeatherDatabase
import com.example.data.location.LocationProvider
import com.example.data.model.AppLanguage
import com.example.data.model.CitySearchResult
import com.example.data.model.RadarTimeline
import com.example.data.model.SavedLocation
import com.example.data.model.TemperatureUnit
import com.example.data.model.ThemeMode
import com.example.data.model.WeatherBundle
import com.example.data.model.WeatherSettings
import com.example.data.model.WeatherUiState
import com.example.data.model.WindSpeedUnit
import com.example.data.repository.WeatherRepository
import com.example.util.NotificationHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab {
  WEATHER,
  FORECAST,
  RADAR,
  CITIES,
}

class WeatherViewModel(application: Application) : AndroidViewModel(application) {

  private val appContext = application.applicationContext
  private val settingsStore = SettingsStore(appContext)
  private val database = WeatherDatabase.getInstance(appContext)
  private val repository = WeatherRepository(database.weatherDao())
  val locationProvider = LocationProvider(appContext)

  val settings: StateFlow<WeatherSettings> =
    settingsStore.settingsFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = WeatherSettings(),
    )

  val savedLocations: StateFlow<List<SavedLocation>> =
    repository.savedLocationsFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = emptyList(),
    )

  private val _weatherState = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
  val weatherState: StateFlow<WeatherUiState> = _weatherState.asStateFlow()

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  private val _searchResults = MutableStateFlow<List<CitySearchResult>>(emptyList())
  val searchResults: StateFlow<List<CitySearchResult>> = _searchResults.asStateFlow()

  private val _isSearching = MutableStateFlow(false)
  val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

  private val _searchError = MutableStateFlow<String?>(null)
  val searchError: StateFlow<String?> = _searchError.asStateFlow()

  private val _radarTimeline = MutableStateFlow<RadarTimeline?>(null)
  val radarTimeline: StateFlow<RadarTimeline?> = _radarTimeline.asStateFlow()

  private val _isRadarLoading = MutableStateFlow(false)
  val isRadarLoading: StateFlow<Boolean> = _isRadarLoading.asStateFlow()

  private val _radarError = MutableStateFlow<String?>(null)
  val radarError: StateFlow<String?> = _radarError.asStateFlow()

  private val _isLocatingGps = MutableStateFlow(false)
  val isLocatingGps: StateFlow<Boolean> = _isLocatingGps.asStateFlow()

  private val _statusMessage = MutableStateFlow<String?>(null)
  val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

  private var searchJob: Job? = null
  private var lastNotifiedAlertId: String? = null

  init {
    NotificationHelper.ensureChannels(appContext)
    bootstrap()
  }

  private fun bootstrap() {
    viewModelScope.launch {
      repository.ensureInitialLocationsSeeded()
      val currentSettings = settingsStore.settingsFlow.first()
      val targetLoc =
        repository.getLocationByKey(currentSettings.activeLocationKey)
          ?: repository.getLocationByKey(WeatherSettings.DEFAULT_LOCATION_KEY)

      if (targetLoc != null) {
        loadWeatherFor(
          locationKey = targetLoc.locationKey,
          cityName = targetLoc.name,
          region = targetLoc.region,
          country = targetLoc.country,
          latitude = targetLoc.latitude,
          longitude = targetLoc.longitude,
          timezoneHint = targetLoc.timezone,
        )
      } else {
        loadWeatherFor(
          locationKey = WeatherSettings.DEFAULT_LOCATION_KEY,
          cityName = "New York",
          region = "New York",
          country = "United States",
          latitude = 40.7128,
          longitude = -74.0060,
          timezoneHint = "America/New_York",
        )
      }

      // If GPS permission is already granted and active key is GPS, refresh silently
      if (locationProvider.hasLocationPermission() && currentSettings.activeLocationKey == "gps_current") {
        refreshGpsLocation(silent = true)
      }

      loadRadarTimeline()
    }
  }

  fun refreshActiveWeather() {
    val current = (_weatherState.value as? WeatherUiState.Success)?.bundle
    if (current != null) {
      loadWeatherFor(
        locationKey = current.locationKey,
        cityName = current.cityName,
        region = current.region,
        country = current.country,
        latitude = current.latitude,
        longitude = current.longitude,
        timezoneHint = current.timezone,
      )
    } else {
      bootstrap()
    }
  }

  fun selectSavedLocation(location: SavedLocation) {
    viewModelScope.launch {
      settingsStore.setActiveLocationKey(location.locationKey)
      loadWeatherFor(
        locationKey = location.locationKey,
        cityName = location.name,
        region = location.region,
        country = location.country,
        latitude = location.latitude,
        longitude = location.longitude,
        timezoneHint = location.timezone,
      )
    }
  }

  fun addAndSelectCity(result: CitySearchResult) {
    viewModelScope.launch {
      repository.saveCity(result)
      settingsStore.setActiveLocationKey(result.locationKey)
      _searchQuery.value = ""
      _searchResults.value = emptyList()
      loadWeatherFor(
        locationKey = result.locationKey,
        cityName = result.name,
        region = result.region,
        country = result.country,
        latitude = result.latitude,
        longitude = result.longitude,
        timezoneHint = result.timezone,
      )
      _statusMessage.value = "Added ${result.name}"
    }
  }

  fun removeCity(location: SavedLocation) {
    viewModelScope.launch {
      repository.removeCity(location.locationKey)
      if (settings.value.activeLocationKey == location.locationKey) {
        val next = savedLocations.value.firstOrNull { it.locationKey != location.locationKey }
        if (next != null) {
          selectSavedLocation(next)
        }
      }
      _statusMessage.value = "Removed ${location.name}"
    }
  }

  fun refreshGpsLocation(silent: Boolean = false) {
    viewModelScope.launch {
      if (!locationProvider.hasLocationPermission()) {
        if (!silent) _statusMessage.value = "Location permission is required for GPS weather."
        return@launch
      }
      _isLocatingGps.value = true
      val resolved = locationProvider.fetchCurrentLocation()
      _isLocatingGps.value = false
      if (resolved == null) {
        if (!silent) _statusMessage.value = "Could not detect GPS coordinates. Try again outdoors."
        return@launch
      }
      val key =
        repository.saveOrUpdateGpsLocation(
          cityName = resolved.cityName,
          region = resolved.region,
          country = resolved.country,
          latitude = resolved.latitude,
          longitude = resolved.longitude,
        )
      settingsStore.setActiveLocationKey(key)
      loadWeatherFor(
        locationKey = key,
        cityName = resolved.cityName,
        region = resolved.region,
        country = resolved.country,
        latitude = resolved.latitude,
        longitude = resolved.longitude,
        timezoneHint = "auto",
      )
      if (!silent) _statusMessage.value = "Updated to GPS: ${resolved.cityName}"
    }
  }

  private fun loadWeatherFor(
    locationKey: String,
    cityName: String,
    region: String,
    country: String,
    latitude: Double,
    longitude: Double,
    timezoneHint: String,
  ) {
    viewModelScope.launch {
      val cached = repository.getCachedWeather(locationKey)
      if (cached != null) {
        _weatherState.value = WeatherUiState.Success(bundle = cached, isRefreshing = true)
      } else {
        _weatherState.value = WeatherUiState.Loading
      }

      val result =
        repository.fetchAndCacheWeather(
          locationKey = locationKey,
          cityName = cityName,
          region = region,
          country = country,
          latitude = latitude,
          longitude = longitude,
          timezoneHint = timezoneHint,
        )

      result
        .onSuccess { fresh ->
          _weatherState.value = WeatherUiState.Success(bundle = fresh, isRefreshing = false)
          maybeDispatchSevereAlert(fresh)
        }
        .onFailure { error ->
          val fallback = cached ?: (_weatherState.value as? WeatherUiState.Success)?.bundle
          if (fallback != null) {
            _weatherState.value =
              WeatherUiState.Success(
                bundle = fallback.copy(isFromCache = true),
                isRefreshing = false,
                syncErrorMessage = "Showing offline data. Check your internet connection.",
              )
          } else {
            _weatherState.value =
              WeatherUiState.Error(
                message =
                  error.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Unable to reach weather service. Please check your connection.",
              )
          }
        }
    }
  }

  private fun maybeDispatchSevereAlert(bundle: WeatherBundle) {
    if (!settings.value.severeAlertsEnabled) return
    val topAlert = bundle.alerts.firstOrNull() ?: return
    val alertKey = "${bundle.locationKey}_${topAlert.id}"
    if (lastNotifiedAlertId != alertKey) {
      lastNotifiedAlertId = alertKey
      NotificationHelper.sendSevereAlert(appContext, bundle.cityName, topAlert)
    }
  }

  fun onSearchQueryChange(query: String) {
    _searchQuery.value = query
    _searchError.value = null
    searchJob?.cancel()
    if (query.trim().length < 2) {
      _searchResults.value = emptyList()
      _isSearching.value = false
      return
    }
    searchJob =
      viewModelScope.launch {
        _isSearching.value = true
        delay(350)
        repository
          .searchCities(query, settings.value.language.code)
          .onSuccess { _searchResults.value = it }
          .onFailure { _searchError.value = "Search failed. Check your connection." }
        _isSearching.value = false
      }
  }

  fun loadRadarTimeline() {
    viewModelScope.launch {
      _isRadarLoading.value = true
      _radarError.value = null
      repository
        .fetchRadarTimeline()
        .onSuccess { _radarTimeline.value = it }
        .onFailure { _radarError.value = "Radar feed unavailable right now." }
      _isRadarLoading.value = false
    }
  }

  fun toggleTemperatureUnit() {
    viewModelScope.launch {
      val next =
        if (settings.value.temperatureUnit == TemperatureUnit.CELSIUS) TemperatureUnit.FAHRENHEIT
        else TemperatureUnit.CELSIUS
      settingsStore.setTemperatureUnit(next)
    }
  }

  fun setTemperatureUnit(unit: TemperatureUnit) {
    viewModelScope.launch { settingsStore.setTemperatureUnit(unit) }
  }

  fun setWindSpeedUnit(unit: WindSpeedUnit) {
    viewModelScope.launch { settingsStore.setWindSpeedUnit(unit) }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { settingsStore.setThemeMode(mode) }
  }

  fun setLanguage(language: AppLanguage) {
    viewModelScope.launch { settingsStore.setLanguage(language) }
  }

  fun setSevereAlertsEnabled(enabled: Boolean) {
    viewModelScope.launch { settingsStore.setSevereAlertsEnabled(enabled) }
  }

  fun setDailyReportEnabled(enabled: Boolean) {
    viewModelScope.launch { settingsStore.setDailyReportEnabled(enabled) }
  }

  fun setDailyReportHour(hour: Int) {
    viewModelScope.launch { settingsStore.setDailyReportHour(hour) }
  }

  fun markLocationExplanationSeen() {
    viewModelScope.launch { settingsStore.markLocationExplanationSeen() }
  }

  fun sendDailyReportPreview(): Boolean {
    val bundle = (_weatherState.value as? WeatherUiState.Success)?.bundle ?: return false
    val sent = NotificationHelper.sendDailyReport(appContext, bundle, settings.value.temperatureUnit)
    _statusMessage.value =
      if (sent) "Daily weather report notification sent!"
      else "Enable notification permission to receive weather reports."
    return sent
  }

  fun clearStatusMessage() {
    _statusMessage.value = null
  }
}
