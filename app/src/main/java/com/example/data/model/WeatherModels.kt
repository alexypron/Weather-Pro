package com.example.data.model

import com.squareup.moshi.JsonClass

enum class TemperatureUnit(val symbol: String, val label: String) {
  CELSIUS("°C", "Celsius (°C)"),
  FAHRENHEIT("°F", "Fahrenheit (°F)"),
}

enum class WindSpeedUnit(val symbol: String, val label: String) {
  KMH("km/h", "km/h"),
  MPH("mph", "mph"),
  MS("m/s", "m/s"),
}

enum class ThemeMode(val label: String) {
  SYSTEM("System"),
  DARK("Dark"),
  LIGHT("Light"),
}

enum class AppLanguage(val code: String, val displayName: String) {
  EN("en", "English"),
  ES("es", "Español"),
  FR("fr", "Français"),
  DE("de", "Deutsch"),
  AR("ar", "العربية"),
}

enum class WeatherScene {
  SUNNY_DAY,
  SUNRISE_SUNSET,
  CLEAR_NIGHT,
  PARTLY_CLOUDY_DAY,
  PARTLY_CLOUDY_NIGHT,
  OVERCAST,
  RAIN,
  THUNDERSTORM,
  SNOW,
  FOG,
}

enum class AlertSeverity {
  ADVISORY,
  WATCH,
  WARNING,
}

@JsonClass(generateAdapter = true)
data class WeatherAlert(
  val id: String,
  val title: String,
  val description: String,
  val severity: AlertSeverity,
  val metricLabel: String,
)

@JsonClass(generateAdapter = true)
data class CurrentWeather(
  val temperatureC: Double,
  val feelsLikeC: Double,
  val tempMinC: Double,
  val tempMaxC: Double,
  val humidityPercent: Int,
  val windSpeedKmh: Double,
  val windDirectionDeg: Int,
  val pressureHpa: Double,
  val uvIndex: Double,
  val visibilityKm: Double,
  val dewPointC: Double,
  val cloudCoverPercent: Int,
  val precipitationMm: Double,
  val weatherCode: Int,
  val isDay: Boolean,
  val conditionLabel: String,
  val conditionDescription: String,
  val localTimeIso: String,
  val sunriseIso: String,
  val sunsetIso: String,
)

@JsonClass(generateAdapter = true)
data class HourlyForecastItem(
  val timeIso: String,
  val temperatureC: Double,
  val precipitationProbability: Int,
  val precipitationMm: Double,
  val weatherCode: Int,
  val windSpeedKmh: Double,
  val windDirectionDeg: Int,
  val humidityPercent: Int,
  val uvIndex: Double,
  val visibilityKm: Double,
  val isDay: Boolean,
)

@JsonClass(generateAdapter = true)
data class DailyForecastItem(
  val dateIso: String,
  val weatherCode: Int,
  val tempMinC: Double,
  val tempMaxC: Double,
  val precipitationProbabilityMax: Int,
  val precipitationSumMm: Double,
  val windSpeedMaxKmh: Double,
  val uvIndexMax: Double,
  val sunriseIso: String,
  val sunsetIso: String,
  val conditionLabel: String,
  val conditionDescription: String,
)

@JsonClass(generateAdapter = true)
data class AirQuality(
  val usAqi: Int,
  val category: String,
  val description: String,
  val pm25: Double,
  val pm10: Double,
  val ozone: Double,
)

@JsonClass(generateAdapter = true)
data class WeatherBundle(
  val locationKey: String,
  val cityName: String,
  val region: String,
  val country: String,
  val latitude: Double,
  val longitude: Double,
  val timezone: String,
  val current: CurrentWeather,
  val hourly: List<HourlyForecastItem>,
  val daily: List<DailyForecastItem>,
  val airQuality: AirQuality?,
  val alerts: List<WeatherAlert>,
  val lastUpdatedEpochMs: Long,
  val isFromCache: Boolean = false,
)

data class SavedLocation(
  val locationKey: String,
  val name: String,
  val region: String,
  val country: String,
  val latitude: Double,
  val longitude: Double,
  val timezone: String,
  val isCurrentGps: Boolean = false,
  val cachedTempC: Double? = null,
  val cachedWeatherCode: Int? = null,
  val cachedIsDay: Boolean = true,
  val cachedCondition: String? = null,
  val lastUpdatedEpochMs: Long = 0L,
)

data class CitySearchResult(
  val name: String,
  val region: String,
  val country: String,
  val latitude: Double,
  val longitude: Double,
  val timezone: String,
) {
  val locationKey: String
    get() = "${"%.3f".format(latitude)}_${"%.3f".format(longitude)}"

  val displaySubtitle: String
    get() = listOf(region, country).filter { it.isNotBlank() }.joinToString(", ")
}

data class RadarFrame(
  val timeEpochSec: Long,
  val path: String,
  val isForecast: Boolean,
)

data class RadarTimeline(
  val host: String,
  val frames: List<RadarFrame>,
  val fetchedAtEpochMs: Long,
)

data class WeatherSettings(
  val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
  val windSpeedUnit: WindSpeedUnit = WindSpeedUnit.KMH,
  val themeMode: ThemeMode = ThemeMode.DARK,
  val language: AppLanguage = AppLanguage.EN,
  val severeAlertsEnabled: Boolean = true,
  val dailyReportEnabled: Boolean = true,
  val dailyReportHour: Int = 7,
  val activeLocationKey: String = DEFAULT_LOCATION_KEY,
  val hasSeenLocationExplanation: Boolean = false,
) {
  companion object {
    const val DEFAULT_LOCATION_KEY = "40.713_-74.006"
  }
}

sealed interface WeatherUiState {
  data object Loading : WeatherUiState

  data class Success(
    val bundle: WeatherBundle,
    val isRefreshing: Boolean = false,
    val syncErrorMessage: String? = null,
  ) : WeatherUiState

  data class Error(val message: String) : WeatherUiState
}
