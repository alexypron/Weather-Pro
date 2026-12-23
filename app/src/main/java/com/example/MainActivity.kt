package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.WeatherCodeMapper
import com.example.data.model.WeatherScene
import com.example.data.model.WeatherUiState
import com.example.ui.AppTab
import com.example.ui.WeatherViewModel
import com.example.ui.components.AtmosphericBackground
import com.example.ui.screens.CitiesScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ForecastScreen
import com.example.ui.screens.RadarScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.LocalWeatherGlass
import com.example.ui.theme.WeatherProTheme
import com.example.util.AppStrings
import com.example.util.NotificationHelper

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      WeatherProApp()
    }
  }
}

@Composable
fun WeatherProApp(viewModel: WeatherViewModel = viewModel()) {
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val weatherState by viewModel.weatherState.collectAsStateWithLifecycle()
  val savedLocations by viewModel.savedLocations.collectAsStateWithLifecycle()
  val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
  val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
  val isSearching by viewModel.isSearching.collectAsStateWithLifecycle()
  val searchError by viewModel.searchError.collectAsStateWithLifecycle()
  val radarTimeline by viewModel.radarTimeline.collectAsStateWithLifecycle()
  val isRadarLoading by viewModel.isRadarLoading.collectAsStateWithLifecycle()
  val radarError by viewModel.radarError.collectAsStateWithLifecycle()
  val isLocatingGps by viewModel.isLocatingGps.collectAsStateWithLifecycle()
  val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

  val context = LocalContext.current
  val strings = remember(settings.language) { AppStrings.forLanguage(settings.language) }
  var currentTab by rememberSaveable { mutableStateOf(AppTab.WEATHER) }
  var showSettings by rememberSaveable { mutableStateOf(false) }
  var showLocationRationaleDialog by remember { mutableStateOf(false) }

  var hasLocationPermission by remember {
    mutableStateOf(viewModel.locationProvider.hasLocationPermission())
  }
  var hasNotificationPermission by remember {
    mutableStateOf(NotificationHelper.hasNotificationPermission(context))
  }

  val locationPermissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
      val granted =
        result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
          result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
      hasLocationPermission = granted
      if (granted) {
        viewModel.refreshGpsLocation(silent = false)
      }
    }

  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
      hasNotificationPermission = granted
      if (granted) {
        viewModel.sendDailyReportPreview()
      }
    }

  fun triggerGpsFlow() {
    if (viewModel.locationProvider.hasLocationPermission()) {
      hasLocationPermission = true
      viewModel.refreshGpsLocation(silent = false)
    } else if (!settings.hasSeenLocationExplanation) {
      showLocationRationaleDialog = true
    } else {
      locationPermissionLauncher.launch(
        arrayOf(
          Manifest.permission.ACCESS_COARSE_LOCATION,
          Manifest.permission.ACCESS_FINE_LOCATION,
        ),
      )
    }
  }

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(statusMessage) {
    val msg = statusMessage ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    viewModel.clearStatusMessage()
  }

  val activeScene =
    remember(weatherState) {
      val current = (weatherState as? WeatherUiState.Success)?.bundle?.current
      if (current == null) {
        WeatherScene.CLEAR_NIGHT
      } else {
        val twilight =
          WeatherCodeMapper.isTwilightMoment(
            localTimeIso = current.localTimeIso,
            sunriseIso = current.sunriseIso,
            sunsetIso = current.sunsetIso,
          )
        WeatherCodeMapper.describe(
          code = current.weatherCode,
          isDay = current.isDay,
          isTwilight = twilight,
        )
          .scene
      }
    }

  WeatherProTheme(themeMode = settings.themeMode) {
    Box(modifier = Modifier.fillMaxSize()) {
      // Continuous cinematic 3D weather background across the entire app
      AtmosphericBackground(scene = activeScene)

      Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
          if (!showSettings) {
            WeatherFloatingBottomBar(
              currentTab = currentTab,
              strings = strings,
              onSelectTab = { currentTab = it },
            )
          }
        },
      ) { innerPadding ->
        Crossfade(
          targetState = if (showSettings) "SETTINGS" else currentTab.name,
          animationSpec = tween(durationMillis = 260),
          label = "screen_crossfade",
        ) { targetKey ->
          when (targetKey) {
            "SETTINGS" ->
              SettingsScreen(
                settings = settings,
                strings = strings,
                hasLocationPermission = hasLocationPermission,
                hasNotificationPermission = hasNotificationPermission,
                onBack = { showSettings = false },
                onSelectTempUnit = viewModel::setTemperatureUnit,
                onSelectWindUnit = viewModel::setWindSpeedUnit,
                onSelectTheme = viewModel::setThemeMode,
                onSelectLanguage = viewModel::setLanguage,
                onToggleSevereAlerts = viewModel::setSevereAlertsEnabled,
                onToggleDailyReport = viewModel::setDailyReportEnabled,
                onRequestLocationPermission = { triggerGpsFlow() },
                onRequestNotificationPermission = {
                  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                  } else {
                    hasNotificationPermission = NotificationHelper.hasNotificationPermission(context)
                  }
                },
                onSendDailyReportPreview = { viewModel.sendDailyReportPreview() },
                contentPadding = innerPadding,
              )
            AppTab.WEATHER.name ->
              DashboardScreen(
                uiState = weatherState,
                settings = settings,
                strings = strings,
                hasLocationPermission = hasLocationPermission,
                isLocatingGps = isLocatingGps,
                onToggleUnit = viewModel::toggleTemperatureUnit,
                onRefresh = viewModel::refreshActiveWeather,
                onRequestGps = { triggerGpsFlow() },
                onOpenSettings = { showSettings = true },
                onOpenForecast = { currentTab = AppTab.FORECAST },
                onOpenRadar = { currentTab = AppTab.RADAR },
                onOpenCities = { currentTab = AppTab.CITIES },
                contentPadding = innerPadding,
              )
            AppTab.FORECAST.name ->
              ForecastScreen(
                uiState = weatherState,
                settings = settings,
                strings = strings,
                contentPadding = innerPadding,
              )
            AppTab.RADAR.name ->
              RadarScreen(
                uiState = weatherState,
                radarTimeline = radarTimeline,
                isRadarLoading = isRadarLoading,
                radarError = radarError,
                strings = strings,
                onReloadRadar = viewModel::loadRadarTimeline,
                contentPadding = innerPadding,
              )
            AppTab.CITIES.name ->
              CitiesScreen(
                savedLocations = savedLocations,
                activeLocationKey = settings.activeLocationKey,
                searchQuery = searchQuery,
                searchResults = searchResults,
                isSearching = isSearching,
                searchError = searchError,
                isLocatingGps = isLocatingGps,
                settings = settings,
                strings = strings,
                onSearchQueryChange = viewModel::onSearchQueryChange,
                onSelectSaved = { city ->
                  viewModel.selectSavedLocation(city)
                  currentTab = AppTab.WEATHER
                },
                onAddCity = { city ->
                  viewModel.addAndSelectCity(city)
                  currentTab = AppTab.WEATHER
                },
                onRemoveCity = viewModel::removeCity,
                onUseGps = {
                  triggerGpsFlow()
                  if (viewModel.locationProvider.hasLocationPermission()) {
                    currentTab = AppTab.WEATHER
                  }
                },
                contentPadding = innerPadding,
              )
          }
        }
      }

      if (showLocationRationaleDialog) {
        AlertDialog(
          onDismissRequest = { showLocationRationaleDialog = false },
          title = { Text("Enable Local GPS Weather") },
          text = {
            Text(
              "Weather Pro uses your foreground location only while the app is open to display live hyper-local forecasts, severe alerts, and precipitation radar centered on your area. No background tracking is performed.",
            )
          },
          confirmButton = {
            Button(
              onClick = {
                showLocationRationaleDialog = false
                viewModel.markLocationExplanationSeen()
                locationPermissionLauncher.launch(
                  arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                  ),
                )
              },
            ) {
              Text("Allow GPS")
            }
          },
          dismissButton = {
            TextButton(onClick = { showLocationRationaleDialog = false }) {
              Text("Not Now")
            }
          },
        )
      }
    }
  }
}

private data class NavTabItem(
  val tab: AppTab,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val tag: String,
)

@Composable
private fun WeatherFloatingBottomBar(
  currentTab: AppTab,
  strings: AppStrings,
  onSelectTab: (AppTab) -> Unit,
) {
  val glass = LocalWeatherGlass.current
  val items =
    remember(strings) {
      listOf(
        NavTabItem(
          tab = AppTab.WEATHER,
          label = strings.tabWeather,
          selectedIcon = Icons.Rounded.WbSunny,
          unselectedIcon = Icons.Outlined.WbSunny,
          tag = "nav_tab_weather",
        ),
        NavTabItem(
          tab = AppTab.FORECAST,
          label = strings.tabForecast,
          selectedIcon = Icons.Rounded.CalendarMonth,
          unselectedIcon = Icons.Outlined.CalendarMonth,
          tag = "nav_tab_forecast",
        ),
        NavTabItem(
          tab = AppTab.RADAR,
          label = strings.tabRadar,
          selectedIcon = Icons.Rounded.Radar,
          unselectedIcon = Icons.Outlined.Radar,
          tag = "nav_tab_radar",
        ),
        NavTabItem(
          tab = AppTab.CITIES,
          label = strings.tabCities,
          selectedIcon = Icons.Rounded.LocationCity,
          unselectedIcon = Icons.Outlined.LocationCity,
          tag = "nav_tab_cities",
        ),
      )
    }

  Box(
    modifier =
      Modifier.fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 16.dp, vertical = 10.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(30.dp),
      color = glass.navFill,
      border = BorderStroke(1.dp, glass.cardBorder),
      shadowElevation = 10.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        items.forEach { item ->
          val selected = currentTab == item.tab
          Column(
            modifier =
              Modifier.weight(1f)
                .height(52.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(if (selected) glass.accent.copy(alpha = 0.22f) else Color.Transparent)
                .clickable { onSelectTab(item.tab) }
                .testTag(item.tag),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            Icon(
              imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
              contentDescription = item.label,
              tint = if (selected) glass.accent else glass.textSecondary,
              modifier = Modifier.size(22.dp),
            )
            Text(
              text = item.label,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
              color = if (selected) glass.accent else glass.textSecondary,
              maxLines = 1,
            )
          }
        }
      }
    }
  }
}
