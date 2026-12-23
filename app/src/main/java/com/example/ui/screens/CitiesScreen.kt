package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CitySearchResult
import com.example.data.model.SavedLocation
import com.example.data.model.WeatherCodeMapper
import com.example.data.model.WeatherSettings
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AuroraMint
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LocalWeatherGlass
import com.example.ui.theme.SolarAmber
import com.example.util.AppStrings
import com.example.util.WeatherFormatters

@Composable
fun CitiesScreen(
  savedLocations: List<SavedLocation>,
  activeLocationKey: String,
  searchQuery: String,
  searchResults: List<CitySearchResult>,
  isSearching: Boolean,
  searchError: String?,
  isLocatingGps: Boolean,
  settings: WeatherSettings,
  strings: AppStrings,
  onSearchQueryChange: (String) -> Unit,
  onSelectSaved: (SavedLocation) -> Unit,
  onAddCity: (CitySearchResult) -> Unit,
  onRemoveCity: (SavedLocation) -> Unit,
  onUseGps: () -> Unit,
  contentPadding: PaddingValues,
) {
  val glass = LocalWeatherGlass.current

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
          text = strings.savedCities,
          style = MaterialTheme.typography.displayMedium,
          fontWeight = FontWeight.Bold,
          color = Color.White,
        )
        Text(
          text = "Search any city worldwide or track your live GPS location",
          style = MaterialTheme.typography.bodyMedium,
          color = Color.White.copy(alpha = 0.85f),
        )
      }
    }

    // Search Input
    item {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchQueryChange,
        placeholder = { Text(strings.searchHint, color = glass.textTertiary) },
        leadingIcon = {
          Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = stringResource(R.string.cd_search_city),
            tint = glass.accent,
          )
        },
        trailingIcon = {
          if (isSearching) {
            CircularProgressIndicator(
              color = glass.accent,
              strokeWidth = 2.dp,
              modifier = Modifier.size(18.dp),
            )
          } else if (searchQuery.isNotEmpty()) {
            IconButton(onClick = { onSearchQueryChange("") }) {
              Icon(
                imageVector = Icons.Rounded.Clear,
                contentDescription = stringResource(R.string.cd_clear_search),
                tint = glass.textSecondary,
              )
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(20.dp),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedContainerColor = glass.cardFill,
            unfocusedContainerColor = glass.cardFill,
            focusedBorderColor = glass.accent,
            unfocusedBorderColor = glass.cardBorder,
            focusedTextColor = glass.textPrimary,
            unfocusedTextColor = glass.textPrimary,
          ),
        modifier = Modifier.fillMaxWidth().testTag("city_search_input"),
      )
    }

    // Live GPS button
    item {
      GlassCard(
        modifier = Modifier.fillMaxWidth().testTag("cities_use_gps_card"),
        onClick = onUseGps,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier =
              Modifier.size(44.dp).background(ElectricCyan.copy(alpha = 0.22f), CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            if (isLocatingGps) {
              CircularProgressIndicator(
                color = ElectricCyan,
                strokeWidth = 2.dp,
                modifier = Modifier.size(20.dp),
              )
            } else {
              Icon(
                imageVector = Icons.Rounded.MyLocation,
                contentDescription = stringResource(R.string.cd_use_gps),
                tint = ElectricCyan,
              )
            }
          }
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = strings.useCurrentLocation,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = glass.textPrimary,
            )
            Text(
              text = "Foreground GPS only — accurate local conditions & alerts",
              style = MaterialTheme.typography.bodyMedium,
              color = glass.textSecondary,
            )
          }
        }
      }
    }

    // Search results section
    if (searchError != null) {
      item {
        Text(
          text = searchError,
          style = MaterialTheme.typography.bodyMedium,
          color = SolarAmber,
        )
      }
    }

    if (searchResults.isNotEmpty()) {
      item {
        SectionHeader(
          title = "Search Results",
          icon = Icons.Rounded.AddLocationAlt,
          modifier = Modifier.padding(top = 4.dp),
        )
      }
      items(searchResults, key = { "sr_${it.locationKey}" }) { result ->
        GlassCard(
          modifier = Modifier.fillMaxWidth(),
          onClick = { onAddCity(result) },
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = result.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = glass.textPrimary,
              )
              Text(
                text = result.displaySubtitle.ifBlank { "Coordinates ${"%.2f".format(result.latitude)}, ${"%.2f".format(result.longitude)}" },
                style = MaterialTheme.typography.bodyMedium,
                color = glass.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Icon(
              imageVector = Icons.Rounded.AddLocationAlt,
              contentDescription = "Save city",
              tint = ElectricCyan,
            )
          }
        }
      }
    }

    // Saved cities list
    item {
      SectionHeader(
        title = "${strings.savedCities} (${savedLocations.size})",
        icon = Icons.Rounded.LocationOn,
        modifier = Modifier.padding(top = 6.dp),
      )
    }

    items(savedLocations, key = { it.locationKey }) { city ->
      val isActive = city.locationKey == activeLocationKey
      GlassCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = { onSelectSaved(city) },
        shape = RoundedCornerShape(22.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              if (city.isCurrentGps) {
                Icon(
                  imageVector = Icons.Rounded.MyLocation,
                  contentDescription = null,
                  tint = ElectricCyan,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
              }
              Text(
                text = city.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = glass.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              if (isActive) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = "Active city",
                  tint = AuroraMint,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text =
                listOf(city.region, city.country, city.cachedCondition.orEmpty())
                  .filter { it.isNotBlank() }
                  .joinToString(" • "),
              style = MaterialTheme.typography.bodyMedium,
              color = glass.textSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          if (city.cachedTempC != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              city.cachedWeatherCode?.let { code ->
                Icon(
                  imageVector = WeatherCodeMapper.iconFor(code, city.cachedIsDay),
                  contentDescription = null,
                  tint = if (city.cachedIsDay) SolarAmber else ElectricCyan,
                  modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
              }
              Text(
                text = WeatherFormatters.formatTemp(city.cachedTempC, settings.temperatureUnit),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
                color = glass.textPrimary,
              )
            }
          }

          if (savedLocations.size > 1 && !city.isCurrentGps) {
            IconButton(
              onClick = { onRemoveCity(city) },
              modifier = Modifier.padding(start = 2.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = stringResource(R.string.cd_delete_city),
                tint = glass.textTertiary,
              )
            }
          }
        }
      }
    }
  }
}
