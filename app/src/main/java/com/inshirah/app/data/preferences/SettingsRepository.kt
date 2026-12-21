package com.inshirah.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.inshirah.app.domain.prayer.HighLatitudePolicy
import com.inshirah.app.domain.prayer.Madhab
import com.inshirah.app.domain.prayer.Method
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.inshirahSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "inshirah_settings",
    produceMigrations = { context ->
        listOf(
            SharedPreferencesMigration(
                context,
                "inshirah",
                setOf("lat", "lon", "method")
            )
        )
    }
)

data class PrayerSettings(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val locationConfigured: Boolean = false,
    val locationName: String = "",
    val method: Method = Method.MWL,
    val madhab: Madhab = Madhab.SHAFI,
    val highLatitudePolicy: HighLatitudePolicy = HighLatitudePolicy.AUTO
)

class SettingsRepository(context: Context) {
    private val dataStore = context.applicationContext.inshirahSettingsDataStore

    val settings: Flow<PrayerSettings> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw error
        }
        .map { preferences ->
            val rawLatitude = preferences[LATITUDE]?.toDouble()
            val rawLongitude = preferences[LONGITUDE]?.toDouble()
            val hasValidLocation = rawLatitude != null && rawLongitude != null &&
                rawLatitude.isFinite() && rawLatitude in -90.0..90.0 &&
                rawLongitude.isFinite() && rawLongitude in -180.0..180.0
            PrayerSettings(
                latitude = if (hasValidLocation) rawLatitude!! else 0.0,
                longitude = if (hasValidLocation) rawLongitude!! else 0.0,
                locationConfigured = hasValidLocation,
                locationName = preferences[LOCATION_NAME].orEmpty(),
                method = runCatching { Method.valueOf(preferences[METHOD] ?: Method.MWL.name) }
                    .getOrDefault(Method.MWL),
                madhab = runCatching { Madhab.valueOf(preferences[MADHAB] ?: Madhab.SHAFI.name) }
                    .getOrDefault(Madhab.SHAFI),
                highLatitudePolicy = runCatching {
                    HighLatitudePolicy.valueOf(preferences[HIGH_LATITUDE] ?: HighLatitudePolicy.AUTO.name)
                }.getOrDefault(HighLatitudePolicy.AUTO)
            )
        }

    suspend fun updateLocation(latitude: Double, longitude: Double, name: String = "") {
        require(latitude.isFinite() && latitude in -90.0..90.0) { "Invalid latitude." }
        require(longitude.isFinite() && longitude in -180.0..180.0) { "Invalid longitude." }
        dataStore.edit { preferences ->
            preferences[LATITUDE] = latitude.toFloat()
            preferences[LONGITUDE] = longitude.toFloat()
            preferences[LOCATION_NAME] = name.trim().take(80)
        }
    }

    suspend fun clearLocation() {
        dataStore.edit { preferences ->
            preferences.remove(LATITUDE)
            preferences.remove(LONGITUDE)
            preferences.remove(LOCATION_NAME)
        }
    }

    suspend fun updateMethod(method: Method) {
        dataStore.edit { preferences -> preferences[METHOD] = method.name }
    }

    suspend fun updateMadhab(madhab: Madhab) {
        dataStore.edit { preferences -> preferences[MADHAB] = madhab.name }
    }

    suspend fun updateHighLatitudePolicy(policy: HighLatitudePolicy) {
        dataStore.edit { preferences -> preferences[HIGH_LATITUDE] = policy.name }
    }

    private companion object {
        val LATITUDE = floatPreferencesKey("lat")
        val LONGITUDE = floatPreferencesKey("lon")
        val LOCATION_NAME = stringPreferencesKey("location_name")
        val METHOD = stringPreferencesKey("method")
        val MADHAB = stringPreferencesKey("madhab")
        val HIGH_LATITUDE = stringPreferencesKey("high_latitude_policy")
    }
}
