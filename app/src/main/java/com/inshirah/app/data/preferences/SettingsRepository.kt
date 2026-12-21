package com.inshirah.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.inshirah.app.domain.prayer.HighLatitudePolicy
import com.inshirah.app.domain.prayer.Madhab
import com.inshirah.app.domain.prayer.Method
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.util.TimeZone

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
    val highLatitudePolicy: HighLatitudePolicy = HighLatitudePolicy.AUTO,
    val prayerRemindersEnabled: Boolean = true,
    val fajrReminderEnabled: Boolean = true,
    val dhuhrReminderEnabled: Boolean = true,
    val asrReminderEnabled: Boolean = true,
    val maghribReminderEnabled: Boolean = true,
    val ishaReminderEnabled: Boolean = true,
    val adhkarRemindersEnabled: Boolean = true,
    val morningAdhkarReminderEnabled: Boolean = true,
    val eveningAdhkarReminderEnabled: Boolean = true,
    val sleepAdhkarReminderEnabled: Boolean = true,
    val notificationSoundEnabled: Boolean = true,
    val notificationVibrationEnabled: Boolean = true,
    val methodAuto: Boolean = true,
    val locationUpdatedAt: Long = 0L,
    val locationZone: String = ""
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
                method = preferences[METHOD]?.let { runCatching { Method.valueOf(it) }.getOrNull() }
                    ?: Method.forZone(TimeZone.getDefault().id),
                methodAuto = preferences[METHOD] == null,
                locationUpdatedAt = preferences[LOCATION_UPDATED_AT] ?: 0L,
                locationZone = preferences[LOCATION_ZONE].orEmpty(),
                madhab = runCatching { Madhab.valueOf(preferences[MADHAB] ?: Madhab.SHAFI.name) }
                    .getOrDefault(Madhab.SHAFI),
                highLatitudePolicy = runCatching {
                    HighLatitudePolicy.valueOf(preferences[HIGH_LATITUDE] ?: HighLatitudePolicy.AUTO.name)
                }.getOrDefault(HighLatitudePolicy.AUTO),
                prayerRemindersEnabled = preferences[PRAYER_REMINDERS_ENABLED] ?: true,
                fajrReminderEnabled = preferences[FAJR_REMINDER_ENABLED] ?: true,
                dhuhrReminderEnabled = preferences[DHUHR_REMINDER_ENABLED] ?: true,
                asrReminderEnabled = preferences[ASR_REMINDER_ENABLED] ?: true,
                maghribReminderEnabled = preferences[MAGHRIB_REMINDER_ENABLED] ?: true,
                ishaReminderEnabled = preferences[ISHA_REMINDER_ENABLED] ?: true,
                adhkarRemindersEnabled = preferences[ADHKAR_REMINDERS_ENABLED] ?: true,
                morningAdhkarReminderEnabled = preferences[MORNING_ADHKAR_REMINDER_ENABLED] ?: true,
                eveningAdhkarReminderEnabled = preferences[EVENING_ADHKAR_REMINDER_ENABLED] ?: true,
                sleepAdhkarReminderEnabled = preferences[SLEEP_ADHKAR_REMINDER_ENABLED] ?: true,
                notificationSoundEnabled = preferences[NOTIFICATION_SOUND_ENABLED] ?: true,
                notificationVibrationEnabled = preferences[NOTIFICATION_VIBRATION_ENABLED] ?: true
            )
        }

    suspend fun updateLocation(latitude: Double, longitude: Double, name: String = "") {
        require(latitude.isFinite() && latitude in -90.0..90.0) { "Invalid latitude." }
        require(longitude.isFinite() && longitude in -180.0..180.0) { "Invalid longitude." }
        dataStore.edit { preferences ->
            preferences[LATITUDE] = latitude.toFloat()
            preferences[LONGITUDE] = longitude.toFloat()
            preferences[LOCATION_NAME] = name.trim().take(80)
            preferences[LOCATION_UPDATED_AT] = System.currentTimeMillis()
            preferences[LOCATION_ZONE] = TimeZone.getDefault().id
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

    suspend fun useAutomaticMethod() {
        dataStore.edit { preferences -> preferences.remove(METHOD) }
    }

    suspend fun updateMadhab(madhab: Madhab) {
        dataStore.edit { preferences -> preferences[MADHAB] = madhab.name }
    }

    suspend fun updateHighLatitudePolicy(policy: HighLatitudePolicy) {
        dataStore.edit { preferences -> preferences[HIGH_LATITUDE] = policy.name }
    }

    suspend fun updatePrayerRemindersEnabled(enabled: Boolean) = updateBoolean(PRAYER_REMINDERS_ENABLED, enabled)
    suspend fun updateFajrReminderEnabled(enabled: Boolean) = updateBoolean(FAJR_REMINDER_ENABLED, enabled)
    suspend fun updateDhuhrReminderEnabled(enabled: Boolean) = updateBoolean(DHUHR_REMINDER_ENABLED, enabled)
    suspend fun updateAsrReminderEnabled(enabled: Boolean) = updateBoolean(ASR_REMINDER_ENABLED, enabled)
    suspend fun updateMaghribReminderEnabled(enabled: Boolean) = updateBoolean(MAGHRIB_REMINDER_ENABLED, enabled)
    suspend fun updateIshaReminderEnabled(enabled: Boolean) = updateBoolean(ISHA_REMINDER_ENABLED, enabled)
    suspend fun updateAdhkarRemindersEnabled(enabled: Boolean) = updateBoolean(ADHKAR_REMINDERS_ENABLED, enabled)
    suspend fun updateMorningAdhkarReminderEnabled(enabled: Boolean) = updateBoolean(MORNING_ADHKAR_REMINDER_ENABLED, enabled)
    suspend fun updateEveningAdhkarReminderEnabled(enabled: Boolean) = updateBoolean(EVENING_ADHKAR_REMINDER_ENABLED, enabled)
    suspend fun updateSleepAdhkarReminderEnabled(enabled: Boolean) = updateBoolean(SLEEP_ADHKAR_REMINDER_ENABLED, enabled)
    suspend fun updateNotificationSoundEnabled(enabled: Boolean) = updateBoolean(NOTIFICATION_SOUND_ENABLED, enabled)
    suspend fun updateNotificationVibrationEnabled(enabled: Boolean) = updateBoolean(NOTIFICATION_VIBRATION_ENABLED, enabled)

    private suspend fun updateBoolean(key: androidx.datastore.preferences.core.Preferences.Key<Boolean>, enabled: Boolean) {
        dataStore.edit { preferences -> preferences[key] = enabled }
    }

    private companion object {
        val LATITUDE = floatPreferencesKey("lat")
        val LONGITUDE = floatPreferencesKey("lon")
        val LOCATION_NAME = stringPreferencesKey("location_name")
        val LOCATION_UPDATED_AT = longPreferencesKey("location_updated_at")
        val LOCATION_ZONE = stringPreferencesKey("location_zone")
        val METHOD = stringPreferencesKey("method")
        val MADHAB = stringPreferencesKey("madhab")
        val HIGH_LATITUDE = stringPreferencesKey("high_latitude_policy")
        val PRAYER_REMINDERS_ENABLED = booleanPreferencesKey("prayer_reminders_enabled")
        val FAJR_REMINDER_ENABLED = booleanPreferencesKey("fajr_reminder_enabled")
        val DHUHR_REMINDER_ENABLED = booleanPreferencesKey("dhuhr_reminder_enabled")
        val ASR_REMINDER_ENABLED = booleanPreferencesKey("asr_reminder_enabled")
        val MAGHRIB_REMINDER_ENABLED = booleanPreferencesKey("maghrib_reminder_enabled")
        val ISHA_REMINDER_ENABLED = booleanPreferencesKey("isha_reminder_enabled")
        val ADHKAR_REMINDERS_ENABLED = booleanPreferencesKey("adhkar_reminders_enabled")
        val MORNING_ADHKAR_REMINDER_ENABLED = booleanPreferencesKey("morning_adhkar_reminder_enabled")
        val EVENING_ADHKAR_REMINDER_ENABLED = booleanPreferencesKey("evening_adhkar_reminder_enabled")
        val SLEEP_ADHKAR_REMINDER_ENABLED = booleanPreferencesKey("sleep_adhkar_reminder_enabled")
        val NOTIFICATION_SOUND_ENABLED = booleanPreferencesKey("notification_sound_enabled")
        val NOTIFICATION_VIBRATION_ENABLED = booleanPreferencesKey("notification_vibration_enabled")
    }
}
