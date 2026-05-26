package com.safeguard.app.helpers

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Looper
import com.google.android.gms.location.*
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Helper class for GPS location operations using FusedLocationProviderClient.
 */
class LocationHelper(private val context: Context) {

    private val fusedClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    /**
     * Get current device location. Returns null if unavailable.
     * Requires ACCESS_FINE_LOCATION permission.
     */
    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(): Location? {
        return suspendCancellableCoroutine { continuation ->
            // First try last known location for speed
            fusedClient.lastLocation.addOnSuccessListener { location ->
                if (location != null) {
                    continuation.resume(location)
                } else {
                    // Request a fresh location update
                    val request = LocationRequest.Builder(
                        Priority.PRIORITY_HIGH_ACCURACY, 1000L
                    ).setMaxUpdates(1)
                        .setWaitForAccurateLocation(true)
                        .build()

                    val callback = object : LocationCallback() {
                        override fun onLocationResult(result: LocationResult) {
                            fusedClient.removeLocationUpdates(this)
                            continuation.resume(result.lastLocation)
                        }
                    }

                    fusedClient.requestLocationUpdates(
                        request, callback, Looper.getMainLooper()
                    )

                    continuation.invokeOnCancellation {
                        fusedClient.removeLocationUpdates(callback)
                    }
                }
            }.addOnFailureListener {
                continuation.resume(null)
            }
        }
    }

    /**
     * Reverse geocode a lat/lng pair into a human-readable address.
     */
    @Suppress("DEPRECATION")
    fun getAddressFromLocation(latitude: Double, longitude: Double): String {
        return try {
            val geocoder = Geocoder(context, Locale.getDefault())
            val addresses = geocoder.getFromLocation(latitude, longitude, 1)
            if (!addresses.isNullOrEmpty()) {
                val addr = addresses[0]
                buildString {
                    addr.subLocality?.let { append("$it, ") }
                    addr.locality?.let { append("$it, ") }
                    addr.adminArea?.let { append(it) }
                }.ifEmpty { "${latitude.format(4)}, ${longitude.format(4)}" }
            } else {
                "${latitude.format(4)}, ${longitude.format(4)}"
            }
        } catch (e: Exception) {
            "${latitude.format(4)}, ${longitude.format(4)}"
        }
    }

    /**
     * Generate a Google Maps link for the given coordinates.
     */
    fun generateMapsLink(latitude: Double, longitude: Double): String {
        return "https://maps.google.com/?q=$latitude,$longitude"
    }

    /**
     * Check if GPS is currently enabled on the device.
     */
    fun isGpsEnabled(): Boolean {
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        return locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
    }

    private fun Double.format(digits: Int) = "%.${digits}f".format(this)
}
