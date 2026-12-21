package com.inshirah.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PersonalVaultEntity::class,
        AdhkarProgressEntity::class,
        AdhkarFavoriteEntity::class,
        TasbihCounterEntity::class,
        StorageMigrationEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class InshirahDatabase : RoomDatabase() {
    abstract fun dao(): InshirahDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `adhkar_favorites` (" +
                        "`zikrId` INTEGER NOT NULL, " +
                        "`createdAtEpochMillis` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`zikrId`))"
                )
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `tasbih_counters` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`title` TEXT NOT NULL, " +
                        "`targetCount` INTEGER NOT NULL, " +
                        "`currentCount` INTEGER NOT NULL, " +
                        "`createdAtEpochMillis` INTEGER NOT NULL, " +
                        "`updatedAtEpochMillis` INTEGER NOT NULL, " +
                        "`isBuiltIn` INTEGER NOT NULL)"
                )
            }
        }

        @Volatile private var instance: InshirahDatabase? = null

        fun get(context: Context): InshirahDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                InshirahDatabase::class.java,
                "inshirah.db"
            )
                .addMigrations(MIGRATION_1_2)
                .build()
                .also { instance = it }
        }
    }
}
