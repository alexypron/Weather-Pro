package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DailyForecastItem
import com.example.data.model.WeatherSettings
import com.example.data.model.WeatherUiState
import com.example.ui.components.GlassCard
import com.example.ui.components.HourlyTemperatureCurveChart
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LocalWeatherGlass
import com.example.ui.theme.SolarAmber
import com.example.util.AppStrings
import com.example.util.WeatherFormatters

@Composable
fun ForecastScreen(
  uiState: WeatherUiState,
  settings: WeatherSettings,
  strings: AppStrings,
  contentPadding: PaddingValues,
) {
  val glass = LocalWeatherGlass.current
  var expandedIndex by remember { mutableIntStateOf(0) }

  val bundle = (uiState as? WeatherUiState.Success)?.bundle
  if (bundle == null) {
    Box(
      modifier = Modifier.fillMaxSize().padding(contentPadding),
      contentAlignment = Alignment.Center,
    ) {
      CircularProgressIndicator(color = ElectricCyan)
    }
    return
  }

  val weekMin = bundle.daily.minOfOrNull { it.tempMinC } ?: 0.0
  val weekMax = bundle.daily.maxOfOrNull { it.tempMaxC } ?: 1.0

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding =
      PaddingValues(
        start = 16.dp,
        end = 16.dp,
        top = contentPadding.calculateTopPadding() + 12.dp,
        bottom = contentPadding.calculateBottomPadding() + 24.dp,
      ),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Column {
        Text(
          text = strings.sevenDayForecast,
          style = MaterialTheme.typography.displayMedium,
          fontWeight = FontWeight.Bold,
          color = Color.White,
        )
        Text(
          text = "${bundle.cityName} • Next 7 days & rain probability",
          style = MaterialTheme.typography.bodyMedium,
          color = Color.White.copy(alpha = 0.85f),
        )
      }
    }

    // 24-hour overview curve
    item {
      GlassCard(modifier = Modifier.fillMaxWidth()) {
        SectionHeader(title = strings.hourlyForecast, icon = Icons.Rounded.CalendarMonth)
        Spacer(modifier = Modifier.height(8.dp))
        HourlyTemperatureCurveChart(
          items = bundle.hourly.take(18),
          unit = settings.temperatureUnit,
          selectedIndex = 0,
          modifier = Modifier.height(104.dp),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Now",
            style = MaterialTheme.typography.labelSmall,
            color = glass.textTertiary,
          )
          Text(
            text = "+9 hrs",
            style = MaterialTheme.typography.labelSmall,
            color = glass.textTertiary,
          )
          Text(
            text = "+18 hrs",
            style = MaterialTheme.typography.labelSmall,
            color = glass.textTertiary,
          )
        }
      }
    }

    // Expandable 7-day cards
    itemsIndexed(bundle.daily) { idx, day ->
      ExpandableDailyCard(
        day = day,
        index = idx,
        expanded = expandedIndex == idx,
        weekMin = weekMin,
        weekMax = weekMax,
        settings = settings,
        strings = strings,
        onClick = { expandedIndex = if (expandedIndex == idx) -1 else idx },
      )
    }
  }
}

@Composable
private fun ExpandableDailyCard(
  day: DailyForecastItem,
  index: Int,
  expanded: Boolean,
  weekMin: Double,
  weekMax: Double,
  settings: WeatherSettings,
  strings: AppStrings,
  onClick: () -> Unit,
) {
  val glass = LocalWeatherGlass.current
  GlassCard(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    onClick = onClick,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(modifier = Modifier.weight(1f)) {
        CompactDailyRow(
          day = day,
          index = index,
          weekMin = weekMin,
          weekMax = weekMax,
          settings = settings,
        )
      }
      Icon(
        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
        contentDescription = if (expanded) "Collapse" else "Expand",
        tint = glass.textSecondary,
        modifier = Modifier.padding(start = 4.dp).size(20.dp),
      )
    }

    AnimatedVisibility(visible = expanded) {
      Column {
        HorizontalDivider(color = glass.divider, modifier = Modifier.padding(vertical = 12.dp))
        Text(
          text = "${day.conditionLabel} — ${day.conditionDescription}",
          style = MaterialTheme.typography.bodyMedium,
          color = glass.textPrimary,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          DaySubMetric(
            label = "Rain",
            value = "${day.precipitationProbabilityMax}% (${"%.1f".format(day.precipitationSumMm)}mm)",
            icon = Icons.Rounded.WaterDrop,
            tint = ElectricCyan,
            modifier = Modifier.weight(1f),
          )
          DaySubMetric(
            label = strings.wind,
            value = WeatherFormatters.formatWind(day.windSpeedMaxKmh, settings.windSpeedUnit),
            icon = Icons.Rounded.Air,
            tint = Color(0xFF93C5FD),
            modifier = Modifier.weight(1f),
          )
          DaySubMetric(
            label = "Max UV",
            value = "${"%.1f".format(day.uvIndexMax)}",
            icon = Icons.Rounded.WbSunny,
            tint = SolarAmber,
            modifier = Modifier.weight(1f),
          )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .background(glass.chipFill.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
              .padding(horizontal = 12.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.WbTwilight,
              contentDescription = null,
              tint = SolarAmber,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "${strings.sunrise} ${WeatherFormatters.formatTimeOnly(day.sunriseIso)}",
              style = MaterialTheme.typography.labelMedium,
              color = glass.textSecondary,
            )
          }
          Text(
            text = "${strings.sunset} ${WeatherFormatters.formatTimeOnly(day.sunsetIso)}",
            style = MaterialTheme.typography.labelMedium,
            color = glass.textSecondary,
          )
        }
      }
    }
  }
}

@Composable
private fun DaySubMetric(
  label: String,
  value: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  tint: Color,
  modifier: Modifier = Modifier,
) {
  val glass = LocalWeatherGlass.current
  Column(
    modifier =
      modifier
        .background(glass.chipFill.copy(alpha = 0.24f), RoundedCornerShape(14.dp))
        .padding(10.dp),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
      Spacer(modifier = Modifier.width(4.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = glass.textTertiary,
      )
    }
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.SemiBold,
      color = glass.textPrimary,
      maxLines = 1,
    )
  }
}
