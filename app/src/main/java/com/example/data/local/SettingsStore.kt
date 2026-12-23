package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import com.example.data.model.TemperatureUnit
import com.example.data.model.ThemeMode
import com.example.data.model.WeatherSettings
import com.example.data.model.WindSpeedUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.weatherDataStore by preferencesDataStore(name = "weather_pro_settings")

class SettingsStore(private val context: Context) {

  private object Keys {
    val TEMP_UNIT = stringPreferencesKey("temp_unit")
    val WIND_UNIT = stringPreferencesKey("wind_unit")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val LANGUAGE = stringPreferencesKey("language")
    val SEVERE_ALERTS = booleanPreferencesKey("severe_alerts_enabled")
    val DAILY_REPORT = booleanPreferencesKey("daily_report_enabled")
    val DAILY_REPORT_HOUR = intPreferencesKey("daily_report_hour")
    val ACTIVE_LOCATION_KEY = stringPreferencesKey("active_location_key")
    val SEEN_LOCATION_EXPLANATION = booleanPreferencesKey("seen_location_explanation")
  }

  val settingsFlow: Flow<WeatherSettings> =
    context.weatherDataStore.data.map { prefs ->
      WeatherSettings(
        temperatureUnit =
          prefs[Keys.TEMP_UNIT]?.let { runCatching { TemperatureUnit.valueOf(it) }.getOrNull() }
            ?: TemperatureUnit.CELSIUS,
        windSpeedUnit =
          prefs[Keys.WIND_UNIT]?.let { runCatching { WindSpeedUnit.valueOf(it) }.getOrNull() }
            ?: WindSpeedUnit.KMH,
        themeMode =
          prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.DARK,
        language =
          prefs[Keys.LANGUAGE]?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() }
            ?: AppLanguage.EN,
        severeAlertsEnabled = prefs[Keys.SEVERE_ALERTS] ?: true,
        dailyReportEnabled = prefs[Keys.DAILY_REPORT] ?: true,
        dailyReportHour = prefs[Keys.DAILY_REPORT_HOUR] ?: 7,
        activeLocationKey = prefs[Keys.ACTIVE_LOCATION_KEY] ?: WeatherSettings.DEFAULT_LOCATION_KEY,
        hasSeenLocationExplanation = prefs[Keys.SEEN_LOCATION_EXPLANATION] ?: false,
      )
    }

  suspend fun setTemperatureUnit(unit: TemperatureUnit) {
    context.weatherDataStore.edit { it[Keys.TEMP_UNIT] = unit.name }
  }

  suspend fun setWindSpeedUnit(unit: WindSpeedUnit) {
    context.weatherDataStore.edit { it[Keys.WIND_UNIT] = unit.name }
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.weatherDataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun setLanguage(language: AppLanguage) {
    context.weatherDataStore.edit { it[Keys.LANGUAGE] = language.name }
  }

  suspend fun setSevereAlertsEnabled(enabled: Boolean) {
    context.weatherDataStore.edit { it[Keys.SEVERE_ALERTS] = enabled }
  }

  suspend fun setDailyReportEnabled(enabled: Boolean) {
    context.weatherDataStore.edit { it[Keys.DAILY_REPORT] = enabled }
  }

  suspend fun setDailyReportHour(hour: Int) {
    context.weatherDataStore.edit { it[Keys.DAILY_REPORT_HOUR] = hour.coerceIn(5, 22) }
  }

  suspend fun setActiveLocationKey(key: String) {
    context.weatherDataStore.edit { it[Keys.ACTIVE_LOCATION_KEY] = key }
  }

  suspend fun markLocationExplanationSeen() {
    context.weatherDataStore.edit { it[Keys.SEEN_LOCATION_EXPLANATION] = true }
  }
}
