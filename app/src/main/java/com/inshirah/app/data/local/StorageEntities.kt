package com.inshirah.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** The complete personal snapshot is encrypted before it reaches SQLite. */
@Entity(tableName = "personal_vault")
data class PersonalVaultEntity(
    @PrimaryKey val id: Int = SINGLETON_ID,
    val encryptedPayload: ByteArray
) {
    companion object { const val SINGLETON_ID = 1 }
}

@Entity(tableName = "adhkar_progress", primaryKeys = ["dayKey", "zikrId"])
data class AdhkarProgressEntity(
    val dayKey: String,
    val zikrId: Int,
    val count: Int
)

@Entity(tableName = "adhkar_favorites")
data class AdhkarFavoriteEntity(
    @PrimaryKey val zikrId: Int,
    val createdAtEpochMillis: Long
)

@Entity(tableName = "tasbih_counters")
data class TasbihCounterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val targetCount: Int,
    val currentCount: Int,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
    val isBuiltIn: Boolean
)

@Entity(tableName = "storage_migrations")
data class StorageMigrationEntity(
    @PrimaryKey val key: String,
    val completedAtEpochMillis: Long
)
