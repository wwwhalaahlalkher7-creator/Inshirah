package com.inshirah.app.core.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Criteria
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.Executor
import java.util.function.Consumer
import kotlin.coroutines.resume

/** Uses Android's own LocationManager; no Google Play Services dependency is required. */
object CurrentLocationProvider {
    @SuppressLint("MissingPermission")
    suspend fun getCurrent(context: Context): Location? = withTimeoutOrNull(25_000L) {
        val appContext = context.applicationContext
        val fineGranted = ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!fineGranted && !coarseGranted) return@withTimeoutOrNull null

        val manager = appContext.getSystemService(LocationManager::class.java) ?: return@withTimeoutOrNull null
        val provider = runCatching {
            manager.getBestProvider(
                Criteria().apply {
                    accuracy = if (fineGranted) Criteria.ACCURACY_FINE else Criteria.ACCURACY_COARSE
                    powerRequirement = Criteria.POWER_LOW
                    isAltitudeRequired = false
                    isBearingRequired = false
                    isSpeedRequired = false
                },
                true
            )
        }.getOrNull() ?: manager.getProviders(true).firstOrNull { it == LocationManager.NETWORK_PROVIDER }
            ?: manager.getProviders(true).firstOrNull()
            ?: return@withTimeoutOrNull null

        suspendCancellableCoroutine { continuation ->
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val cancellationSignal = CancellationSignal()
                    val mainExecutor = Executor { command -> Handler(Looper.getMainLooper()).post(command) }
                    manager.getCurrentLocation(
                        provider,
                        cancellationSignal,
                        mainExecutor,
                        Consumer { location -> if (continuation.isActive) continuation.resume(location) }
                    )
                    continuation.invokeOnCancellation { cancellationSignal.cancel() }
                } else {
                    @Suppress("DEPRECATION")
                    val listener = object : LocationListener {
                        override fun onLocationChanged(location: Location) {
                            if (continuation.isActive) continuation.resume(location)
                        }
                        @Deprecated("Deprecated by Android")
                        override fun onStatusChanged(providerName: String?, status: Int, extras: android.os.Bundle?) = Unit
                        override fun onProviderEnabled(providerName: String) = Unit
                        override fun onProviderDisabled(providerName: String) = Unit
                    }
                    @Suppress("DEPRECATION")
                    manager.requestSingleUpdate(provider, listener, Looper.getMainLooper())
                    continuation.invokeOnCancellation { runCatching { manager.removeUpdates(listener) } }
                }
            } catch (_: SecurityException) {
                if (continuation.isActive) continuation.resume(null)
            } catch (_: IllegalArgumentException) {
                if (continuation.isActive) continuation.resume(null)
            }
        }
    }
}
