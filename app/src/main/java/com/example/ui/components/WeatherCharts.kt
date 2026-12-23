package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.HourlyForecastItem
import com.example.data.model.TemperatureUnit
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LocalWeatherGlass
import com.example.ui.theme.ScaleExtreme
import com.example.ui.theme.ScaleGood
import com.example.ui.theme.ScaleHigh
import com.example.ui.theme.ScaleModerate
import com.example.ui.theme.ScaleVeryHigh
import com.example.ui.theme.SolarAmber
import com.example.util.WeatherFormatters
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HourlyTemperatureCurveChart(
  items: List<HourlyForecastItem>,
  unit: TemperatureUnit,
  selectedIndex: Int,
  modifier: Modifier = Modifier,
) {
  val glass = LocalWeatherGlass.current
  if (items.size < 2) return

  val temps = items.map { WeatherFormatters.convertTemp(it.temperatureC, unit) }
  val minT = temps.minOrNull() ?: 0.0
  val maxT = temps.maxOrNull() ?: 1.0
  val range = (maxT - minT).coerceAtLeast(1.0)

  Canvas(modifier = modifier.fillMaxWidth().height(92.dp)) {
    val leftPad = 14.dp.toPx()
    val rightPad = 14.dp.toPx()
    val topPad = 16.dp.toPx()
    val bottomPad = 18.dp.toPx()
    val chartW = size.width - leftPad - rightPad
    val chartH = size.height - topPad - bottomPad

    val points =
      temps.mapIndexed { idx, temp ->
        val x = leftPad + (idx.toFloat() / (temps.size - 1).coerceAtLeast(1)) * chartW
        val normY = ((temp - minT) / range).toFloat()
        val y = topPad + (1f - normY) * chartH
        Offset(x, y)
      }

    // Subtle rain probability bars behind curve
    items.forEachIndexed { idx, item ->
      if (item.precipitationProbability > 0) {
        val px = points[idx].x
        val barH = (item.precipitationProbability / 100f) * (chartH * 0.55f)
        drawLine(
          color = ElectricCyan.copy(alpha = 0.25f),
          start = Offset(px, size.height - bottomPad + 6.dp.toPx()),
          end = Offset(px, size.height - bottomPad + 6.dp.toPx() - barH),
          strokeWidth = 4.dp.toPx(),
          cap = StrokeCap.Round,
        )
      }
    }

    val curvePath =
      Path().apply {
        moveTo(points.first().x, points.first().y)
        for (i in 0 until points.size - 1) {
          val p0 = points[i]
          val p1 = points[i + 1]
          val cx = (p0.x + p1.x) / 2f
          cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
        }
      }

    val fillPath =
      Path().apply {
        addPath(curvePath)
        lineTo(points.last().x, size.height - bottomPad + 6.dp.toPx())
        lineTo(points.first().x, size.height - bottomPad + 6.dp.toPx())
        close()
      }

    drawPath(
      path = fillPath,
      brush =
        Brush.verticalGradient(
          colors = listOf(SolarAmber.copy(alpha = 0.34f), ElectricCyan.copy(alpha = 0.04f)),
          startY = topPad,
          endY = size.height - bottomPad + 6.dp.toPx(),
        ),
    )

    drawPath(
      path = curvePath,
      brush = Brush.horizontalGradient(colors = listOf(ElectricCyan, SolarAmber, ElectricCyan)),
      style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )

    val safeIdx = selectedIndex.coerceIn(0, points.lastIndex)
    val selectedPt = points[safeIdx]
    drawLine(
      color = glass.textTertiary.copy(alpha = 0.45f),
      start = Offset(selectedPt.x, selectedPt.y),
      end = Offset(selectedPt.x, size.height - bottomPad + 6.dp.toPx()),
      strokeWidth = 1.dp.toPx(),
    )
    drawCircle(
      color = SolarAmber.copy(alpha = 0.35f),
      radius = 10.dp.toPx(),
      center = selectedPt,
    )
    drawCircle(color = Color.White, radius = 5.dp.toPx(), center = selectedPt)
    drawCircle(color = SolarAmber, radius = 3.dp.toPx(), center = selectedPt)
  }
}

@Composable
fun WindCompassGauge(
  directionDeg: Int,
  modifier: Modifier = Modifier,
) {
  val glass = LocalWeatherGlass.current
  Canvas(modifier = modifier.size(64.dp)) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val radius = size.minDimension / 2f - 4.dp.toPx()

    drawCircle(
      color = glass.divider,
      radius = radius,
      center = center,
      style = Stroke(width = 2.dp.toPx()),
    )

    for (i in 0 until 12) {
      val angle = (i * 30.0) * PI / 180.0
      val inner = radius - if (i % 3 == 0) 6.dp.toPx() else 3.dp.toPx()
      drawLine(
        color = if (i == 0) glass.accent else glass.textTertiary,
        start =
          Offset(
            center.x + (cos(angle - PI / 2) * inner).toFloat(),
            center.y + (sin(angle - PI / 2) * inner).toFloat(),
          ),
        end =
          Offset(
            center.x + (cos(angle - PI / 2) * radius).toFloat(),
            center.y + (sin(angle - PI / 2) * radius).toFloat(),
          ),
        strokeWidth = if (i % 3 == 0) 2.dp.toPx() else 1.dp.toPx(),
        cap = StrokeCap.Round,
      )
    }

    val rad = (directionDeg - 90.0) * PI / 180.0
    val tip =
      Offset(
        center.x + (cos(rad) * (radius - 7.dp.toPx())).toFloat(),
        center.y + (sin(rad) * (radius - 7.dp.toPx())).toFloat(),
      )
    val tail =
      Offset(
        center.x - (cos(rad) * (radius * 0.55f)).toFloat(),
        center.y - (sin(rad) * (radius * 0.55f)).toFloat(),
      )
    drawLine(
      color = glass.accent,
      start = tail,
      end = tip,
      strokeWidth = 2.6.dp.toPx(),
      cap = StrokeCap.Round,
    )
    drawCircle(color = glass.accent, radius = 3.5.dp.toPx(), center = center)
  }
}

@Composable
fun PressureBarometerArc(
  pressureHpa: Double,
  modifier: Modifier = Modifier,
) {
  val glass = LocalWeatherGlass.current
  val norm = ((pressureHpa - 965.0) / 85.0).toFloat().coerceIn(0f, 1f)
  Canvas(modifier = modifier.fillMaxWidth().height(42.dp)) {
    val stroke = 6.dp.toPx()
    val arcSize = Size(size.width * 0.72f, size.width * 0.72f)
    val topLeft = Offset((size.width - arcSize.width) / 2f, 6.dp.toPx())
    drawArc(
      color = glass.divider,
      startAngle = 190f,
      sweepAngle = 160f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = Stroke(width = stroke, cap = StrokeCap.Round),
    )
    drawArc(
      brush = Brush.horizontalGradient(listOf(ElectricCyan, SolarAmber)),
      startAngle = 190f,
      sweepAngle = 160f * norm,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = Stroke(width = stroke, cap = StrokeCap.Round),
    )
  }
}

@Composable
fun MiniRadialGauge(
  fraction: Float,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  val glass = LocalWeatherGlass.current
  Canvas(modifier = modifier.size(44.dp)) {
    val stroke = 5.dp.toPx()
    val inset = stroke / 2f
    val arcSize = Size(size.width - stroke, size.height - stroke)
    drawArc(
      color = glass.divider,
      startAngle = 135f,
      sweepAngle = 270f,
      useCenter = false,
      topLeft = Offset(inset, inset),
      size = arcSize,
      style = Stroke(width = stroke, cap = StrokeCap.Round),
    )
    drawArc(
      color = accent,
      startAngle = 135f,
      sweepAngle = 270f * fraction.coerceIn(0f, 1f),
      useCenter = false,
      topLeft = Offset(inset, inset),
      size = arcSize,
      style = Stroke(width = stroke, cap = StrokeCap.Round),
    )
  }
}

@Composable
fun SpectrumIndicatorBar(
  fraction: Float,
  modifier: Modifier = Modifier,
) {
  val glass = LocalWeatherGlass.current
  Canvas(modifier = modifier.fillMaxWidth().height(10.dp)) {
    val cy = size.height / 2f
    drawLine(
      brush =
        Brush.horizontalGradient(
          listOf(ScaleGood, ScaleModerate, ScaleHigh, ScaleVeryHigh, ScaleExtreme),
        ),
      start = Offset(5.dp.toPx(), cy),
      end = Offset(size.width - 5.dp.toPx(), cy),
      strokeWidth = 6.dp.toPx(),
      cap = StrokeCap.Round,
    )
    val thumbX = 5.dp.toPx() + (size.width - 10.dp.toPx()) * fraction.coerceIn(0f, 1f)
    drawCircle(color = glass.textPrimary, radius = 6.dp.toPx(), center = Offset(thumbX, cy))
    drawCircle(color = Color.White, radius = 4.dp.toPx(), center = Offset(thumbX, cy))
  }
}

@Composable
fun SolarArcCard(
  sunriseIso: String,
  sunsetIso: String,
  localTimeIso: String,
  sunriseLabel: String,
  sunsetLabel: String,
  modifier: Modifier = Modifier,
) {
  val glass = LocalWeatherGlass.current
  val progress = WeatherFormatters.solarProgress(localTimeIso, sunriseIso, sunsetIso)
  val duration = WeatherFormatters.daylightDuration(sunriseIso, sunsetIso)

  GlassCard(modifier = modifier.fillMaxWidth()) {
    SectionHeader(
      title = "$sunriseLabel & $sunsetLabel",
      icon = Icons.Rounded.WbTwilight,
      trailing = {
        Text(
          text = "$duration daylight",
          style = MaterialTheme.typography.labelMedium,
          color = glass.textSecondary,
        )
      },
    )
    Spacer(modifier = Modifier.height(14.dp))
    Canvas(modifier = Modifier.fillMaxWidth().height(84.dp)) {
      val leftX = 20.dp.toPx()
      val rightX = size.width - 20.dp.toPx()
      val horizonY = size.height - 16.dp.toPx()
      val peakY = 12.dp.toPx()
      val span = rightX - leftX

      // Horizon line
      drawLine(
        color = glass.divider,
        start = Offset(0f, horizonY),
        end = Offset(size.width, horizonY),
        strokeWidth = 1.5.dp.toPx(),
      )

      // Full path
      val fullPath =
        Path().apply {
          moveTo(leftX, horizonY)
          for (i in 1..60) {
            val u = i / 60f
            val x = leftX + u * span
            val y = horizonY - sin(u * PI).toFloat() * (horizonY - peakY)
            lineTo(x, y)
          }
        }
      drawPath(
        path = fullPath,
        color = glass.divider.copy(alpha = 0.7f),
        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
      )

      // Elapsed path
      val elapsedSteps = (progress * 60f).toInt().coerceAtLeast(1)
      val activePath =
        Path().apply {
          moveTo(leftX, horizonY)
          for (i in 1..elapsedSteps) {
            val u = i / 60f
            val x = leftX + u * span
            val y = horizonY - sin(u * PI).toFloat() * (horizonY - peakY)
            lineTo(x, y)
          }
        }
      drawPath(
        path = activePath,
        brush = Brush.horizontalGradient(listOf(Color(0xFFFB923C), SolarAmber)),
        style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round),
      )

      val sunX = leftX + progress * span
      val sunY = horizonY - sin(progress * PI).toFloat() * (horizonY - peakY)
      drawCircle(
        color = SolarAmber.copy(alpha = 0.35f),
        radius = 14.dp.toPx(),
        center = Offset(sunX, sunY),
      )
      drawCircle(color = SolarAmber, radius = 6.5.dp.toPx(), center = Offset(sunX, sunY))
      drawCircle(color = Color.White, radius = 3.dp.toPx(), center = Offset(sunX, sunY))
    }
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(horizontalAlignment = Alignment.Start) {
        Text(
          text = sunriseLabel,
          style = MaterialTheme.typography.labelSmall,
          color = glass.textTertiary,
        )
        Text(
          text = WeatherFormatters.formatTimeOnly(sunriseIso),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          color = glass.textPrimary,
        )
      }
      Box(
        modifier =
          Modifier.background(SolarAmber.copy(alpha = 0.16f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
      ) {
        Text(
          text = "${(progress * 100).toInt()}% through day",
          style = MaterialTheme.typography.labelSmall,
          color = SolarAmber,
          fontWeight = FontWeight.SemiBold,
        )
      }
      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = sunsetLabel,
          style = MaterialTheme.typography.labelSmall,
          color = glass.textTertiary,
        )
        Text(
          text = WeatherFormatters.formatTimeOnly(sunsetIso),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          color = glass.textPrimary,
        )
      }
    }
  }
}
