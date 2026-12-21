package com.inshirah.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface InshirahDao {
    @Query("SELECT * FROM personal_vault WHERE id = 1 LIMIT 1")
    fun observePersonalVault(): Flow<PersonalVaultEntity?>

    @Query("SELECT * FROM personal_vault WHERE id = 1 LIMIT 1")
    suspend fun getPersonalVault(): PersonalVaultEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPersonalVault(entity: PersonalVaultEntity)

    @Query("SELECT * FROM adhkar_progress WHERE dayKey = :dayKey")
    fun observeAdhkarForDay(dayKey: String): Flow<List<AdhkarProgressEntity>>

    @Query("SELECT * FROM adhkar_progress WHERE dayKey >= :fromDay ORDER BY dayKey DESC, zikrId ASC")
    fun observeAdhkarHistory(fromDay: String): Flow<List<AdhkarProgressEntity>>

    @Query("SELECT count FROM adhkar_progress WHERE dayKey = :dayKey AND zikrId = :zikrId LIMIT 1")
    suspend fun getAdhkarCount(dayKey: String, zikrId: Int): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAdhkarProgress(entity: AdhkarProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAdhkarProgress(entities: List<AdhkarProgressEntity>)

    @Query("DELETE FROM adhkar_progress WHERE dayKey = :dayKey AND zikrId IN (:zikrIds)")
    suspend fun deleteAdhkarForIds(dayKey: String, zikrIds: List<Int>)

    @Query("SELECT * FROM adhkar_favorites ORDER BY createdAtEpochMillis DESC")
    fun observeAdhkarFavorites(): Flow<List<AdhkarFavoriteEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM adhkar_favorites WHERE zikrId = :zikrId)")
    suspend fun isAdhkarFavorite(zikrId: Int): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addAdhkarFavorite(favorite: AdhkarFavoriteEntity)

    @Query("DELETE FROM adhkar_favorites WHERE zikrId = :zikrId")
    suspend fun removeAdhkarFavorite(zikrId: Int)

    @Query("SELECT * FROM tasbih_counters ORDER BY isBuiltIn DESC, createdAtEpochMillis ASC, id ASC")
    fun observeTasbihCounters(): Flow<List<TasbihCounterEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDefaultTasbihCounters(counters: List<TasbihCounterEntity>)

    @Insert
    suspend fun insertTasbihCounter(counter: TasbihCounterEntity): Long

    @Query("UPDATE tasbih_counters SET currentCount = CASE WHEN currentCount < 2147483647 THEN currentCount + 1 ELSE currentCount END, updatedAtEpochMillis = :updatedAt WHERE id = :id")
    suspend fun incrementTasbihCounter(id: Long, updatedAt: Long): Int

    @Query("UPDATE tasbih_counters SET currentCount = CASE WHEN currentCount > 0 THEN currentCount - 1 ELSE 0 END, updatedAtEpochMillis = :updatedAt WHERE id = :id")
    suspend fun decrementTasbihCounter(id: Long, updatedAt: Long): Int

    @Query("UPDATE tasbih_counters SET currentCount = 0, updatedAtEpochMillis = :updatedAt WHERE id = :id")
    suspend fun resetTasbihCounter(id: Long, updatedAt: Long): Int

    @Query("UPDATE tasbih_counters SET title = :title, targetCount = :target, updatedAtEpochMillis = :updatedAt WHERE id = :id")
    suspend fun updateTasbihCounter(id: Long, title: String, target: Int, updatedAt: Long): Int

    @Query("DELETE FROM tasbih_counters WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustomTasbihCounter(id: Long): Int

    @Query("SELECT EXISTS(SELECT 1 FROM storage_migrations WHERE `key` = :key)")
    suspend fun isMigrationComplete(key: String): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMigrationMarker(marker: StorageMigrationEntity)
}
