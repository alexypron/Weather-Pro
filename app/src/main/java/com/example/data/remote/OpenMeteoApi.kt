package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class OpenMeteoResponse(
  val latitude: Double,
  val longitude: Double,
  val timezone: String = "UTC",
  val current: CurrentDto,
  val hourly: HourlyDto,
  val daily: DailyDto,
)

@JsonClass(generateAdapter = true)
data class CurrentDto(
  val time: String,
  @Json(name = "temperature_2m") val temperature2m: Double,
  @Json(name = "relative_humidity_2m") val relativeHumidity2m: Int,
  @Json(name = "apparent_temperature") val apparentTemperature: Double,
  @Json(name = "is_day") val isDay: Int,
  val precipitation: Double = 0.0,
  @Json(name = "weather_code") val weatherCode: Int,
  @Json(name = "cloud_cover") val cloudCover: Int,
  @Json(name = "surface_pressure") val surfacePressure: Double,
  @Json(name = "wind_speed_10m") val windSpeed10m: Double,
  @Json(name = "wind_direction_10m") val windDirection10m: Int,
  @Json(name = "dew_point_2m") val dewPoint2m: Double = 0.0,
)

@JsonClass(generateAdapter = true)
data class HourlyDto(
  val time: List<String>,
  @Json(name = "temperature_2m") val temperature2m: List<Double>,
  @Json(name = "relative_humidity_2m") val relativeHumidity2m: List<Int>,
  @Json(name = "precipitation_probability") val precipitationProbability: List<Int>,
  val precipitation: List<Double> = emptyList(),
  @Json(name = "weather_code") val weatherCode: List<Int>,
  @Json(name = "wind_speed_10m") val windSpeed10m: List<Double>,
  @Json(name = "wind_direction_10m") val windDirection10m: List<Int>,
  val visibility: List<Double> = emptyList(),
  @Json(name = "uv_index") val uvIndex: List<Double> = emptyList(),
  @Json(name = "is_day") val isDay: List<Int> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class DailyDto(
  val time: List<String>,
  @Json(name = "weather_code") val weatherCode: List<Int>,
  @Json(name = "temperature_2m_max") val temperature2mMax: List<Double>,
  @Json(name = "temperature_2m_min") val temperature2mMin: List<Double>,
  val sunrise: List<String>,
  val sunset: List<String>,
  @Json(name = "uv_index_max") val uvIndexMax: List<Double> = emptyList(),
  @Json(name = "precipitation_probability_max") val precipitationProbabilityMax: List<Int> = emptyList(),
  @Json(name = "precipitation_sum") val precipitationSum: List<Double> = emptyList(),
  @Json(name = "wind_speed_10m_max") val windSpeed10mMax: List<Double> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class AirQualityResponse(
  val current: AirQualityCurrentDto? = null,
)

@JsonClass(generateAdapter = true)
data class AirQualityCurrentDto(
  @Json(name = "us_aqi") val usAqi: Int? = null,
  @Json(name = "pm2_5") val pm25: Double? = null,
  val pm10: Double? = null,
  val ozone: Double? = null,
)

@JsonClass(generateAdapter = true)
data class GeocodingResponse(
  val results: List<GeocodingResultDto>? = null,
)

@JsonClass(generateAdapter = true)
data class GeocodingResultDto(
  val name: String,
  val latitude: Double,
  val longitude: Double,
  val country: String? = null,
  val admin1: String? = null,
  val timezone: String? = null,
)

@JsonClass(generateAdapter = true)
data class RainViewerResponse(
  val host: String = "https://tilecache.rainviewer.com",
  val radar: RainViewerRadarDto? = null,
)

@JsonClass(generateAdapter = true)
data class RainViewerRadarDto(
  val past: List<RainViewerFrameDto> = emptyList(),
  val nowcast: List<RainViewerFrameDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class RainViewerFrameDto(
  val time: Long,
  val path: String,
)

interface OpenMeteoForecastApi {
  @GET("v1/forecast")
  suspend fun getForecast(
    @Query("latitude") latitude: Double,
    @Query("longitude") longitude: Double,
    @Query("current")
    current: String =
      "temperature_2m,relative_humidity_2m,apparent_temperature,is_day,precipitation,weather_code,cloud_cover,surface_pressure,wind_speed_10m,wind_direction_10m,dew_point_2m",
    @Query("hourly")
    hourly: String =
      "temperature_2m,relative_humidity_2m,precipitation_probability,precipitation,weather_code,wind_speed_10m,wind_direction_10m,visibility,uv_index,is_day",
    @Query("daily")
    daily: String =
      "weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset,uv_index_max,precipitation_probability_max,precipitation_sum,wind_speed_10m_max",
    @Query("timezone") timezone: String = "auto",
    @Query("forecast_days") forecastDays: Int = 7,
  ): OpenMeteoResponse
}

interface OpenMeteoAirQualityApi {
  @GET("v1/air-quality")
  suspend fun getAirQuality(
    @Query("latitude") latitude: Double,
    @Query("longitude") longitude: Double,
    @Query("current") current: String = "us_aqi,pm2_5,pm10,ozone",
  ): AirQualityResponse
}

interface OpenMeteoGeocodingApi {
  @GET("v1/search")
  suspend fun searchCities(
    @Query("name") query: String,
    @Query("count") count: Int = 12,
    @Query("language") language: String = "en",
    @Query("format") format: String = "json",
  ): GeocodingResponse
}

interface RainViewerApi {
  @GET("public/weather-maps.json")
  suspend fun getRadarMaps(): RainViewerResponse
}
