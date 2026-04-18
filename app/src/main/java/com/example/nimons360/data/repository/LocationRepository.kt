package com.example.nimons360.data.repository

import android.annotation.SuppressLint
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject

interface ILocationRepository {
    fun getLocationUpdates(): Flow<Location>
}

class LocationRepository @Inject constructor(
    @ApplicationContext private val context: Context
) : ILocationRepository {

    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    @SuppressLint("MissingPermission")
    override fun getLocationUpdates(): Flow<Location> = callbackFlow {
        val hasLocationPermission =
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED

        if (!hasLocationPermission) {
            close()
            return@callbackFlow
        }

        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        ).filter(locationManager::isProviderEnabled)

        val listener = LocationListener { location ->
            trySend(location)
        }

        providers.forEach { provider ->
            locationManager.requestLocationUpdates(
                provider,
                1000L,
                1f,
                listener,
                Looper.getMainLooper()
            )
        }

        // Send one initial point first so UI can center quickly.
        val lastKnown = providers
            .mapNotNull(locationManager::getLastKnownLocation)
            .maxByOrNull { it.time }

        lastKnown?.let { trySend(it) }

        awaitClose {
            locationManager.removeUpdates(listener)
        }
    }
}