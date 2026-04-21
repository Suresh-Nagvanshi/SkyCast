package com.botsheloramela.basicweatherapp.data.repository

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.os.Looper
import androidx.core.content.ContextCompat
import com.google.android.gms.location.*
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class LocationRepositoryImpl @Inject constructor(
    private val locationProvider: FusedLocationProviderClient,
    private val context: Context
) : LocationRepository {

    @SuppressLint("MissingPermission")
    override suspend fun getDeviceLocation(): Location? {
        return suspendCancellableCoroutine { continuation ->

            // 🔴 Check permission
            if (ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                continuation.resume(null)
                return@suspendCancellableCoroutine
            }

            // ✅ Try last known location first
            locationProvider.lastLocation
                .addOnSuccessListener { location ->
                    if (location != null) {
                        continuation.resume(location)
                    } else {
                        // 🔥 If null → request new location
                        requestNewLocation(continuation)
                    }
                }
                .addOnFailureListener {
                    // fallback
                    requestNewLocation(continuation)
                }
        }
    }

    @SuppressLint("MissingPermission")
    private fun requestNewLocation(
        continuation: kotlin.coroutines.Continuation<Location?>
    ) {
        val locationRequest = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY, 1000
        ).apply {
            setMaxUpdates(1)
        }.build()

        val locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val location = result.lastLocation
                continuation.resume(location)
                locationProvider.removeLocationUpdates(this)
            }
        }

        locationProvider.requestLocationUpdates(
            locationRequest,
            locationCallback,
            Looper.getMainLooper()
        )
    }
}