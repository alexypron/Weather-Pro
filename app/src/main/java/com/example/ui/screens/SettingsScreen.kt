package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.TemperatureUnit
import com.example.data.model.ThemeMode
import com.example.data.model.WeatherSettings
import com.example.data.model.WindSpeedUnit
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadgePill
import com.example.ui.theme.AuroraMint
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LocalWeatherGlass
import com.example.ui.theme.SolarAmber
import com.example.util.AppStrings

@Composable
fun SettingsScreen(
  settings: WeatherSettings,
  strings: AppStrings,
  hasLocationPermission: Boolean,
  hasNotificationPermission: Boolean,
  onBack: () -> Unit,
  onSelectTempUnit: (TemperatureUnit) -> Unit,
  onSelectWindUnit: (WindSpeedUnit) -> Unit,
  onSelectTheme: (ThemeMode) -> Unit,
  onSelectLanguage: (AppLanguage) -> Unit,
  onToggleSevereAlerts: (Boolean) -> Unit,
  onToggleDailyReport: (Boolean) -> Unit,
  onRequestLocationPermission: () -> Unit,
  onRequestNotificationPermission: () -> Unit,
  onSendDailyReportPreview: () -> Unit,
  contentPadding: PaddingValues,
) {
  BackHandler(onBack = onBack)

  val glass = LocalWeatherGlass.current
  val context = LocalContext.current
  var showPrivacyModal by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding =
      PaddingValues(
        start = 16.dp,
        end = 16.dp,
        top = contentPadding.calculateTopPadding() + 8.dp,
        bottom = contentPadding.calculateBottomPadding() + 28.dp,
      ),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Top bar
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onBack,
          modifier = Modifier.testTag("settings_back_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = stringResource(R.string.cd_navigate_back),
            tint = Color.White,
          )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = strings.settings,
          style = MaterialTheme.typography.displayMedium,
          fontWeight = FontWeight.Bold,
          color = Color.White,
        )
      }
    }

    // Units card
    item {
      GlassCard(modifier = Modifier.fillMaxWidth()) {
        SectionHeader(title = "Temperature Units", icon = Icons.Rounded.Thermostat)
        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          TemperatureUnit.entries.forEach { unit ->
            ChoiceChipPill(
              label = unit.label,
              selected = settings.temperatureUnit == unit,
              onClick = { onSelectTempUnit(unit) },
              modifier = Modifier.weight(1f),
            )
          }
        }
        HorizontalDivider(color = glass.divider, modifier = Modifier.padding(vertical = 14.dp))
        SectionHeader(title = "Wind Speed Units", icon = Icons.Rounded.Air)
        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          WindSpeedUnit.entries.forEach { unit ->
            ChoiceChipPill(
              label = unit.label,
              selected = settings.windSpeedUnit == unit,
              onClick = { onSelectWindUnit(unit) },
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }

    // Appearance / Theme Selection
    item {
      GlassCard(modifier = Modifier.fillMaxWidth()) {
        SectionHeader(title = "Appearance", icon = Icons.Rounded.DarkMode)
        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ThemeMode.entries.forEach { mode ->
            ChoiceChipPill(
              label = mode.label,
              selected = settings.themeMode == mode,
              onClick = { onSelectTheme(mode) },
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }

    // Language selection
    item {
      GlassCard(modifier = Modifier.fillMaxWidth()) {
        SectionHeader(title = "Language", icon = Icons.Rounded.Language)
        Spacer(modifier = Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          AppLanguage.entries.chunked(3).forEach { rowItems ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              rowItems.forEach { lang ->
                ChoiceChipPill(
                  label = lang.displayName,
                  selected = settings.language == lang,
                  onClick = { onSelectLanguage(lang) },
                  modifier = Modifier.weight(1f),
                )
              }
              if (rowItems.size < 3) {
                Spacer(modifier = Modifier.weight((3 - rowItems.size).toFloat()))
              }
            }
          }
        }
      }
    }

    // Location Permissions Card
    item {
      GlassCard(modifier = Modifier.fillMaxWidth()) {
        SectionHeader(
          title = "Location Permissions",
          icon = Icons.Rounded.LocationOn,
          trailing = {
            StatusBadgePill(
              label = if (hasLocationPermission) "Granted" else "Off",
              dotColor = if (hasLocationPermission) AuroraMint else SolarAmber,
            )
          },
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = "Weather Pro uses foreground location access solely while the app is open to load local forecasts and center your rain radar. We never track you in the background.",
          style = MaterialTheme.typography.bodyMedium,
          color = glass.textSecondary,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          if (!hasLocationPermission) {
            Button(
              onClick = onRequestLocationPermission,
              modifier = Modifier.testTag("settings_enable_location_button"),
            ) {
              Text("Grant Permission")
            }
          }
          OutlinedButton(
            onClick = {
              val intent =
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                  data = Uri.fromParts("package", context.packageName, null)
                }
              context.startActivity(intent)
            },
          ) {
            Text("App Settings", color = glass.textPrimary)
          }
        }
      }
    }

    // Notifications & Daily Weather Report Card
    item {
      GlassCard(modifier = Modifier.fillMaxWidth()) {
        SectionHeader(
          title = "Alerts & Notifications",
          icon = Icons.Rounded.NotificationsActive,
          trailing = {
            StatusBadgePill(
              label = if (hasNotificationPermission) "Allowed" else "Blocked",
              dotColor = if (hasNotificationPermission) AuroraMint else SolarAmber,
            )
          },
        )
        Spacer(modifier = Modifier.height(10.dp))

        SettingsSwitchRow(
          title = "Severe Weather Alerts",
          subtitle = "Instant warnings for storms, gale winds, extreme heat/cold, and poor AQI.",
          checked = settings.severeAlertsEnabled,
          onCheckedChange = { enabled ->
            if (enabled && !hasNotificationPermission) onRequestNotificationPermission()
            onToggleSevereAlerts(enabled)
          },
        )
        HorizontalDivider(color = glass.divider, modifier = Modifier.padding(vertical = 8.dp))
        SettingsSwitchRow(
          title = "Daily Weather Report",
          subtitle = "Receive your local high, low, and rain summary notification.",
          checked = settings.dailyReportEnabled,
          onCheckedChange = { enabled ->
            if (enabled && !hasNotificationPermission) onRequestNotificationPermission()
            onToggleDailyReport(enabled)
          },
        )
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedButton(
          onClick = {
            if (!hasNotificationPermission) {
              onRequestNotificationPermission()
            } else {
              onSendDailyReportPreview()
            }
          },
          modifier = Modifier.fillMaxWidth().testTag("send_daily_report_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Send,
            contentDescription = null,
            tint = ElectricCyan,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = if (hasNotificationPermission) "Send Daily Report Notification Now" else "Allow Notifications",
            color = glass.textPrimary,
          )
        }
      }
    }

    // Privacy Policy & Attribution
    item {
      GlassCard(
        modifier = Modifier.fillMaxWidth().testTag("privacy_policy_card"),
        onClick = { showPrivacyModal = true },
      ) {
        SectionHeader(title = "Privacy Policy & Attribution", icon = Icons.Rounded.Policy)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "Zero personal tracking • Local offline cache • Weather data by Open-Meteo & radar tiles by RainViewer / CartoDB.",
          style = MaterialTheme.typography.bodyMedium,
          color = glass.textSecondary,
        )
      }
    }
  }

  if (showPrivacyModal) {
    AlertDialog(
      onDismissRequest = { showPrivacyModal = false },
      title = { Text("Privacy Policy & Data Sources") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            "Location Usage",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            "Weather Pro requests foreground location permission only when you choose GPS weather. Coordinates are sent strictly to Open-Meteo to retrieve forecasts and air quality data—never stored on external ad servers or tracked in the background.",
            style = MaterialTheme.typography.bodyMedium,
          )
          Text(
            "Local Storage & Offline Mode",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            "Your saved cities, preferences, and latest weather snapshots are cached locally on your device so forecasts remain viewable offline.",
            style = MaterialTheme.typography.bodyMedium,
          )
          Text(
            "Data Attribution",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            "• Forecasts, Air Quality & Geocoding: Open-Meteo.com (CC BY 4.0)\n• Precipitation Radar Tiles: RainViewer.com\n• Base Map Tiles: CARTO / OpenStreetMap contributors",
            style = MaterialTheme.typography.bodyMedium,
          )
        }
      },
      confirmButton = {
        TextButton(onClick = { showPrivacyModal = false }) { Text("Close") }
      },
    )
  }
}

@Composable
private fun ChoiceChipPill(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val glass = LocalWeatherGlass.current
  Surface(
    onClick = onClick,
    shape = CircleShape,
    color = if (selected) glass.accent.copy(alpha = 0.28f) else glass.chipFill.copy(alpha = 0.28f),
    border = BorderStroke(1.dp, if (selected) glass.accent else glass.cardBorder.copy(alpha = 0.5f)),
    modifier = modifier.height(48.dp),
  ) {
    Row(
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(horizontal = 10.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color = glass.textPrimary,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun SettingsSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  val glass = LocalWeatherGlass.current
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = glass.textPrimary,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = glass.textSecondary,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors =
        SwitchDefaults.colors(
          checkedThumbColor = Color.White,
          checkedTrackColor = ElectricCyan,
        ),
    )
  }
}
