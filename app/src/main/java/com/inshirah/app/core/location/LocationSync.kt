package com.inshirah.app.core.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.inshirah.app.data.preferences.SettingsRepository
import com.inshirah.app.notifications.Alarms
import java.util.TimeZone
import kotlinx.coroutines.flow.first

/**
 * Battery-friendly location policy, used only while the app is open:
 * 1. Always read the phone's cached fix (free) and adopt it if the user moved more than 10 km.
 * 2. Ask for a new fix only when nothing is saved, the time zone changed, or the value is too old.
 */
object LocationSync {
    private const val MOVE_METERS = 10_000f
    private const val CACHE_LIMIT_MILLIS = 24 * 60 * 60 * 1000L

    fun hasPermission(context: Context): Boolean = listOf(
        Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION
    ).any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }

    suspend fun refresh(context: Context, maxAgeMillis: Long, force: Boolean = false): Boolean {
        if (!hasPermission(context)) return false
        return runCatching {
            val repository = SettingsRepository(context)
            val saved = repository.settings.first()
            val now = System.currentTimeMillis()
            val stale = force || !saved.locationConfigured ||
                saved.locationZone != TimeZone.getDefault().id ||
                now - saved.locationUpdatedAt > maxAgeMillis
            val fresh = if (stale) CurrentLocationProvider.getCurrent(context) else null
            val location = fresh ?: cached(context)?.takeIf {
                now - it.time < CACHE_LIMIT_MILLIS && it.time > saved.locationUpdatedAt &&
                    (!saved.locationConfigured || metersFrom(it, saved.latitude, saved.longitude) > MOVE_METERS)
            }
            if (location == null) {
                false
            } else {
                repository.updateLocation(location.latitude, location.longitude, "موقعك الحالي")
                Alarms.scheduleNext(context)
                true
            }
        }.getOrDefault(false)
    }

    private fun metersFrom(location: Location, latitude: Double, longitude: Double): Float {
        val result = FloatArray(1)
        Location.distanceBetween(latitude, longitude, location.latitude, location.longitude, result)
        return result[0]
    }

    @SuppressLint("MissingPermission")
    private fun cached(context: Context): Location? {
        val manager = context.getSystemService(LocationManager::class.java) ?: return null
        return manager.getProviders(true)
            .mapNotNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }
    }
}
