package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AlertSeverity
import com.example.data.model.DailyForecastItem
import com.example.data.model.WeatherAlert
import com.example.data.model.WeatherBundle
import com.example.data.model.WeatherCodeMapper
import com.example.data.model.WeatherSettings
import com.example.data.model.WeatherUiState
import com.example.ui.components.AnimatedWeatherGlyph
import com.example.ui.components.GlassCard
import com.example.ui.components.HourlyTemperatureCurveChart
import com.example.ui.components.MiniRadialGauge
import com.example.ui.components.PressureBarometerArc
import com.example.ui.components.SectionHeader
import com.example.ui.components.SolarArcCard
import com.example.ui.components.SpectrumIndicatorBar
import com.example.ui.components.StatusBadgePill
import com.example.ui.components.WindCompassGauge
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertOrange
import com.example.ui.theme.AuroraMint
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LocalWeatherGlass
import com.example.ui.theme.ScaleGood
import com.example.ui.theme.ScaleHigh
import com.example.ui.theme.ScaleModerate
import com.example.ui.theme.ScaleVeryHigh
import com.example.ui.theme.SolarAmber
import com.example.util.AppStrings
import com.example.util.WeatherFormatters

@Composable
fun DashboardScreen(
  uiState: WeatherUiState,
  settings: WeatherSettings,
  strings: AppStrings,
  hasLocationPermission: Boolean,
  isLocatingGps: Boolean,
  onToggleUnit: () -> Unit,
  onRefresh: () -> Unit,
  onRequestGps: () -> Unit,
  onOpenSettings: () -> Unit,
  onOpenForecast: () -> Unit,
  onOpenRadar: () -> Unit,
  onOpenCities: () -> Unit,
  contentPadding: PaddingValues,
) {
  val glass = LocalWeatherGlass.current
  var selectedHourIdx by remember { mutableIntStateOf(0) }
  var activeAlertModal by remember { mutableStateOf<WeatherAlert?>(null) }

  when (uiState) {
    is WeatherUiState.Loading -> {
      Box(
        modifier = Modifier.fillMaxSize().padding(contentPadding),
        contentAlignment = Alignment.Center,
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          CircularProgressIndicator(color = ElectricCyan, strokeWidth = 3.dp)
          Spacer(modifier = Modifier.height(14.dp))
          Text(
            text = "Fetching live atmospheric telemetry...",
            style = MaterialTheme.typography.bodyMedium,
            color = glass.heroSubtext,
          )
        }
      }
    }
    is WeatherUiState.Error -> {
      Box(
        modifier = Modifier.fillMaxSize().padding(contentPadding).padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        GlassCard(contentPadding = PaddingValues(24.dp)) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
              imageVector = Icons.Rounded.CloudOff,
              contentDescription = null,
              tint = AlertOrange,
              modifier = Modifier.size(44.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
              text = "Weather Unavailable",
              style = MaterialTheme.typography.headlineSmall,
              color = glass.textPrimary,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = uiState.message,
              style = MaterialTheme.typography.bodyMedium,
              color = glass.textSecondary,
            )
            Spacer(modifier = Modifier.height(18.dp))
            Button(
              onClick = onRefresh,
              modifier = Modifier.testTag("retry_weather_button"),
            ) {
              Text("Try Again")
            }
          }
        }
      }
    }
    is WeatherUiState.Success -> {
      val bundle = uiState.bundle
      val current = bundle.current

      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding =
          PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
          ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Top atmospheric action header
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              modifier =
                Modifier.weight(1f)
                  .clip(RoundedCornerShape(16.dp))
                  .clickable(onClick = onOpenCities)
                  .padding(vertical = 4.dp, horizontal = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector =
                  if (bundle.locationKey == "gps_current") Icons.Rounded.MyLocation
                  else Icons.Rounded.LocationOn,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Column {
                Text(
                  text = bundle.cityName,
                  style = MaterialTheme.typography.headlineSmall,
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = WeatherFormatters.formatLocalDateHeader(current.localTimeIso),
                  style = MaterialTheme.typography.labelMedium,
                  color = Color.White.copy(alpha = 0.85f),
                )
              }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
              Surface(
                onClick = onToggleUnit,
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.28f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                modifier = Modifier.testTag("unit_toggle_chip"),
              ) {
                Text(
                  text = settings.temperatureUnit.symbol,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                )
              }
              IconButton(
                onClick = onRefresh,
                modifier = Modifier.testTag("refresh_weather_button"),
              ) {
                if (uiState.isRefreshing) {
                  CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(20.dp),
                  )
                } else {
                  Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.cd_refresh_weather),
                    tint = Color.White,
                  )
                }
              }
              IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("open_settings_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Settings,
                  contentDescription = stringResource(R.string.cd_open_settings),
                  tint = Color.White,
                )
              }
            }
          }
        }

        // Offline cache / sync warning banner
        item {
          AnimatedVisibility(visible = bundle.isFromCache || uiState.syncErrorMessage != null) {
            StatusBadgePill(
              label =
                "${strings.offlineBanner} ${WeatherFormatters.formatRelativeUpdated(bundle.lastUpdatedEpochMs)}",
              dotColor = SolarAmber,
              textColor = Color.White,
              backgroundColor = Color.Black.copy(alpha = 0.42f),
            )
          }
        }

        // GPS Prompt chip if not yet granted
        if (!hasLocationPermission) {
          item {
            Surface(
              onClick = onRequestGps,
              shape = RoundedCornerShape(16.dp),
              color = Color.Black.copy(alpha = 0.30f),
              border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f)),
              modifier = Modifier.fillMaxWidth().testTag("gps_prompt_banner"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                if (isLocatingGps) {
                  CircularProgressIndicator(
                    color = ElectricCyan,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp),
                  )
                } else {
                  Icon(
                    imageVector = Icons.Rounded.MyLocation,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(18.dp),
                  )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                  text = "Tap to enable automatic GPS weather for your exact area",
                  style = MaterialTheme.typography.bodyMedium,
                  color = Color.White,
                  modifier = Modifier.weight(1f),
                )
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                  contentDescription = null,
                  tint = Color.White.copy(alpha = 0.8f),
                )
              }
            }
          }
        }

        // Cinematic Hero Temperature Readout
        item {
          Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            AnimatedWeatherGlyph(
              weatherCode = current.weatherCode,
              isDay = current.isDay,
              size = 76.dp,
            )
            Text(
              text = WeatherFormatters.formatTemp(current.temperatureC, settings.temperatureUnit),
              style = MaterialTheme.typography.displayLarge.copy(fontSize = 96.sp),
              fontWeight = FontWeight.Light,
              color = Color.White,
            )
            Text(
              text = current.conditionLabel,
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.SemiBold,
              color = Color.White,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = current.conditionDescription,
              style = MaterialTheme.typography.bodyMedium,
              color = Color.White.copy(alpha = 0.85f),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              HeroStatChip(
                label =
                  "H: ${WeatherFormatters.formatTemp(current.tempMaxC, settings.temperatureUnit)}  L: ${WeatherFormatters.formatTemp(current.tempMinC, settings.temperatureUnit)}",
              )
              HeroStatChip(
                label =
                  "${strings.feelsLike} ${WeatherFormatters.formatTemp(current.feelsLikeC, settings.temperatureUnit)}",
              )
            }
          }
        }

        // Severe Weather Alert Banner(s)
        if (bundle.alerts.isNotEmpty()) {
          item {
            val top = bundle.alerts.first()
            val alertColor =
              when (top.severity) {
                AlertSeverity.WARNING -> AlertCrimson
                AlertSeverity.WATCH -> AlertOrange
                AlertSeverity.ADVISORY -> SolarAmber
              }
            Surface(
              onClick = { activeAlertModal = top },
              shape = RoundedCornerShape(20.dp),
              color = alertColor.copy(alpha = 0.24f),
              border = BorderStroke(1.dp, alertColor.copy(alpha = 0.72f)),
              modifier = Modifier.fillMaxWidth().testTag("weather_alert_banner"),
            ) {
              Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Rounded.Warning,
                  contentDescription = null,
                  tint = alertColor,
                  modifier = Modifier.size(26.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = top.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                  )
                  Text(
                    text = top.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.88f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                  contentDescription = null,
                  tint = Color.White,
                )
              }
            }
          }
        }

        // 24-Hour Forecast Glass Card with smooth temperature curve
        item {
          GlassCard(modifier = Modifier.fillMaxWidth()) {
            SectionHeader(
              title = strings.hourlyForecast,
              icon = Icons.Rounded.Schedule,
              trailing = {
                Text(
                  text = "Tap hour",
                  style = MaterialTheme.typography.labelSmall,
                  color = glass.textTertiary,
                )
              },
            )
            Spacer(modifier = Modifier.height(10.dp))
            HourlyTemperatureCurveChart(
              items = bundle.hourly.take(12),
              unit = settings.temperatureUnit,
              selectedIndex = selectedHourIdx.coerceIn(0, 11),
            )
            Spacer(modifier = Modifier.height(12.dp))
            LazyRow(
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              itemsIndexed(bundle.hourly) { idx, hour ->
                val isSelected = idx == selectedHourIdx
                Surface(
                  onClick = { selectedHourIdx = idx },
                  shape = RoundedCornerShape(18.dp),
                  color =
                    if (isSelected) glass.accent.copy(alpha = 0.24f)
                    else glass.chipFill.copy(alpha = 0.30f),
                  border =
                    BorderStroke(
                      1.dp,
                      if (isSelected) glass.accent else glass.cardBorder.copy(alpha = 0.45f),
                    ),
                ) {
                  Column(
                    modifier = Modifier.width(68.dp).padding(vertical = 10.dp, horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                  ) {
                    Text(
                      text = WeatherFormatters.formatHourLabel(hour.timeIso, isNow = idx == 0),
                      style = MaterialTheme.typography.labelMedium,
                      color = if (isSelected) glass.textPrimary else glass.textSecondary,
                      fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Icon(
                      imageVector = WeatherCodeMapper.iconFor(hour.weatherCode, hour.isDay),
                      contentDescription = null,
                      tint =
                        when {
                          hour.precipitationProbability >= 40 -> ElectricCyan
                          hour.isDay -> SolarAmber
                          else -> Color(0xFF93C5FD)
                        },
                      modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                      text =
                        WeatherFormatters.formatTemp(hour.temperatureC, settings.temperatureUnit),
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      color = glass.textPrimary,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                      text = "${hour.precipitationProbability}%",
                      style = MaterialTheme.typography.labelSmall,
                      color =
                        if (hour.precipitationProbability > 15) ElectricCyan
                        else glass.textTertiary,
                    )
                  }
                }
              }
            }
          }
        }

        // Live Weather Details 2-Column Grid (8 full metrics!)
        item {
          SectionHeader(
            title = strings.liveDetails,
            icon = Icons.Rounded.Speed,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
          )
        }

        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            DetailMetricCard(
              title = strings.humidity,
              icon = Icons.Rounded.WaterDrop,
              value = "${current.humidityPercent}%",
              subtitle =
                "${strings.dewPoint}: ${WeatherFormatters.formatTemp(current.dewPointC, settings.temperatureUnit)}",
              modifier = Modifier.weight(1f),
            ) {
              Box(contentAlignment = Alignment.CenterEnd, modifier = Modifier.fillMaxWidth()) {
                MiniRadialGauge(fraction = current.humidityPercent / 100f, accent = ElectricCyan)
              }
            }
            DetailMetricCard(
              title = strings.wind,
              icon = Icons.Rounded.Air,
              value = WeatherFormatters.formatWind(current.windSpeedKmh, settings.windSpeedUnit),
              subtitle =
                "Dir: ${WeatherFormatters.cardinalDirection(current.windDirectionDeg)} (${current.windDirectionDeg}°)",
              modifier = Modifier.weight(1f),
            ) {
              Box(contentAlignment = Alignment.CenterEnd, modifier = Modifier.fillMaxWidth()) {
                WindCompassGauge(directionDeg = current.windDirectionDeg)
              }
            }
          }
        }

        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            DetailMetricCard(
              title = strings.pressure,
              icon = Icons.Rounded.Compress,
              value = WeatherFormatters.formatPressure(current.pressureHpa),
              subtitle =
                when {
                  current.pressureHpa > 1020 -> "High • Settled"
                  current.pressureHpa < 1005 -> "Low • Unsettled"
                  else -> "Normal range"
                },
              modifier = Modifier.weight(1f),
            ) {
              PressureBarometerArc(pressureHpa = current.pressureHpa)
            }
            DetailMetricCard(
              title = strings.uvIndex,
              icon = Icons.Rounded.WbSunny,
              value = "${"%.1f".format(current.uvIndex)}",
              subtitle = WeatherFormatters.uvCategory(current.uvIndex),
              modifier = Modifier.weight(1f),
            ) {
              Spacer(modifier = Modifier.height(10.dp))
              SpectrumIndicatorBar(fraction = (current.uvIndex / 11.0).toFloat())
            }
          }
        }

        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            DetailMetricCard(
              title = strings.visibility,
              icon = Icons.Rounded.Visibility,
              value =
                WeatherFormatters.formatVisibility(current.visibilityKm, settings.temperatureUnit),
              subtitle =
                when {
                  current.visibilityKm >= 10 -> "Crystal clear view"
                  current.visibilityKm >= 5 -> "Moderate haze"
                  else -> "Low visibility"
                },
              modifier = Modifier.weight(1f),
            )
            DetailMetricCard(
              title = strings.dewPoint,
              icon = Icons.Rounded.Thermostat,
              value = WeatherFormatters.formatTemp(current.dewPointC, settings.temperatureUnit),
              subtitle =
                when {
                  current.dewPointC >= 20 -> "Humid & muggy"
                  current.dewPointC >= 13 -> "Comfortable air"
                  else -> "Crisp & dry"
                },
              modifier = Modifier.weight(1f),
            )
          }
        }

        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            DetailMetricCard(
              title = strings.cloudCover,
              icon = Icons.Rounded.Cloud,
              value = "${current.cloudCoverPercent}%",
              subtitle =
                when {
                  current.cloudCoverPercent < 20 -> "Mostly open sky"
                  current.cloudCoverPercent < 65 -> "Scattered layers"
                  else -> "Dense blanket"
                },
              modifier = Modifier.weight(1f),
            ) {
              Box(contentAlignment = Alignment.CenterEnd, modifier = Modifier.fillMaxWidth()) {
                MiniRadialGauge(
                  fraction = current.cloudCoverPercent / 100f,
                  accent = Color(0xFF93C5FD),
                )
              }
            }
            val aqi = bundle.airQuality
            val aqiColor =
              when {
                aqi == null -> glass.textTertiary
                aqi.usAqi <= 50 -> ScaleGood
                aqi.usAqi <= 100 -> ScaleModerate
                aqi.usAqi <= 150 -> ScaleHigh
                else -> ScaleVeryHigh
              }
            DetailMetricCard(
              title = strings.airQuality,
              icon = Icons.Rounded.Air,
              value = aqi?.usAqi?.toString() ?: "--",
              subtitle = aqi?.category ?: "Unavailable",
              modifier = Modifier.weight(1f),
            ) {
              if (aqi != null) {
                Spacer(modifier = Modifier.height(6.dp))
                SpectrumIndicatorBar(fraction = (aqi.usAqi / 200f).coerceIn(0f, 1f))
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "PM2.5 ${"%.0f".format(aqi.pm25)} • O₃ ${"%.0f".format(aqi.ozone)}",
                  style = MaterialTheme.typography.labelSmall,
                  color = aqiColor,
                )
              }
            }
          }
        }

        // Solar Arc Card
        item {
          SolarArcCard(
            sunriseIso = current.sunriseIso,
            sunsetIso = current.sunsetIso,
            localTimeIso = current.localTimeIso,
            sunriseLabel = strings.sunrise,
            sunsetLabel = strings.sunset,
          )
        }

        // 7-Day Preview Card linking to full Forecast Tab
        item {
          GlassCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = onOpenForecast,
          ) {
            SectionHeader(
              title = strings.sevenDayForecast,
              icon = Icons.Rounded.CalendarMonth,
              trailing = {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                  contentDescription = null,
                  tint = glass.textSecondary,
                )
              },
            )
            Spacer(modifier = Modifier.height(10.dp))
            val weekMin = bundle.daily.minOfOrNull { it.tempMinC } ?: 0.0
            val weekMax = bundle.daily.maxOfOrNull { it.tempMaxC } ?: 1.0
            bundle.daily.take(4).forEachIndexed { idx, day ->
              if (idx > 0) {
                HorizontalDivider(
                  color = glass.divider,
                  modifier = Modifier.padding(vertical = 8.dp),
                )
              }
              CompactDailyRow(
                day = day,
                index = idx,
                weekMin = weekMin,
                weekMax = weekMax,
                settings = settings,
              )
            }
          }
        }

        // Radar Quick-Access Card
        item {
          GlassCard(
            modifier = Modifier.fillMaxWidth().testTag("dashboard_radar_shortcut"),
            onClick = onOpenRadar,
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier =
                  Modifier.size(46.dp)
                    .background(ElectricCyan.copy(alpha = 0.20f), CircleShape),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Rounded.MyLocation,
                  contentDescription = null,
                  tint = ElectricCyan,
                  modifier = Modifier.size(24.dp),
                )
              }
              Spacer(modifier = Modifier.width(14.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = strings.rainRadar,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = glass.textPrimary,
                )
                Text(
                  text = "View animated precipitation cells over ${bundle.cityName}",
                  style = MaterialTheme.typography.bodyMedium,
                  color = glass.textSecondary,
                )
              }
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = glass.textSecondary,
              )
            }
          }
        }
      }

      activeAlertModal?.let { alert ->
        AlertDialog(
          onDismissRequest = { activeAlertModal = null },
          title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = null,
                tint = AlertOrange,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(alert.title)
            }
          },
          text = {
            Column {
              Text(
                text = "Metric: ${alert.metricLabel}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
              )
              Spacer(modifier = Modifier.height(8.dp))
              Text(alert.description)
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = "Source: Live meteorological thresholds computed from Open-Meteo telemetry for ${bundle.cityName}.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          },
          confirmButton = {
            TextButton(onClick = { activeAlertModal = null }) { Text("Got It") }
          },
        )
      }
    }
  }
}

@Composable
private fun HeroStatChip(label: String) {
  Surface(
    shape = CircleShape,
    color = Color.Black.copy(alpha = 0.28f),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.SemiBold,
      color = Color.White,
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
    )
  }
}

@Composable
private fun DetailMetricCard(
  title: String,
  icon: ImageVector,
  value: String,
  subtitle: String,
  modifier: Modifier = Modifier,
  extra: (@Composable () -> Unit)? = null,
) {
  val glass = LocalWeatherGlass.current
  GlassCard(
    modifier = modifier.height(146.dp),
    contentPadding = PaddingValues(14.dp),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = glass.accent,
        modifier = Modifier.size(16.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = glass.textSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.headlineMedium,
      fontWeight = FontWeight.SemiBold,
      color = glass.textPrimary,
      maxLines = 1,
    )
    Text(
      text = subtitle,
      style = MaterialTheme.typography.bodyMedium,
      color = glass.textSecondary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Spacer(modifier = Modifier.weight(1f))
    extra?.invoke()
  }
}

@Composable
fun CompactDailyRow(
  day: DailyForecastItem,
  index: Int,
  weekMin: Double,
  weekMax: Double,
  settings: WeatherSettings,
) {
  val glass = LocalWeatherGlass.current
  val range = (weekMax - weekMin).coerceAtLeast(1.0)
  val startFrac = ((day.tempMinC - weekMin) / range).toFloat().coerceIn(0f, 1f)
  val endFrac = ((day.tempMaxC - weekMin) / range).toFloat().coerceIn(startFrac + 0.08f, 1f)

  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = WeatherFormatters.formatDayName(day.dateIso, index),
      style = MaterialTheme.typography.titleSmall,
      fontWeight = if (index == 0) FontWeight.Bold else FontWeight.Medium,
      color = glass.textPrimary,
      modifier = Modifier.width(78.dp),
    )
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.width(60.dp),
    ) {
      Icon(
        imageVector = WeatherCodeMapper.iconFor(day.weatherCode, isDay = true),
        contentDescription = day.conditionLabel,
        tint = if (day.precipitationProbabilityMax >= 40) ElectricCyan else SolarAmber,
        modifier = Modifier.size(20.dp),
      )
      Spacer(modifier = Modifier.width(4.dp))
      Text(
        text = if (day.precipitationProbabilityMax > 0) "${day.precipitationProbabilityMax}%" else "",
        style = MaterialTheme.typography.labelSmall,
        color = ElectricCyan,
      )
    }
    Text(
      text = WeatherFormatters.formatTemp(day.tempMinC, settings.temperatureUnit),
      style = MaterialTheme.typography.bodyMedium,
      color = glass.textSecondary,
      modifier = Modifier.width(34.dp),
    )
    Box(
      modifier =
        Modifier.weight(1f)
          .height(6.dp)
          .clip(CircleShape)
          .background(glass.divider),
    ) {
      androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
        drawLine(
          brush =
            androidx.compose.ui.graphics.Brush.horizontalGradient(
              listOf(ElectricCyan, AuroraMint, SolarAmber),
            ),
          start = androidx.compose.ui.geometry.Offset(size.width * startFrac, size.height / 2f),
          end = androidx.compose.ui.geometry.Offset(size.width * endFrac, size.height / 2f),
          strokeWidth = size.height,
          cap = androidx.compose.ui.graphics.StrokeCap.Round,
        )
      }
    }
    Spacer(modifier = Modifier.width(8.dp))
    Text(
      text = WeatherFormatters.formatTemp(day.tempMaxC, settings.temperatureUnit),
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
      color = glass.textPrimary,
      modifier = Modifier.width(36.dp),
    )
  }
}
