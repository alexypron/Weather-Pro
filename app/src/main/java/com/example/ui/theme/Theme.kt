package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.ThemeMode

@Immutable
data class WeatherGlassColors(
  val isDark: Boolean,
  val cardFill: Color,
  val cardHighlight: Color,
  val cardBorder: Color,
  val navFill: Color,
  val textPrimary: Color,
  val textSecondary: Color,
  val textTertiary: Color,
  val heroText: Color,
  val heroSubtext: Color,
  val divider: Color,
  val accent: Color,
  val chipFill: Color,
)

val LocalWeatherGlass =
  staticCompositionLocalOf {
    WeatherGlassColors(
      isDark = true,
      cardFill = Color(0x520B192C),
      cardHighlight = Color(0x22FFFFFF),
      cardBorder = Color(0x3DFFFFFF),
      navFill = Color(0xD90A1628),
      textPrimary = DarkTextPrimary,
      textSecondary = DarkTextSecondary,
      textTertiary = DarkTextTertiary,
      heroText = Color.White,
      heroSubtext = Color(0xE0F1F5F9),
      divider = Color(0x26FFFFFF),
      accent = ElectricCyan,
      chipFill = Color(0x2EFFFFFF),
    )
  }

private val DarkColorScheme =
  darkColorScheme(
    primary = ElectricCyan,
    onPrimary = MidnightNavy,
    primaryContainer = DeepSlateBlue,
    onPrimaryContainer = SkyGlow,
    secondary = SolarAmber,
    onSecondary = MidnightNavy,
    tertiary = AuroraMint,
    background = MidnightNavy,
    onBackground = DarkTextPrimary,
    surface = GlassDarkFill,
    onSurface = DarkTextPrimary,
    surfaceVariant = Color(0xFF162A46),
    onSurfaceVariant = DarkTextSecondary,
    outline = GlassDarkBorder,
    error = AlertCrimson,
  )

private val LightColorScheme =
  lightColorScheme(
    primary = DeepAzurePrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCEFFF),
    onPrimaryContainer = Color(0xFF003258),
    secondary = Color(0xFFD97706),
    onSecondary = Color.White,
    tertiary = Color(0xFF059669),
    background = CrispSkyLight,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = Color(0xFFE2ECF8),
    onSurfaceVariant = LightTextSecondary,
    outline = Color(0x290B192C),
    error = AlertCrimson,
  )

private val WeatherShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
  )

@Composable
fun WeatherProTheme(
  themeMode: ThemeMode = ThemeMode.DARK,
  content: @Composable () -> Unit,
) {
  val useDark =
    when (themeMode) {
      ThemeMode.SYSTEM -> isSystemInDarkTheme()
      ThemeMode.DARK -> true
      ThemeMode.LIGHT -> false
    }

  val colorScheme = if (useDark) DarkColorScheme else LightColorScheme

  val glassColors =
    if (useDark) {
      WeatherGlassColors(
        isDark = true,
        cardFill = Color(0x5A0A192E),
        cardHighlight = Color(0x1EFFFFFF),
        cardBorder = Color(0x38FFFFFF),
        navFill = Color(0xDC081426),
        textPrimary = DarkTextPrimary,
        textSecondary = DarkTextSecondary,
        textTertiary = DarkTextTertiary,
        heroText = Color.White,
        heroSubtext = Color(0xE8F1F5F9),
        divider = Color(0x24FFFFFF),
        accent = ElectricCyan,
        chipFill = Color(0x29FFFFFF),
      )
    } else {
      WeatherGlassColors(
        isDark = false,
        cardFill = Color(0xBAFFFFFF),
        cardHighlight = Color(0xE6FFFFFF),
        cardBorder = Color(0xD9FFFFFF),
        navFill = Color(0xE8F4F8FF),
        textPrimary = LightTextPrimary,
        textSecondary = LightTextSecondary,
        textTertiary = LightTextTertiary,
        heroText = Color.White,
        heroSubtext = Color(0xF0F8FAFC),
        divider = Color(0x1E0B192C),
        accent = DeepAzurePrimary,
        chipFill = Color(0x80FFFFFF),
      )
    }

  CompositionLocalProvider(LocalWeatherGlass provides glassColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = WeatherTypography,
      shapes = WeatherShapes,
      content = content,
    )
  }
}
