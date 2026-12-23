package com.example.data.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.FilterDrama
import androidx.compose.material.icons.rounded.Dehaze
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.ui.graphics.vector.ImageVector
import kotlin.math.abs

data class ConditionInfo(
  val label: String,
  val description: String,
  val scene: WeatherScene,
)

object WeatherCodeMapper {

  fun describe(
    code: Int,
    isDay: Boolean,
    isTwilight: Boolean = false,
  ): ConditionInfo {
    return when (code) {
      0 ->
        ConditionInfo(
          label = if (isDay) "Clear & Sunny" else "Clear Sky",
          description =
            if (isDay) "Bright sunshine with crisp, open skies."
            else "Calm, starlit night with excellent clarity.",
          scene =
            when {
              isTwilight -> WeatherScene.SUNRISE_SUNSET
              isDay -> WeatherScene.SUNNY_DAY
              else -> WeatherScene.CLEAR_NIGHT
            },
        )
      1 ->
        ConditionInfo(
          label = if (isDay) "Mostly Clear" else "Mainly Clear",
          description = "A few light clouds drifting across a serene sky.",
          scene =
            when {
              isTwilight -> WeatherScene.SUNRISE_SUNSET
              isDay -> WeatherScene.SUNNY_DAY
              else -> WeatherScene.CLEAR_NIGHT
            },
        )
      2 ->
        ConditionInfo(
          label = "Partly Cloudy",
          description = "Balanced mix of sky breaks and drifting cloud banks.",
          scene =
            when {
              isTwilight -> WeatherScene.SUNRISE_SUNSET
              isDay -> WeatherScene.PARTLY_CLOUDY_DAY
              else -> WeatherScene.PARTLY_CLOUDY_NIGHT
            },
        )
      3 ->
        ConditionInfo(
          label = "Overcast",
          description = "Dense cloud canopy softening daylight across the horizon.",
          scene = WeatherScene.OVERCAST,
        )
      45, 48 ->
        ConditionInfo(
          label = if (code == 48) "Rime Fog" else "Foggy",
          description = "Low mist reducing surface visibility—use care on roads.",
          scene = WeatherScene.FOG,
        )
      51, 53, 55 ->
        ConditionInfo(
          label = "Light Drizzle",
          description = "Fine mist-like rain falling intermittently.",
          scene = WeatherScene.RAIN,
        )
      56, 57 ->
        ConditionInfo(
          label = "Freezing Drizzle",
          description = "Supercooled drizzle that may glaze exposed surfaces.",
          scene = WeatherScene.SNOW,
        )
      61 ->
        ConditionInfo(
          label = "Light Rain",
          description = "Gentle passing rainfall beneath cool cloud cover.",
          scene = WeatherScene.RAIN,
        )
      63 ->
        ConditionInfo(
          label = "Moderate Rain",
          description = "Steady rain showers—keep an umbrella close at hand.",
          scene = WeatherScene.RAIN,
        )
      65 ->
        ConditionInfo(
          label = "Heavy Rain",
          description = "Intense rainfall with wet roads and reduced visibility.",
          scene = WeatherScene.RAIN,
        )
      66, 67 ->
        ConditionInfo(
          label = "Freezing Rain",
          description = "Icy rainfall creating slick outdoor conditions.",
          scene = WeatherScene.SNOW,
        )
      71, 73, 75, 77 ->
        ConditionInfo(
          label =
            when (code) {
              71 -> "Light Snow"
              73 -> "Snowfall"
              75 -> "Heavy Snow"
              else -> "Snow Grains"
            },
          description = "Crisp drifting snowflakes across wintry twilight skies.",
          scene = WeatherScene.SNOW,
        )
      80, 81, 82 ->
        ConditionInfo(
          label =
            when (code) {
              80 -> "Passing Showers"
              81 -> "Rain Showers"
              else -> "Torrential Showers"
            },
          description = "Bursting rain cells moving quickly overhead.",
          scene = WeatherScene.RAIN,
        )
      85, 86 ->
        ConditionInfo(
          label = "Snow Showers",
          description = "Intermittent snow squalls with shifting visibility.",
          scene = WeatherScene.SNOW,
        )
      95 ->
        ConditionInfo(
          label = "Thunderstorm",
          description = "Active electrical storm with gusty winds and heavy rain.",
          scene = WeatherScene.THUNDERSTORM,
        )
      96, 99 ->
        ConditionInfo(
          label = "Severe Storm",
          description = "Dangerous thunderstorm with potential hail and strong gusts.",
          scene = WeatherScene.THUNDERSTORM,
        )
      else ->
        ConditionInfo(
          label = "Cloudy",
          description = "Changing atmospheric conditions overhead.",
          scene = if (isDay) WeatherScene.PARTLY_CLOUDY_DAY else WeatherScene.PARTLY_CLOUDY_NIGHT,
        )
    }
  }

  fun iconFor(code: Int, isDay: Boolean): ImageVector {
    return when (code) {
      0, 1 -> if (isDay) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay
      2 -> if (isDay) Icons.Rounded.FilterDrama else Icons.Rounded.WbCloudy
      3 -> Icons.Rounded.Cloud
      45, 48 -> Icons.Rounded.Dehaze
      51, 53, 55, 56, 57 -> Icons.Rounded.Grain
      61, 63, 65, 66, 67, 80, 81, 82 -> Icons.Rounded.WaterDrop
      71, 73, 75, 77, 85, 86 -> Icons.Rounded.AcUnit
      95, 96, 99 -> Icons.Rounded.Thunderstorm
      else -> if (isDay) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay
    }
  }

  fun isTwilightMoment(localTimeIso: String, sunriseIso: String, sunsetIso: String): Boolean {
    val localMins = parseMinutesOfDay(localTimeIso) ?: return false
    val riseMins = parseMinutesOfDay(sunriseIso) ?: return false
    val setMins = parseMinutesOfDay(sunsetIso) ?: return false
    return abs(localMins - riseMins) <= 45 || abs(localMins - setMins) <= 45
  }

  fun parseMinutesOfDay(iso: String): Int? {
    val tIndex = iso.indexOf('T')
    if (tIndex == -1 || iso.length < tIndex + 6) return null
    val hour = iso.substring(tIndex + 1, tIndex + 3).toIntOrNull() ?: return null
    val minute = iso.substring(tIndex + 4, tIndex + 6).toIntOrNull() ?: return null
    return hour * 60 + minute
  }

  fun aqiCategory(aqi: Int): Pair<String, String> =
    when {
      aqi <= 50 -> "Good" to "Air quality is clean and poses little or no risk."
      aqi <= 100 -> "Moderate" to "Acceptable quality; sensitive groups should pace outdoor effort."
      aqi <= 150 -> "Sensitive" to "Unhealthy for sensitive groups—limit prolonged exertion."
      aqi <= 200 -> "Unhealthy" to "Everyone may begin experiencing health effects."
      aqi <= 300 -> "Very Unhealthy" to "Health alert—consider reducing outdoor exposure."
      else -> "Hazardous" to "Emergency conditions—avoid outdoor activity."
    }

  fun deriveAlerts(
    current: CurrentWeather,
    dailyToday: DailyForecastItem?,
    airQuality: AirQuality?,
  ): List<WeatherAlert> {
    val alerts = mutableListOf<WeatherAlert>()
    if (current.weatherCode in listOf(95, 96, 99)) {
      alerts +=
        WeatherAlert(
          id = "storm_${current.weatherCode}",
          title = if (current.weatherCode == 95) "Thunderstorm Warning" else "Severe Hail Storm Warning",
          description = "Electrical storm activity detected nearby. Seek sturdy shelter indoors and avoid open terrain.",
          severity = AlertSeverity.WARNING,
          metricLabel = "Storm Cell",
        )
    }
    if (current.weatherCode in listOf(65, 82) || (dailyToday?.precipitationSumMm ?: 0.0) >= 25.0) {
      alerts +=
        WeatherAlert(
          id = "heavy_rain",
          title = "Heavy Rain Advisory",
          description = "Significant rainfall may cause localized ponding and reduced driving visibility.",
          severity = AlertSeverity.WATCH,
          metricLabel = "${"%.1f".format(dailyToday?.precipitationSumMm ?: current.precipitationMm)} mm",
        )
    }
    if (current.windSpeedKmh >= 45.0 || (dailyToday?.windSpeedMaxKmh ?: 0.0) >= 55.0) {
      alerts +=
        WeatherAlert(
          id = "high_wind",
          title = "High Wind Advisory",
          description = "Strong gusts expected. Secure loose outdoor items and watch for crosswinds.",
          severity = if (current.windSpeedKmh >= 65.0) AlertSeverity.WARNING else AlertSeverity.WATCH,
          metricLabel = "${current.windSpeedKmh.toInt()} km/h",
        )
    }
    if (current.temperatureC >= 37.0) {
      alerts +=
        WeatherAlert(
          id = "extreme_heat",
          title = "Extreme Heat Warning",
          description = "Dangerous heat stress conditions. Hydrate frequently and stay in shaded or cooled spaces.",
          severity = AlertSeverity.WARNING,
          metricLabel = "${current.temperatureC.toInt()}°C",
        )
    } else if (current.temperatureC <= -5.0) {
      alerts +=
        WeatherAlert(
          id = "freeze_warning",
          title = "Freeze Advisory",
          description = "Sub-freezing temperatures present. Protect pipes and dress in insulated layers.",
          severity = AlertSeverity.WATCH,
          metricLabel = "${current.temperatureC.toInt()}°C",
        )
    }
    if (current.uvIndex >= 8.0) {
      alerts +=
        WeatherAlert(
          id = "uv_extreme",
          title = "Very High UV Advisory",
          description = "Unprotected skin can burn quickly. Wear SPF 30+, sunglasses, and seek shade midday.",
          severity = AlertSeverity.ADVISORY,
          metricLabel = "UV ${"%.1f".format(current.uvIndex)}",
        )
    }
    if (airQuality != null && airQuality.usAqi > 100) {
      alerts +=
        WeatherAlert(
          id = "air_quality",
          title = "Air Quality Alert",
          description = airQuality.description,
          severity = if (airQuality.usAqi > 150) AlertSeverity.WARNING else AlertSeverity.ADVISORY,
          metricLabel = "AQI ${airQuality.usAqi}",
        )
    }
    return alerts
  }
}
