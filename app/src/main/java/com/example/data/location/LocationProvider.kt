package com.example.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import java.util.Locale
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

data class ResolvedDeviceLocation(
  val latitude: Double,
  val longitude: Double,
  val cityName: String,
  val region: String,
  val country: String,
)

class LocationProvider(private val context: Context) {

  private val fusedClient = LocationServices.getFusedLocationProviderClient(context)

  fun hasLocationPermission(): Boolean {
    val fine =
      ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    val coarse =
      ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    return fine || coarse
  }

  @SuppressLint("MissingPermission")
  suspend fun fetchCurrentLocation(): ResolvedDeviceLocation? {
    if (!hasLocationPermission()) return null

    val hasFine =
      ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    val priority =
      if (hasFine) Priority.PRIORITY_BALANCED_POWER_ACCURACY
      else Priority.PRIORITY_LOW_POWER

    val location: android.location.Location =
      suspendCancellableCoroutine<android.location.Location?> { cont ->
        val cts = CancellationTokenSource()
        cont.invokeOnCancellation { cts.cancel() }
        fusedClient
          .getCurrentLocation(priority, cts.token)
          .addOnSuccessListener { current ->
            if (current != null) {
              cont.resume(current)
            } else {
              fusedClient.lastLocation
                .addOnSuccessListener { last -> cont.resume(last) }
                .addOnFailureListener { cont.resume(null) }
            }
          }
          .addOnFailureListener {
            fusedClient.lastLocation
              .addOnSuccessListener { last -> cont.resume(last) }
              .addOnFailureListener { cont.resume(null) }
          }
      } ?: return null

    val address = reverseGeocode(location.latitude, location.longitude)
    val city =
      address?.locality
        ?: address?.subAdminArea
        ?: address?.adminArea
        ?: "Current Location"
    val region = address?.adminArea.orEmpty().takeIf { it != city }.orEmpty()
    val country = address?.countryName.orEmpty()

    return ResolvedDeviceLocation(
      latitude = location.latitude,
      longitude = location.longitude,
      cityName = city,
      region = region,
      country = country,
    )
  }

  @Suppress("DEPRECATION")
  private suspend fun reverseGeocode(lat: Double, lon: Double): Address? =
    withContext(Dispatchers.IO) {
      runCatching {
        if (!Geocoder.isPresent()) return@runCatching null
        val geocoder = Geocoder(context, Locale.getDefault())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          suspendCancellableCoroutine { cont ->
            geocoder.getFromLocation(lat, lon, 1) { list ->
              cont.resume(list.firstOrNull())
            }
          }
        } else {
          geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
        }
      }
        .getOrNull()
    }
}
