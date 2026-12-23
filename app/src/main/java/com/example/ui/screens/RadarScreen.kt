package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.model.RadarTimeline
import com.example.data.model.WeatherUiState
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusBadgePill
import com.example.ui.theme.AuroraMint
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LocalWeatherGlass
import com.example.ui.theme.ScaleExtreme
import com.example.ui.theme.ScaleHigh
import com.example.ui.theme.ScaleModerate
import com.example.ui.theme.ScaleVeryHigh
import com.example.util.AppStrings
import com.example.util.WeatherFormatters
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.tan
import kotlinx.coroutines.delay

@Composable
fun RadarScreen(
  uiState: WeatherUiState,
  radarTimeline: RadarTimeline?,
  isRadarLoading: Boolean,
  radarError: String?,
  strings: AppStrings,
  onReloadRadar: () -> Unit,
  contentPadding: PaddingValues,
) {
  val glass = LocalWeatherGlass.current
  val bundle = (uiState as? WeatherUiState.Success)?.bundle
  val centerLat = bundle?.latitude ?: 40.7128
  val centerLon = bundle?.longitude ?: -74.0060
  val cityName = bundle?.cityName ?: "New York"
  val timezone = bundle?.timezone ?: "UTC"

  var zoom by remember { mutableIntStateOf(6) }
  var isPlaying by remember { mutableStateOf(true) }
  var frameIndex by remember { mutableIntStateOf(0) }
  var showRainOverlay by remember { mutableStateOf(true) }
  var radarOpacity by remember { mutableFloatStateOf(0.76f) }

  val frames = radarTimeline?.frames.orEmpty()
  LaunchedEffect(frames.size) {
    if (frames.isNotEmpty() && frameIndex >= frames.size) {
      frameIndex = frames.lastIndex
    }
  }

  LaunchedEffect(isPlaying, frames.size) {
    if (isPlaying && frames.size > 1) {
      while (true) {
        delay(850)
        frameIndex = (frameIndex + 1) % frames.size
      }
    }
  }

  val activeFrame = frames.getOrNull(frameIndex.coerceIn(0, (frames.size - 1).coerceAtLeast(0)))

  Column(
    modifier =
      Modifier.fillMaxSize()
        .padding(
          start = 16.dp,
          end = 16.dp,
          top = contentPadding.calculateTopPadding() + 12.dp,
          bottom = contentPadding.calculateBottomPadding() + 16.dp,
        ),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Header
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column {
        Text(
          text = strings.rainRadar,
          style = MaterialTheme.typography.displayMedium,
          fontWeight = FontWeight.Bold,
          color = Color.White,
        )
        Text(
          text = "$cityName • Live RainViewer Precipitation Tiles",
          style = MaterialTheme.typography.bodyMedium,
          color = Color.White.copy(alpha = 0.85f),
        )
      }
      IconButton(
        onClick = onReloadRadar,
        modifier = Modifier.testTag("reload_radar_button"),
      ) {
        if (isRadarLoading) {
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
    }

    // Layer Toggle Chips
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Surface(
        onClick = { showRainOverlay = true },
        shape = CircleShape,
        color = if (showRainOverlay) ElectricCyan.copy(alpha = 0.28f) else glass.cardFill,
        border =
          BorderStroke(
            1.dp,
            if (showRainOverlay) ElectricCyan else glass.cardBorder,
          ),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.WaterDrop,
            contentDescription = null,
            tint = ElectricCyan,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Rain Radar",
            style = MaterialTheme.typography.labelLarge,
            color = glass.textPrimary,
          )
        }
      }
      Surface(
        onClick = { showRainOverlay = false },
        shape = CircleShape,
        color = if (!showRainOverlay) ElectricCyan.copy(alpha = 0.28f) else glass.cardFill,
        border =
          BorderStroke(
            1.dp,
            if (!showRainOverlay) ElectricCyan else glass.cardBorder,
          ),
      ) {
        Text(
          text = "Base Map",
          style = MaterialTheme.typography.labelLarge,
          color = glass.textPrimary,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
      }
    }

    // Interactive Live Tile Radar Map Container
    BoxWithConstraints(
      modifier =
        Modifier.fillMaxWidth()
          .weight(1f)
          .clip(RoundedCornerShape(28.dp))
          .background(Color(0xFF0B1626))
          .border(1.dp, glass.cardBorder, RoundedCornerShape(28.dp)),
    ) {
      val context = LocalContext.current
      val maxTiles = 1 shl zoom
      val centerTileX = lonToTileX(centerLon, zoom)
      val centerTileY = latToTileY(centerLat, zoom)
      val baseTileX = floor(centerTileX).toInt()
      val baseTileY = floor(centerTileY).toInt()
      val fracX = (centerTileX - baseTileX).toFloat()
      val fracY = (centerTileY - baseTileY).toFloat()

      val tileSizePx = (constraints.maxWidth / 2.2f).coerceAtLeast(256f)
      val centerPxX = constraints.maxWidth / 2f
      val centerPxY = constraints.maxHeight / 2f
      val baseStyle = if (glass.isDark) "dark_all" else "rastertiles/voyager"

      // 3x3 Slippy Map tile grid + RainViewer overlay
      for (dy in -1..1) {
        for (dx in -1..1) {
          val tx = ((baseTileX + dx) % maxTiles + maxTiles) % maxTiles
          val ty = (baseTileY + dy).coerceIn(0, maxTiles - 1)
          val offsetX = (centerPxX + (dx - fracX) * tileSizePx).roundToInt()
          val offsetY = (centerPxY + (dy - fracY) * tileSizePx).roundToInt()

          val mapUrl = "https://a.basemaps.cartocdn.com/$baseStyle/$zoom/$tx/$ty.png"
          AsyncImage(
            model =
              ImageRequest.Builder(context)
                .data(mapUrl)
                .crossfade(false)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier =
              Modifier.offset { IntOffset(offsetX, offsetY) }
                .size(with(androidx.compose.ui.platform.LocalDensity.current) { tileSizePx.toDp() }),
          )

          if (showRainOverlay && activeFrame != null && radarTimeline != null) {
            val radarUrl = "${radarTimeline.host}${activeFrame.path}/256/$zoom/$tx/$ty/2/1_1.png"
            AsyncImage(
              model =
                ImageRequest.Builder(context)
                  .data(radarUrl)
                  .crossfade(false)
                  .build(),
              contentDescription = null,
              contentScale = ContentScale.FillBounds,
              modifier =
                Modifier.offset { IntOffset(offsetX, offsetY) }
                  .size(with(androidx.compose.ui.platform.LocalDensity.current) { tileSizePx.toDp() })
                  .alpha(radarOpacity),
            )
          }
        }
      }

      // Active City Center Pin
      Box(
        modifier = Modifier.align(Alignment.Center),
        contentAlignment = Alignment.Center,
      ) {
        Box(
          modifier =
            Modifier.size(34.dp).background(ElectricCyan.copy(alpha = 0.25f), CircleShape),
        )
        Box(
          modifier =
            Modifier.size(14.dp)
              .background(ElectricCyan, CircleShape)
              .border(2.dp, Color.White, CircleShape),
        )
      }

      // Top Timestamp Pill inside map
      if (activeFrame != null) {
        val label =
          if (activeFrame.isForecast) "Forecast • ${WeatherFormatters.formatEpochTime(activeFrame.timeEpochSec, timezone)}"
          else "Observed • ${WeatherFormatters.formatEpochTime(activeFrame.timeEpochSec, timezone)}"
        StatusBadgePill(
          label = label,
          dotColor = if (activeFrame.isForecast) SolarAmberFallback else AuroraMint,
          textColor = Color.White,
          backgroundColor = Color.Black.copy(alpha = 0.62f),
          modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
        )
      } else if (radarError != null) {
        StatusBadgePill(
          label = radarError,
          dotColor = ScaleHigh,
          textColor = Color.White,
          backgroundColor = Color.Black.copy(alpha = 0.68f),
          modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
        )
      }

      // Zoom Controls
      Column(
        modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        MapControlButton(
          icon = Icons.Rounded.Add,
          contentDescription = stringResource(R.string.cd_radar_zoom_in),
          onClick = { zoom = (zoom + 1).coerceAtMost(9) },
        )
        MapControlButton(
          icon = Icons.Rounded.Remove,
          contentDescription = stringResource(R.string.cd_radar_zoom_out),
          onClick = { zoom = (zoom - 1).coerceAtLeast(3) },
        )
        MapControlButton(
          icon = Icons.Rounded.MyLocation,
          contentDescription = stringResource(R.string.cd_radar_recenter),
          onClick = { zoom = 6 },
        )
      }

      // City pill bottom left
      Surface(
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.60f),
        modifier = Modifier.align(Alignment.BottomStart).padding(12.dp),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.LocationOn,
            contentDescription = null,
            tint = ElectricCyan,
            modifier = Modifier.size(14.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = "Zoom $zoom",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
          )
        }
      }
    }

    // Animated Radar Playback Scrubber + Legend
    GlassCard(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          onClick = { isPlaying = !isPlaying },
          shape = CircleShape,
          color = ElectricCyan.copy(alpha = 0.24f),
          border = BorderStroke(1.dp, ElectricCyan),
          modifier = Modifier.size(48.dp).testTag("radar_play_pause_button"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
              contentDescription = stringResource(R.string.cd_radar_play_pause),
              tint = ElectricCyan,
            )
          }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (frames.isNotEmpty()) "Radar Timeline (${frameIndex + 1}/${frames.size})" else "Loading radar frames...",
            style = MaterialTheme.typography.labelMedium,
            color = glass.textSecondary,
          )
          if (frames.size > 1) {
            Slider(
              value = frameIndex.toFloat(),
              onValueChange = {
                isPlaying = false
                frameIndex = it.roundToInt().coerceIn(0, frames.lastIndex)
              },
              valueRange = 0f..frames.lastIndex.toFloat(),
              colors =
                SliderDefaults.colors(
                  thumbColor = ElectricCyan,
                  activeTrackColor = ElectricCyan,
                  inactiveTrackColor = glass.divider,
                ),
              modifier = Modifier.height(28.dp),
            )
          }
        }
      }
      Spacer(modifier = Modifier.height(8.dp))
      // Rain intensity gradient legend
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text("Light", style = MaterialTheme.typography.labelSmall, color = glass.textTertiary)
        Box(
          modifier =
            Modifier.weight(1f)
              .height(6.dp)
              .clip(CircleShape)
              .background(
                Brush.horizontalGradient(
                  listOf(ElectricCyan, AuroraMint, ScaleModerate, ScaleHigh, ScaleVeryHigh, ScaleExtreme),
                ),
              ),
        )
        Text("Extreme", style = MaterialTheme.typography.labelSmall, color = glass.textTertiary)
      }
    }
  }
}

private val SolarAmberFallback = Color(0xFFFBBF24)

@Composable
private fun MapControlButton(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  contentDescription: String,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = CircleShape,
    color = Color.Black.copy(alpha = 0.62f),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
    modifier = Modifier.size(48.dp),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(imageVector = icon, contentDescription = contentDescription, tint = Color.White)
    }
  }
}

private fun lonToTileX(lon: Double, zoom: Int): Double = (lon + 180.0) / 360.0 * (1 shl zoom)

private fun latToTileY(lat: Double, zoom: Int): Double {
  val clamped = lat.coerceIn(-85.0511, 85.0511)
  val rad = clamped * PI / 180.0
  return (1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) / 2.0 * (1 shl zoom)
}
