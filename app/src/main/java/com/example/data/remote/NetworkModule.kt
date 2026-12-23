package com.example.data.remote

import com.squareup.moshi.Moshi
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

object NetworkModule {
  val moshi: Moshi by lazy { Moshi.Builder().build() }

  private val okHttpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(12, TimeUnit.SECONDS)
      .readTimeout(12, TimeUnit.SECONDS)
      .writeTimeout(12, TimeUnit.SECONDS)
      .build()
  }

  private fun createRetrofit(baseUrl: String): Retrofit =
    Retrofit.Builder()
      .baseUrl(baseUrl)
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()

  val forecastApi: OpenMeteoForecastApi by lazy {
    createRetrofit("https://api.open-meteo.com/").create(OpenMeteoForecastApi::class.java)
  }

  val airQualityApi: OpenMeteoAirQualityApi by lazy {
    createRetrofit("https://air-quality-api.open-meteo.com/").create(OpenMeteoAirQualityApi::class.java)
  }

  val geocodingApi: OpenMeteoGeocodingApi by lazy {
    createRetrofit("https://geocoding-api.open-meteo.com/").create(OpenMeteoGeocodingApi::class.java)
  }

  val rainViewerApi: RainViewerApi by lazy {
    createRetrofit("https://api.rainviewer.com/").create(RainViewerApi::class.java)
  }
}
