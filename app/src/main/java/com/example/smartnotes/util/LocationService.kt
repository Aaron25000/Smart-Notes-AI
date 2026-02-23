package com.example.smartnotes.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

data class LocationData(
    val latitude: Double,
    val longitude: Double
)

class LocationService(private val context: Context) {
    private val locationManager: LocationManager =
        context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    fun getCurrentLocation(): Flow<LocationData?> = callbackFlow {
        if (!hasLocationPermission()) {
            trySend(null)
            close()
            return@callbackFlow
        }

        val locationListener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                trySend(LocationData(location.latitude, location.longitude))
                close()
            }

            override fun onStatusChanged(provider: String, status: Int, extras: Bundle?) {}
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {
                trySend(null)
                close()
            }
        }

        try {
            val providers = locationManager.getProviders(true)
            var locationFound = false

            for (provider in providers) {
                try {
                    val lastKnownLocation = locationManager.getLastKnownLocation(provider)
                    if (lastKnownLocation != null) {
                        trySend(LocationData(lastKnownLocation.latitude, lastKnownLocation.longitude))
                        locationFound = true
                        close()
                        return@callbackFlow
                    }
                } catch (e: SecurityException) {
                    // Continue to next provider
                }
            }

            if (!locationFound) {
                // Request a single update
                val bestProvider = locationManager.getBestProvider(
                    android.location.Criteria().apply {
                        accuracy = android.location.Criteria.ACCURACY_FINE
                    },
                    true
                )

                if (bestProvider != null) {
                    try {
                        locationManager.requestSingleUpdate(bestProvider, locationListener, Looper.getMainLooper())
                    } catch (e: SecurityException) {
                        trySend(null)
                        close()
                    } catch (e: Exception) {
                        trySend(null)
                        close()
                    }
                } else {
                    trySend(null)
                    close()
                }
            }
        } catch (e: SecurityException) {
            trySend(null)
            close()
        } catch (e: Exception) {
            trySend(null)
            close()
        }

        awaitClose {
            try {
                locationManager.removeUpdates(locationListener)
            } catch (e: Exception) {
                // Ignore
            }
        }
    }

    private fun hasLocationPermission(): Boolean {
        return PackageManager.PERMISSION_GRANTED ==
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) || PackageManager.PERMISSION_GRANTED ==
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
    }
}

