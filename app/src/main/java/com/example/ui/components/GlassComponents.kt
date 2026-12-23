package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.WeatherCodeMapper
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LocalWeatherGlass
import com.example.ui.theme.SkyGlow
import com.example.ui.theme.SolarAmber

@Composable
fun GlassCard(
  modifier: Modifier = Modifier,
  shape: Shape = RoundedCornerShape(24.dp),
  contentPadding: PaddingValues = PaddingValues(16.dp),
  onClick: (() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val glass = LocalWeatherGlass.current
  val brush =
    Brush.verticalGradient(
      colors = listOf(glass.cardFill.copy(alpha = (glass.cardFill.alpha * 1.12f).coerceAtMost(0.92f)), glass.cardFill),
    )

  Surface(
    modifier =
      modifier.then(
        if (onClick != null) Modifier.clip(shape).clickable(onClick = onClick) else Modifier,
      ),
    shape = shape,
    color = Color.Transparent,
    border = BorderStroke(1.dp, glass.cardBorder),
    shadowElevation = 0.dp,
  ) {
    Column(
      modifier = Modifier.background(brush).padding(contentPadding),
      content = content,
    )
  }
}

@Composable
fun SectionHeader(
  title: String,
  icon: ImageVector,
  modifier: Modifier = Modifier,
  trailing: (@Composable () -> Unit)? = null,
) {
  val glass = LocalWeatherGlass.current
  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = glass.accent,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = glass.textSecondary,
      )
    }
    trailing?.invoke()
  }
}

@Composable
fun AnimatedWeatherGlyph(
  weatherCode: Int,
  isDay: Boolean,
  size: Dp = 56.dp,
  modifier: Modifier = Modifier,
  tintOverride: Color? = null,
) {
  val infinite = rememberInfiniteTransition(label = "glyph_float")
  val floatOffset by
    infinite.animateFloat(
      initialValue = -2.5f,
      targetValue = 2.5f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "glyph_y",
    )

  val tint =
    tintOverride
      ?: when (weatherCode) {
        0, 1 -> if (isDay) SolarAmber else SkyGlow
        2 -> if (isDay) Color(0xFFFDE68A) else Color(0xFFCBD5E1)
        3, 45, 48 -> Color(0xFFCBD5E1)
        95, 96, 99 -> Color(0xFFFACC15)
        71, 73, 75, 77, 85, 86 -> Color(0xFFE0F2FE)
        else -> ElectricCyan
      }

  Box(
    modifier = modifier.size(size).offset(y = floatOffset.dp),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier =
        Modifier.size(size * 0.85f)
          .background(
            brush = Brush.radialGradient(colors = listOf(tint.copy(alpha = 0.28f), Color.Transparent)),
            shape = CircleShape,
          ),
    )
    Icon(
      imageVector = WeatherCodeMapper.iconFor(weatherCode, isDay),
      contentDescription = WeatherCodeMapper.describe(weatherCode, isDay).label,
      tint = tint,
      modifier = Modifier.size(size * 0.72f),
    )
  }
}

@Composable
fun StatusBadgePill(
  label: String,
  dotColor: Color,
  modifier: Modifier = Modifier,
  textColor: Color = LocalWeatherGlass.current.textPrimary,
  backgroundColor: Color = dotColor.copy(alpha = 0.20f),
) {
  Surface(
    modifier = modifier,
    shape = CircleShape,
    color = backgroundColor,
    border = BorderStroke(1.dp, dotColor.copy(alpha = 0.45f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(modifier = Modifier.size(7.dp).background(dotColor, CircleShape))
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = textColor,
      )
    }
  }
}
