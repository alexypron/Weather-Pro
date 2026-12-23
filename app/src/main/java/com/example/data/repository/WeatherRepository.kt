package com.example.data.repository

import com.example.data.local.SavedLocationEntity
import com.example.data.local.WeatherCacheEntity
import com.example.data.local.WeatherDao
import com.example.data.model.AirQuality
import com.example.data.model.CitySearchResult
import com.example.data.model.CurrentWeather
import com.example.data.model.DailyForecastItem
import com.example.data.model.HourlyForecastItem
import com.example.data.model.RadarFrame
import com.example.data.model.RadarTimeline
import com.example.data.model.SavedLocation
import com.example.data.model.WeatherBundle
import com.example.data.model.WeatherCodeMapper
import com.example.data.model.WeatherSettings
import com.example.data.remote.NetworkModule
import com.example.data.remote.OpenMeteoAirQualityApi
import com.example.data.remote.OpenMeteoForecastApi
import com.example.data.remote.OpenMeteoGeocodingApi
import com.example.data.remote.RainViewerApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext

class WeatherRepository(
  private val weatherDao: WeatherDao,
  private val forecastApi: OpenMeteoForecastApi = NetworkModule.forecastApi,
  private val airQualityApi: OpenMeteoAirQualityApi = NetworkModule.airQualityApi,
  private val geocodingApi: OpenMeteoGeocodingApi = NetworkModule.geocodingApi,
  private val rainViewerApi: RainViewerApi = NetworkModule.rainViewerApi,
) {
  private val bundleAdapter = NetworkModule.moshi.adapter(WeatherBundle::class.java)

  val savedLocationsFlow: Flow<List<SavedLocation>> =
    combine(
      weatherDao.observeSavedLocations(),
      weatherDao.observeAllCaches(),
    ) { locations, caches ->
      val cacheByKey = caches.associateBy { it.locationKey }
      locations.map { entity ->
        val cache = cacheByKey[entity.locationKey]
        SavedLocation(
          locationKey = entity.locationKey,
          name = entity.name,
          region = entity.region,
          country = entity.country,
          latitude = entity.latitude,
          longitude = entity.longitude,
          timezone = entity.timezone,
          isCurrentGps = entity.isCurrentGps,
          cachedTempC = cache?.cachedTempC,
          cachedWeatherCode = cache?.cachedWeatherCode,
          cachedIsDay = cache?.cachedIsDay ?: true,
          cachedCondition = cache?.cachedCondition,
          lastUpdatedEpochMs = cache?.updatedAtEpochMs ?: 0L,
        )
      }
    }

  suspend fun ensureInitialLocationsSeeded() =
    withContext(Dispatchers.IO) {
      if (weatherDao.getAllSavedLocations().isEmpty()) {
        weatherDao.upsertLocation(
          SavedLocationEntity(
            locationKey = WeatherSettings.DEFAULT_LOCATION_KEY,
            name = "New York",
            region = "New York",
            country = "United States",
            latitude = 40.7128,
            longitude = -74.0060,
            timezone = "America/New_York",
            isCurrentGps = false,
          ),
        )
      }
    }

  suspend fun getCachedWeather(locationKey: String): WeatherBundle? =
    withContext(Dispatchers.IO) {
      val cached = weatherDao.getWeatherCache(locationKey) ?: return@withContext null
      runCatching {
        bundleAdapter.fromJson(cached.payloadJson)?.copy(isFromCache = true)
      }
        .getOrNull()
    }

  suspend fun getLocationByKey(locationKey: String): SavedLocationEntity? =
    withContext(Dispatchers.IO) { weatherDao.getSavedLocation(locationKey) }

  suspend fun fetchAndCacheWeather(
    locationKey: String,
    cityName: String,
    region: String,
    country: String,
    latitude: Double,
    longitude: Double,
    timezoneHint: String = "auto",
  ): Result<WeatherBundle> =
    withContext(Dispatchers.IO) {
      runCatching {
        coroutineScope {
          val forecastDeferred = async {
            forecastApi.getForecast(
              latitude = latitude,
              longitude = longitude,
              timezone = timezoneHint.ifBlank { "auto" },
            )
          }
          val aqiDeferred = async {
            runCatching {
              airQualityApi.getAirQuality(latitude = latitude, longitude = longitude)
            }
              .getOrNull()
          }

          val forecast = forecastDeferred.await()
          val aqiDto = aqiDeferred.await()?.current
          val dailyToday = forecast.daily
          val currentDto = forecast.current

          val sunriseToday = dailyToday.sunrise.firstOrNull().orEmpty()
          val sunsetToday = dailyToday.sunset.firstOrNull().orEmpty()
          val isDay = currentDto.isDay == 1
          val conditionInfo = WeatherCodeMapper.describe(currentDto.weatherCode, isDay)

          // Find current hour index inside hourly list so current UV & visibility stay exact
          val currentHourPrefix = currentDto.time.take(13)
          val currentHourIdx =
            forecast.hourly.time
              .indexOfFirst { it.startsWith(currentHourPrefix) }
              .takeIf { it >= 0 } ?: 0

          val hourlyItems =
            forecast.hourly.time
              .indices
              .drop(currentHourIdx)
              .take(24)
              .map { idx ->
                val visMeters = forecast.hourly.visibility.getOrNull(idx) ?: 10000.0
                HourlyForecastItem(
                  timeIso = forecast.hourly.time[idx],
                  temperatureC = forecast.hourly.temperature2m.getOrNull(idx) ?: currentDto.temperature2m,
                  precipitationProbability =
                    forecast.hourly.precipitationProbability.getOrNull(idx) ?: 0,
                  precipitationMm = forecast.hourly.precipitation.getOrNull(idx) ?: 0.0,
                  weatherCode = forecast.hourly.weatherCode.getOrNull(idx) ?: currentDto.weatherCode,
                  windSpeedKmh = forecast.hourly.windSpeed10m.getOrNull(idx) ?: currentDto.windSpeed10m,
                  windDirectionDeg =
                    forecast.hourly.windDirection10m.getOrNull(idx) ?: currentDto.windDirection10m,
                  humidityPercent =
                    forecast.hourly.relativeHumidity2m.getOrNull(idx) ?: currentDto.relativeHumidity2m,
                  uvIndex = forecast.hourly.uvIndex.getOrNull(idx) ?: 0.0,
                  visibilityKm = (visMeters / 1000.0).coerceAtLeast(0.1),
                  isDay = (forecast.hourly.isDay.getOrNull(idx) ?: currentDto.isDay) == 1,
                )
              }

          val dailyItems =
            forecast.daily.time.indices.take(7).map { idx ->
              val dCode = forecast.daily.weatherCode.getOrNull(idx) ?: currentDto.weatherCode
              val info = WeatherCodeMapper.describe(dCode, isDay = true)
              DailyForecastItem(
                dateIso = forecast.daily.time[idx],
                weatherCode = dCode,
                tempMinC = forecast.daily.temperature2mMin.getOrNull(idx) ?: currentDto.temperature2m,
                tempMaxC = forecast.daily.temperature2mMax.getOrNull(idx) ?: currentDto.temperature2m,
                precipitationProbabilityMax =
                  forecast.daily.precipitationProbabilityMax.getOrNull(idx) ?: 0,
                precipitationSumMm = forecast.daily.precipitationSum.getOrNull(idx) ?: 0.0,
                windSpeedMaxKmh = forecast.daily.windSpeed10mMax.getOrNull(idx) ?: 0.0,
                uvIndexMax = forecast.daily.uvIndexMax.getOrNull(idx) ?: 0.0,
                sunriseIso = forecast.daily.sunrise.getOrNull(idx).orEmpty(),
                sunsetIso = forecast.daily.sunset.getOrNull(idx).orEmpty(),
                conditionLabel = info.label,
                conditionDescription = info.description,
              )
            }

          val currentUv = forecast.hourly.uvIndex.getOrNull(currentHourIdx) ?: 0.0
          val currentVisKm =
            ((forecast.hourly.visibility.getOrNull(currentHourIdx) ?: 10000.0) / 1000.0)
              .coerceAtLeast(0.1)

          val current =
            CurrentWeather(
              temperatureC = currentDto.temperature2m,
              feelsLikeC = currentDto.apparentTemperature,
              tempMinC = dailyItems.firstOrNull()?.tempMinC ?: currentDto.temperature2m,
              tempMaxC = dailyItems.firstOrNull()?.tempMaxC ?: currentDto.temperature2m,
              humidityPercent = currentDto.relativeHumidity2m,
              windSpeedKmh = currentDto.windSpeed10m,
              windDirectionDeg = currentDto.windDirection10m,
              pressureHpa = currentDto.surfacePressure,
              uvIndex = currentUv,
              visibilityKm = currentVisKm,
              dewPointC = currentDto.dewPoint2m,
              cloudCoverPercent = currentDto.cloudCover,
              precipitationMm = currentDto.precipitation,
              weatherCode = currentDto.weatherCode,
              isDay = isDay,
              conditionLabel = conditionInfo.label,
              conditionDescription = conditionInfo.description,
              localTimeIso = currentDto.time,
              sunriseIso = sunriseToday,
              sunsetIso = sunsetToday,
            )

          val airQuality =
            aqiDto?.usAqi?.let { aqiVal ->
              val (category, desc) = WeatherCodeMapper.aqiCategory(aqiVal)
              AirQuality(
                usAqi = aqiVal,
                category = category,
                description = desc,
                pm25 = aqiDto.pm25 ?: 0.0,
                pm10 = aqiDto.pm10 ?: 0.0,
                ozone = aqiDto.ozone ?: 0.0,
              )
            }

          val alerts = WeatherCodeMapper.deriveAlerts(current, dailyItems.firstOrNull(), airQuality)
          val nowMs = System.currentTimeMillis()

          val bundle =
            WeatherBundle(
              locationKey = locationKey,
              cityName = cityName,
              region = region,
              country = country,
              latitude = latitude,
              longitude = longitude,
              timezone = forecast.timezone,
              current = current,
              hourly = hourlyItems,
              daily = dailyItems,
              airQuality = airQuality,
              alerts = alerts,
              lastUpdatedEpochMs = nowMs,
              isFromCache = false,
            )

          weatherDao.upsertWeatherCache(
            WeatherCacheEntity(
              locationKey = locationKey,
              payloadJson = bundleAdapter.toJson(bundle),
              cachedTempC = current.temperatureC,
              cachedWeatherCode = current.weatherCode,
              cachedIsDay = current.isDay,
              cachedCondition = current.conditionLabel,
              updatedAtEpochMs = nowMs,
            ),
          )
          bundle
        }
      }
    }

  suspend fun saveOrUpdateGpsLocation(
    cityName: String,
    region: String,
    country: String,
    latitude: Double,
    longitude: Double,
  ): String =
    withContext(Dispatchers.IO) {
      val key = "gps_current"
      weatherDao.clearGpsLocations()
      weatherDao.upsertLocation(
        SavedLocationEntity(
          locationKey = key,
          name = cityName,
          region = region,
          country = country,
          latitude = latitude,
          longitude = longitude,
          timezone = "auto",
          isCurrentGps = true,
          addedAtEpochMs = System.currentTimeMillis(),
        ),
      )
      key
    }

  suspend fun saveCity(result: CitySearchResult) =
    withContext(Dispatchers.IO) {
      weatherDao.upsertLocation(
        SavedLocationEntity(
          locationKey = result.locationKey,
          name = result.name,
          region = result.region,
          country = result.country,
          latitude = result.latitude,
          longitude = result.longitude,
          timezone = result.timezone.ifBlank { "auto" },
          isCurrentGps = false,
          addedAtEpochMs = System.currentTimeMillis(),
        ),
      )
    }

  suspend fun removeCity(locationKey: String) =
    withContext(Dispatchers.IO) {
      weatherDao.deleteLocation(locationKey)
      weatherDao.deleteWeatherCache(locationKey)
    }

  suspend fun searchCities(query: String, languageCode: String = "en"): Result<List<CitySearchResult>> =
    withContext(Dispatchers.IO) {
      val trimmed = query.trim()
      if (trimmed.length < 2) return@withContext Result.success(emptyList())
      runCatching {
        geocodingApi
          .searchCities(query = trimmed, language = languageCode)
          .results
          .orEmpty()
          .map {
            CitySearchResult(
              name = it.name,
              region = it.admin1.orEmpty(),
              country = it.country.orEmpty(),
              latitude = it.latitude,
              longitude = it.longitude,
              timezone = it.timezone.orEmpty(),
            )
          }
      }
    }

  suspend fun fetchRadarTimeline(): Result<RadarTimeline> =
    withContext(Dispatchers.IO) {
      runCatching {
        val response = rainViewerApi.getRadarMaps()
        val pastFrames =
          response.radar?.past.orEmpty().map {
            RadarFrame(timeEpochSec = it.time, path = it.path, isForecast = false)
          }
        val nowcastFrames =
          response.radar?.nowcast.orEmpty().map {
            RadarFrame(timeEpochSec = it.time, path = it.path, isForecast = true)
          }
        RadarTimeline(
          host = response.host.ifBlank { "https://tilecache.rainviewer.com" },
          frames = pastFrames + nowcastFrames,
          fetchedAtEpochMs = System.currentTimeMillis(),
        )
      }
    }
}
