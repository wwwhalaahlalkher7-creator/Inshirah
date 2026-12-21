package com.inshirah.app.data.migration

import android.content.Context
import com.inshirah.app.core.security.AndroidKeystoreVaultCipher
import com.inshirah.app.data.content.AdhkarData
import com.inshirah.app.data.local.AdhkarProgressEntity
import com.inshirah.app.data.local.InshirahDatabase
import com.inshirah.app.data.local.PersonalVaultEntity
import com.inshirah.app.data.local.StorageMigrationEntity
import com.inshirah.app.domain.personal.PersonalRecords
import com.inshirah.app.domain.personal.PersonalRecordsCodec
import java.time.LocalDate
import androidx.room.withTransaction

/** One-shot, transactional migration from v0.1.x SharedPreferences into Room/DataStore. */
class LegacyStorageMigration(private val context: Context) {
    suspend fun run() {
        val database = InshirahDatabase.get(context)
        val dao = database.dao()
        val legacyPersonal = context.getSharedPreferences(LEGACY_PERSONAL_PREFS, Context.MODE_PRIVATE)
        val legacyAdhkar = context.getSharedPreferences(LEGACY_ADHKAR_PREFS, Context.MODE_PRIVATE)
        val today = LocalDate.now().toString()

        database.withTransaction {
            if (!dao.isMigrationComplete(MIGRATION_KEY)) {
                val personal = PersonalRecords(
                    qadaDays = legacyPersonal.getInt("qada", 0).coerceAtLeast(0),
                    periods = LegacyPeriodParser.parse(legacyPersonal.getString("periods", ""))
                )
                dao.upsertPersonalVault(
                    PersonalVaultEntity(
                        encryptedPayload = AndroidKeystoreVaultCipher().encrypt(PersonalRecordsCodec.encode(personal))
                    )
                )

                val migratedCounts = if (legacyAdhkar.getString("day", null) == today) {
                    AdhkarData.adhkar.mapNotNull { zikr ->
                        val count = legacyAdhkar.getInt("z${zikr.id}", 0).coerceIn(0, zikr.count)
                        if (count > 0) AdhkarProgressEntity(today, zikr.id, count) else null
                    }
                } else emptyList()
                if (migratedCounts.isNotEmpty()) dao.upsertAdhkarProgress(migratedCounts)

                dao.insertMigrationMarker(
                    StorageMigrationEntity(MIGRATION_KEY, System.currentTimeMillis())
                )
            }
        }

        // Clear old copies only after Room commits the complete migration.
        check(legacyPersonal.edit().remove("qada").remove("periods").commit()) {
            "Unable to clear migrated legacy personal preferences."
        }
        check(legacyAdhkar.edit().clear().commit()) {
            "Unable to clear migrated legacy adhkar progress."
        }
    }

    private companion object {
        const val LEGACY_PERSONAL_PREFS = "inshirah"
        const val LEGACY_ADHKAR_PREFS = "adhkar_progress"
        const val MIGRATION_KEY = "legacy_shared_preferences_v1"
    }
}
