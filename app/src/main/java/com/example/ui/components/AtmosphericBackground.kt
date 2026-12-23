package com.example.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.R
import com.example.data.model.WeatherScene
import com.example.ui.theme.LocalWeatherGlass
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class Particle(
  val x: Float,
  val y: Float,
  val speed: Float,
  val size: Float,
  val alpha: Float,
  val phase: Float,
)

private data class CloudPuff(
  val baseX: Float,
  val y: Float,
  val width: Float,
  val height: Float,
  val speed: Float,
  val alpha: Float,
)

@Composable
fun AtmosphericBackground(
  scene: WeatherScene,
  modifier: Modifier = Modifier,
) {
  val glass = LocalWeatherGlass.current
  val lifecycleOwner = LocalLifecycleOwner.current

  // Continuous elapsed time paused automatically when app leaves foreground (battery friendly)
  var elapsedNanos by remember { mutableLongStateOf(0L) }
  LaunchedEffect(lifecycleOwner) {
    lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
      var last = 0L
      while (true) {
        withFrameNanos { frame ->
          if (last != 0L) {
            elapsedNanos += (frame - last).coerceAtMost(50_000_000L)
          }
          last = frame
        }
      }
    }
  }

  val raindrops = remember {
    val rng = Random(42)
    List(95) {
      Particle(
        x = rng.nextFloat(),
        y = rng.nextFloat(),
        speed = 0.55f + rng.nextFloat() * 0.75f,
        size = 16f + rng.nextFloat() * 34f,
        alpha = 0.16f + rng.nextFloat() * 0.42f,
        phase = rng.nextFloat() * 10f,
      )
    }
  }

  val snowflakes = remember {
    val rng = Random(108)
    List(80) {
      Particle(
        x = rng.nextFloat(),
        y = rng.nextFloat(),
        speed = 0.04f + rng.nextFloat() * 0.09f,
        size = 2.5f + rng.nextFloat() * 6.5f,
        alpha = 0.35f + rng.nextFloat() * 0.55f,
        phase = rng.nextFloat() * 6.28f,
      )
    }
  }

  val stars = remember {
    val rng = Random(77)
    List(70) {
      Particle(
        x = rng.nextFloat(),
        y = rng.nextFloat() * 0.58f,
        speed = 0.8f + rng.nextFloat() * 1.9f,
        size = 1.2f + rng.nextFloat() * 2.8f,
        alpha = 0.25f + rng.nextFloat() * 0.75f,
        phase = rng.nextFloat() * 6.28f,
      )
    }
  }

  val clouds = remember {
    val rng = Random(21)
    List(7) { i ->
      CloudPuff(
        baseX = (i / 7f) * 1.4f - 0.2f,
        y = 0.08f + (i % 3) * 0.14f + rng.nextFloat() * 0.06f,
        width = 0.42f + rng.nextFloat() * 0.38f,
        height = 0.11f + rng.nextFloat() * 0.08f,
        speed = 0.008f + rng.nextFloat() * 0.014f,
        alpha = 0.10f + rng.nextFloat() * 0.14f,
      )
    }
  }

  Box(modifier = modifier.fillMaxSize()) {
    // Base photorealistic sky crossfade
    Crossfade(
      targetState = scene,
      animationSpec = tween(durationMillis = 900),
      label = "weather_sky_crossfade",
    ) { target ->
      val drawableRes =
        when (target) {
          WeatherScene.SUNNY_DAY,
          WeatherScene.PARTLY_CLOUDY_DAY,
          WeatherScene.SUNRISE_SUNSET -> R.drawable.img_sky_sunny_day
          WeatherScene.RAIN,
          WeatherScene.OVERCAST,
          WeatherScene.FOG -> R.drawable.img_sky_rain_overcast
          WeatherScene.THUNDERSTORM,
          WeatherScene.CLEAR_NIGHT,
          WeatherScene.PARTLY_CLOUDY_NIGHT -> R.drawable.img_sky_storm_night
          WeatherScene.SNOW -> R.drawable.img_sky_snow_twilight
        }
      Image(
        painter = painterResource(id = drawableRes),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    }

    // Atmospheric mood gradient scrim for readability & sunrise/sunset transitions
    val scrimColors =
      when (scene) {
        WeatherScene.SUNNY_DAY ->
          if (glass.isDark) listOf(Color(0x380A2540), Color(0x280D3B66), Color(0x99061224))
          else listOf(Color(0x200EA5E9), Color(0x1838BDF8), Color(0x661D4ED8))
        WeatherScene.SUNRISE_SUNSET ->
          listOf(Color(0x521E1B4B), Color(0x4DB45309), Color(0xAA3B0764))
        WeatherScene.CLEAR_NIGHT,
        WeatherScene.PARTLY_CLOUDY_NIGHT ->
          listOf(Color(0x66020817), Color(0x590B1A34), Color(0xCC030914))
        WeatherScene.PARTLY_CLOUDY_DAY ->
          if (glass.isDark) listOf(Color(0x440D2038), Color(0x351E3A5F), Color(0xA6081426))
          else listOf(Color(0x281E40AF), Color(0x20475569), Color(0x6E1E3A5F))
        WeatherScene.OVERCAST,
        WeatherScene.FOG ->
          listOf(Color(0x4A111827), Color(0x3D1E293B), Color(0xB809101D))
        WeatherScene.RAIN ->
          listOf(Color(0x5C081526), Color(0x48102A43), Color(0xC2050E1A))
        WeatherScene.THUNDERSTORM ->
          listOf(Color(0x66050914), Color(0x4D0F172A), Color(0xD6030712))
        WeatherScene.SNOW ->
          if (glass.isDark) listOf(Color(0x400F172A), Color(0x331E3A5F), Color(0xB50B162C))
          else listOf(Color(0x1F3B82F6), Color(0x1F60A5FA), Color(0x701E3A8A))
      }

    Box(
      modifier =
        Modifier.fillMaxSize().background(Brush.verticalGradient(colors = scrimColors)),
    )

    // Real-time 60fps Canvas atmospheric effects
    Canvas(modifier = Modifier.fillMaxSize()) {
      val t = elapsedNanos / 1_000_000_000f

      when (scene) {
        WeatherScene.SUNNY_DAY -> {
          drawSunGlowAndRays(t, centerOffset = Offset(size.width * 0.78f, size.height * 0.22f))
          drawDriftingClouds(clouds, t, Color.White, intensity = 0.45f)
        }
        WeatherScene.SUNRISE_SUNSET -> {
          drawSunsetHorizon(t)
          drawSunGlowAndRays(
            t,
            centerOffset = Offset(size.width * 0.52f, size.height * 0.42f),
            tint = Color(0xFFFFB74D),
          )
          drawDriftingClouds(clouds, t, Color(0xFFFFCCBC), intensity = 0.65f)
        }
        WeatherScene.CLEAR_NIGHT -> {
          drawStars(stars, t)
          drawDriftingClouds(clouds, t, Color(0xFF94A3B8), intensity = 0.18f)
        }
        WeatherScene.PARTLY_CLOUDY_DAY -> {
          drawSunGlowAndRays(t, centerOffset = Offset(size.width * 0.76f, size.height * 0.20f))
          drawDriftingClouds(clouds, t, Color.White, intensity = 0.85f)
        }
        WeatherScene.PARTLY_CLOUDY_NIGHT -> {
          drawStars(stars, t)
          drawDriftingClouds(clouds, t, Color(0xFF94A3B8), intensity = 0.55f)
        }
        WeatherScene.OVERCAST,
        WeatherScene.FOG -> {
          drawDriftingClouds(clouds, t, Color(0xFFCBD5E1), intensity = 1.0f)
          if (scene == WeatherScene.FOG) {
            drawFogBands(t)
          }
        }
        WeatherScene.RAIN -> {
          drawDriftingClouds(clouds, t, Color(0xFF94A3B8), intensity = 0.9f)
          drawRain(raindrops, t, heavy = false)
        }
        WeatherScene.THUNDERSTORM -> {
          drawDriftingClouds(clouds, t, Color(0xFF64748B), intensity = 0.95f)
          drawRain(raindrops, t, heavy = true)
          drawLightning(t)
        }
        WeatherScene.SNOW -> {
          drawStars(stars.take(28), t * 0.6f)
          drawDriftingClouds(clouds, t, Color(0xFFE2E8F0), intensity = 0.45f)
          drawSnow(snowflakes, t)
        }
      }
    }
  }
}

private fun DrawScope.drawSunGlowAndRays(
  t: Float,
  centerOffset: Offset,
  tint: Color = Color(0xFFFFE082),
) {
  val pulse = 1f + 0.06f * sin(t * 0.8f)
  drawCircle(
    brush =
      Brush.radialGradient(
        colors = listOf(tint.copy(alpha = 0.42f), tint.copy(alpha = 0.14f), Color.Transparent),
        center = centerOffset,
        radius = size.minDimension * 0.52f * pulse,
      ),
    radius = size.minDimension * 0.52f * pulse,
    center = centerOffset,
  )

  rotate(degrees = (t * 3.5f) % 360f, pivot = centerOffset) {
    for (i in 0 until 8) {
      val angle = i * 45.0 * PI / 180.0
      val length = size.minDimension * (0.48f + 0.08f * sin(t + i))
      val end =
        Offset(
          centerOffset.x + (cos(angle) * length).toFloat(),
          centerOffset.y + (sin(angle) * length).toFloat(),
        )
      drawLine(
        brush =
          Brush.linearGradient(
            colors = listOf(tint.copy(alpha = 0.15f), Color.Transparent),
            start = centerOffset,
            end = end,
          ),
        start = centerOffset,
        end = end,
        strokeWidth = 28f,
        cap = StrokeCap.Round,
      )
    }
  }
}

private fun DrawScope.drawSunsetHorizon(t: Float) {
  val shimmer = 0.25f + 0.06f * sin(t * 0.7f)
  drawRect(
    brush =
      Brush.verticalGradient(
        colors =
          listOf(
            Color.Transparent,
            Color(0xFFFB923C).copy(alpha = shimmer),
            Color(0xFFF43F5E).copy(alpha = 0.28f),
            Color(0xFF311042).copy(alpha = 0.65f),
          ),
      ),
  )
}

private fun DrawScope.drawStars(stars: List<Particle>, t: Float) {
  stars.forEach { star ->
    val twinkle = 0.4f + 0.6f * ((sin(t * star.speed + star.phase) + 1f) * 0.5f)
    drawCircle(
      color = Color.White.copy(alpha = (star.alpha * twinkle).coerceIn(0f, 1f)),
      radius = star.size,
      center = Offset(star.x * size.width, star.y * size.height),
    )
  }
}

private fun DrawScope.drawDriftingClouds(
  clouds: List<CloudPuff>,
  t: Float,
  tint: Color,
  intensity: Float,
) {
  clouds.forEach { cloud ->
    val progress = ((cloud.baseX + t * cloud.speed) % 1.6f) - 0.3f
    val cx = progress * size.width
    val cy = cloud.y * size.height
    val w = cloud.width * size.width
    val h = cloud.height * size.height
    val a = (cloud.alpha * intensity).coerceIn(0f, 0.32f)

    drawOval(
      brush =
        Brush.radialGradient(
          colors = listOf(tint.copy(alpha = a), tint.copy(alpha = a * 0.35f), Color.Transparent),
          center = Offset(cx, cy),
          radius = w * 0.65f,
        ),
      topLeft = Offset(cx - w * 0.5f, cy - h * 0.5f),
      size = Size(w, h),
    )
  }
}

private fun DrawScope.drawFogBands(t: Float) {
  for (i in 0 until 4) {
    val drift = sin(t * 0.18f + i * 1.4f) * size.width * 0.12f
    val y = size.height * (0.28f + i * 0.18f)
    drawRect(
      brush =
        Brush.verticalGradient(
          colors = listOf(Color.Transparent, Color(0x28E2E8F0), Color.Transparent),
          startY = y - 120f,
          endY = y + 120f,
        ),
      topLeft = Offset(-size.width * 0.2f + drift, y - 120f),
      size = Size(size.width * 1.4f, 240f),
    )
  }
}

private fun DrawScope.drawRain(drops: List<Particle>, t: Float, heavy: Boolean) {
  val slant = if (heavy) -14f else -8f
  val speedMul = if (heavy) 1.45f else 1.0f
  val dropColor = if (heavy) Color(0xFFBAE6FD) else Color(0xFFE0F2FE)

  drops.forEach { d ->
    val yNorm = (d.y + t * d.speed * speedMul) % 1.15f - 0.1f
    val xNorm = (d.x + (yNorm * if (heavy) -0.14f else -0.07f) + 1f) % 1f
    val sx = xNorm * size.width
    val sy = yNorm * size.height
    drawLine(
      color = dropColor.copy(alpha = d.alpha * (if (heavy) 1.15f else 0.9f)),
      start = Offset(sx, sy),
      end = Offset(sx + slant, sy + d.size * (if (heavy) 1.35f else 1.0f)),
      strokeWidth = if (heavy) 2.2f else 1.6f,
      cap = StrokeCap.Round,
    )
  }
}

private fun DrawScope.drawLightning(t: Float) {
  val cycle = t % 5.2f
  val isFlash1 = cycle in 0.18f..0.27f
  val isFlash2 = cycle in 0.34f..0.41f
  if (!isFlash1 && !isFlash2) return

  val flashAlpha = if (isFlash1) 0.28f else 0.18f
  drawRect(color = Color(0xFFE0F2FE).copy(alpha = flashAlpha))

  val seed = (t / 5.2f).toInt()
  val startX = size.width * (0.25f + (seed * 37 % 50) / 100f)
  val path = Path().apply {
    moveTo(startX, 0f)
    var x = startX
    var y = 0f
    val stepY = size.height * 0.065f
    for (i in 1..7) {
      x += (if ((i + seed) % 2 == 0) 1 else -1) * (18f + (i * 13 % 28))
      y += stepY
      lineTo(x, y)
    }
  }

  drawPath(
    path = path,
    color = Color(0xFF7DD3FC).copy(alpha = 0.7f),
    style = Stroke(width = 10f, cap = StrokeCap.Round),
  )
  drawPath(
    path = path,
    color = Color.White,
    style = Stroke(width = 3.2f, cap = StrokeCap.Round),
  )
}

private fun DrawScope.drawSnow(flakes: List<Particle>, t: Float) {
  flakes.forEach { f ->
    val yNorm = (f.y + t * f.speed) % 1.08f - 0.04f
    val sway = sin(t * 1.1f + f.phase) * 0.025f
    val xNorm = (f.x + sway + 1f) % 1f
    val center = Offset(xNorm * size.width, yNorm * size.height)
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(Color.White.copy(alpha = f.alpha), Color.Transparent),
          center = center,
          radius = f.size * 1.9f,
        ),
      radius = f.size * 1.9f,
      center = center,
    )
    drawCircle(
      color = Color.White.copy(alpha = (f.alpha * 1.1f).coerceAtMost(0.95f)),
      radius = f.size * 0.65f,
      center = center,
    )
  }
}
