package com.example.util

import com.example.data.model.AppLanguage
import com.example.data.model.TemperatureUnit
import com.example.data.model.WindSpeedUnit
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

object WeatherFormatters {

  fun convertTemp(tempC: Double, unit: TemperatureUnit): Double =
    when (unit) {
      TemperatureUnit.CELSIUS -> tempC
      TemperatureUnit.FAHRENHEIT -> (tempC * 9.0 / 5.0) + 32.0
    }

  fun formatTemp(tempC: Double, unit: TemperatureUnit, includeUnit: Boolean = false): String {
    val value = convertTemp(tempC, unit).roundToInt()
    return if (includeUnit) "$value${unit.symbol}" else "$value°"
  }

  fun formatWind(kmh: Double, unit: WindSpeedUnit): String =
    when (unit) {
      WindSpeedUnit.KMH -> "${kmh.roundToInt()} km/h"
      WindSpeedUnit.MPH -> "${(kmh * 0.621371).roundToInt()} mph"
      WindSpeedUnit.MS -> "${"%.1f".format(kmh / 3.6)} m/s"
    }

  fun cardinalDirection(degrees: Int): String {
    val dirs = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    val normalized = ((degrees % 360) + 360) % 360
    val idx = ((normalized + 22.5) / 45.0).toInt() % 8
    return dirs[idx]
  }

  fun formatVisibility(km: Double, tempUnit: TemperatureUnit): String =
    if (tempUnit == TemperatureUnit.FAHRENHEIT) {
      "${"%.1f".format(km * 0.621371)} mi"
    } else {
      "${"%.1f".format(km)} km"
    }

  fun formatPressure(hpa: Double): String = "${hpa.roundToInt()} hPa"

  fun uvCategory(uv: Double): String =
    when {
      uv < 3.0 -> "Low"
      uv < 6.0 -> "Moderate"
      uv < 8.0 -> "High"
      uv < 11.0 -> "Very High"
      else -> "Extreme"
    }

  fun formatHourLabel(iso: String, isNow: Boolean = false): String {
    if (isNow) return "Now"
    val tIdx = iso.indexOf('T')
    if (tIdx == -1 || iso.length < tIdx + 6) return iso
    val hour = iso.substring(tIdx + 1, tIdx + 3).toIntOrNull() ?: return iso
    val amPm = if (hour < 12) "AM" else "PM"
    val display =
      when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
      }
    return "$display $amPm"
  }

  fun formatTimeOnly(iso: String): String {
    val tIdx = iso.indexOf('T')
    if (tIdx == -1 || iso.length < tIdx + 6) return "--:--"
    val hour = iso.substring(tIdx + 1, tIdx + 3).toIntOrNull() ?: return "--:--"
    val minute = iso.substring(tIdx + 4, tIdx + 6)
    val amPm = if (hour < 12) "AM" else "PM"
    val display =
      when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
      }
    return "$display:$minute $amPm"
  }

  fun formatDayName(dateIso: String, index: Int): String {
    if (index == 0) return "Today"
    if (index == 1) return "Tomorrow"
    return runCatching {
      val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
      val date = parser.parse(dateIso) ?: return@runCatching dateIso
      SimpleDateFormat("EEE", Locale.getDefault()).format(date)
    }
      .getOrDefault(dateIso)
  }

  fun formatLocalDateHeader(iso: String): String {
    val datePart = iso.substringBefore('T')
    val timePart = formatTimeOnly(iso)
    val readableDate =
      runCatching {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val date = parser.parse(datePart) ?: return@runCatching datePart
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(date)
      }
        .getOrDefault(datePart)
    return "$readableDate • $timePart"
  }

  fun formatRelativeUpdated(epochMs: Long): String {
    if (epochMs <= 0L) return "Just now"
    val diffMins = ((System.currentTimeMillis() - epochMs) / 60_000L).coerceAtLeast(0L)
    return when {
      diffMins < 1L -> "Just now"
      diffMins < 60L -> "${diffMins}m ago"
      diffMins < 1440L -> "${diffMins / 60L}h ago"
      else -> "${diffMins / 1440L}d ago"
    }
  }

  fun formatEpochTime(epochSec: Long, timezoneId: String): String =
    runCatching {
      val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
      sdf.timeZone = TimeZone.getTimeZone(timezoneId.ifBlank { "UTC" })
      sdf.format(Date(epochSec * 1000L))
    }
      .getOrDefault("--:--")

  fun daylightDuration(sunriseIso: String, sunsetIso: String): String {
    val rise = parseMinutes(sunriseIso) ?: return "--"
    val set = parseMinutes(sunsetIso) ?: return "--"
    val diff = (set - rise).coerceAtLeast(0)
    return "${diff / 60}h ${diff % 60}m"
  }

  fun solarProgress(localIso: String, sunriseIso: String, sunsetIso: String): Float {
    val now = parseMinutes(localIso) ?: return 0.5f
    val rise = parseMinutes(sunriseIso) ?: return 0.5f
    val set = parseMinutes(sunsetIso) ?: return 0.5f
    if (set <= rise) return 0.5f
    return ((now - rise).toFloat() / (set - rise).toFloat()).coerceIn(0f, 1f)
  }

  private fun parseMinutes(iso: String): Int? {
    val tIdx = iso.indexOf('T')
    if (tIdx == -1 || iso.length < tIdx + 6) return null
    val h = iso.substring(tIdx + 1, tIdx + 3).toIntOrNull() ?: return null
    val m = iso.substring(tIdx + 4, tIdx + 6).toIntOrNull() ?: return null
    return h * 60 + m
  }
}

data class AppStrings(
  val tabWeather: String,
  val tabForecast: String,
  val tabRadar: String,
  val tabCities: String,
  val feelsLike: String,
  val hourlyForecast: String,
  val sevenDayForecast: String,
  val liveDetails: String,
  val humidity: String,
  val wind: String,
  val pressure: String,
  val uvIndex: String,
  val visibility: String,
  val dewPoint: String,
  val cloudCover: String,
  val airQuality: String,
  val sunrise: String,
  val sunset: String,
  val settings: String,
  val searchHint: String,
  val savedCities: String,
  val useCurrentLocation: String,
  val rainRadar: String,
  val offlineBanner: String,
) {
  companion object {
    fun forLanguage(language: AppLanguage): AppStrings =
      when (language) {
        AppLanguage.EN ->
          AppStrings(
            tabWeather = "Weather",
            tabForecast = "Forecast",
            tabRadar = "Radar",
            tabCities = "Cities",
            feelsLike = "Feels like",
            hourlyForecast = "24-Hour Forecast",
            sevenDayForecast = "7-Day Forecast",
            liveDetails = "Live Atmospheric Details",
            humidity = "Humidity",
            wind = "Wind",
            pressure = "Pressure",
            uvIndex = "UV Index",
            visibility = "Visibility",
            dewPoint = "Dew Point",
            cloudCover = "Cloud Cover",
            airQuality = "Air Quality",
            sunrise = "Sunrise",
            sunset = "Sunset",
            settings = "Settings",
            searchHint = "Search any city worldwide...",
            savedCities = "Saved Locations",
            useCurrentLocation = "Use GPS Location",
            rainRadar = "Live Rain Radar",
            offlineBanner = "Offline cache • Updated",
          )
        AppLanguage.ES ->
          AppStrings(
            tabWeather = "Clima",
            tabForecast = "Pronóstico",
            tabRadar = "Radar",
            tabCities = "Ciudades",
            feelsLike = "Sensación",
            hourlyForecast = "Pronóstico 24 Horas",
            sevenDayForecast = "Pronóstico 7 Días",
            liveDetails = "Detalles Atmosféricos",
            humidity = "Humedad",
            wind = "Viento",
            pressure = "Presión",
            uvIndex = "Índice UV",
            visibility = "Visibilidad",
            dewPoint = "Punto de Rocío",
            cloudCover = "Nubosidad",
            airQuality = "Calidad del Aire",
            sunrise = "Amanecer",
            sunset = "Atardecer",
            settings = "Ajustes",
            searchHint = "Buscar cualquier ciudad...",
            savedCities = "Ubicaciones Guardadas",
            useCurrentLocation = "Usar GPS Actual",
            rainRadar = "Radar de Lluvia",
            offlineBanner = "Sin conexión • Actualizado",
          )
        AppLanguage.FR ->
          AppStrings(
            tabWeather = "Météo",
            tabForecast = "Prévisions",
            tabRadar = "Radar",
            tabCities = "Villes",
            feelsLike = "Ressenti",
            hourlyForecast = "Prévisions 24 Heures",
            sevenDayForecast = "Prévisions 7 Jours",
            liveDetails = "Détails Atmosphériques",
            humidity = "Humidité",
            wind = "Vent",
            pressure = "Pression",
            uvIndex = "Indice UV",
            visibility = "Visibilité",
            dewPoint = "Point de Rosée",
            cloudCover = "Nébulosité",
            airQuality = "Qualité de l'Air",
            sunrise = "Lever",
            sunset = "Coucher",
            settings = "Paramètres",
            searchHint = "Rechercher une ville...",
            savedCities = "Villes Enregistrées",
            useCurrentLocation = "Position GPS",
            rainRadar = "Radar de Pluie",
            offlineBanner = "Hors ligne • Mis à jour",
          )
        AppLanguage.DE ->
          AppStrings(
            tabWeather = "Wetter",
            tabForecast = "Vorhersage",
            tabRadar = "Radar",
            tabCities = "Städte",
            feelsLike = "Gefühlt",
            hourlyForecast = "24-Stunden-Vorhersage",
            sevenDayForecast = "7-Tage-Vorhersage",
            liveDetails = "Atmosphärendaten",
            humidity = "Luftfeuchte",
            wind = "Wind",
            pressure = "Luftdruck",
            uvIndex = "UV-Index",
            visibility = "Sichtweite",
            dewPoint = "Taupunkt",
            cloudCover = "Bewölkung",
            airQuality = "Luftqualität",
            sunrise = "Sonnenaufg.",
            sunset = "Sonnenunterg.",
            settings = "Einstellungen",
            searchHint = "Stadt weltweit suchen...",
            savedCities = "Gespeicherte Orte",
            useCurrentLocation = "GPS-Standort",
            rainRadar = "Regenradar",
            offlineBanner = "Offline-Daten • Aktualisiert",
          )
        AppLanguage.AR ->
          AppStrings(
            tabWeather = "الطقس",
            tabForecast = "التوقعات",
            tabRadar = "الرادار",
            tabCities = "المدن",
            feelsLike = "الإحساس",
            hourlyForecast = "توقعات 24 ساعة",
            sevenDayForecast = "توقعات 7 أيام",
            liveDetails = "التفاصيل الجوية المباشرة",
            humidity = "الرطوبة",
            wind = "الرياح",
            pressure = "الضغط",
            uvIndex = "الأشعة فوق البنفسجية",
            visibility = "الرؤية",
            dewPoint = "نقطة الندى",
            cloudCover = "الغيوم",
            airQuality = "جودة الهواء",
            sunrise = "الشروق",
            sunset = "الغروب",
            settings = "الإعدادات",
            searchHint = "ابحث عن أي مدينة...",
            savedCities = "المدن المحفوظة",
            useCurrentLocation = "استخدام موقع GPS",
            rainRadar = "رادار الأمطار",
            offlineBanner = "وضع غير متصل • التحديث",
          )
      }
  }
}
