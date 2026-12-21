package com.inshirah.app

import android.app.Application
import android.util.Log
import com.inshirah.app.data.migration.LegacyStorageMigration
import com.inshirah.app.data.preferences.SettingsRepository
import com.inshirah.app.notifications.Alarms
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class StorageStartupState(
    val isReady: Boolean = false,
    val hasError: Boolean = false
)

class InshirahApplication : Application() {
    val storageStartupState = MutableStateFlow(StorageStartupState())
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        Alarms.ensureNotificationChannels(this)
        applicationScope.launch {
            try {
                // Accessing DataStore completes the selected legacy settings migration first.
                SettingsRepository(this@InshirahApplication).settings.first()
                LegacyStorageMigration(this@InshirahApplication).run()
                storageStartupState.value = StorageStartupState(isReady = true)
                Alarms.scheduleNext(this@InshirahApplication)
            } catch (error: Exception) {
                // Do not clear legacy data or show screens that could overwrite it on migration failure.
                Log.e("InshirahStorage", "Local data migration did not complete.", error)
                storageStartupState.value = StorageStartupState(hasError = true)
            }
        }
    }
}
