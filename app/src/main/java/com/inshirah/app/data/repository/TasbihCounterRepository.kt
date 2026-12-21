package com.inshirah.app.data.repository

import android.content.Context
import com.inshirah.app.data.local.InshirahDatabase
import com.inshirah.app.data.local.TasbihCounterEntity
import com.inshirah.app.domain.tasbih.TasbihCounterRules
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class TasbihCounterRepository(context: Context) {
    private val dao = InshirahDatabase.get(context).dao()

    fun observe(): Flow<List<TasbihCounterEntity>> = dao.observeTasbihCounters()

    suspend fun ensureDefaults() = mutex.withLock {
        val now = System.currentTimeMillis()
        dao.insertDefaultTasbihCounters(
            DEFAULT_COUNTERS.mapIndexed { index, title ->
                TasbihCounterEntity(
                    id = 1_001L + index,
                    title = title,
                    targetCount = 33,
                    currentCount = 0,
                    createdAtEpochMillis = now,
                    updatedAtEpochMillis = now,
                    isBuiltIn = true
                )
            }
        )
    }

    suspend fun increment(id: Long): Boolean = mutex.withLock {
        dao.incrementTasbihCounter(id, System.currentTimeMillis()) > 0
    }

    suspend fun decrement(id: Long): Boolean = mutex.withLock {
        dao.decrementTasbihCounter(id, System.currentTimeMillis()) > 0
    }

    suspend fun reset(id: Long): Boolean = mutex.withLock {
        dao.resetTasbihCounter(id, System.currentTimeMillis()) > 0
    }

    suspend fun create(titleInput: String, target: Int): Long = mutex.withLock {
        val title = requireNotNull(TasbihCounterRules.normalizeTitle(titleInput)) {
            "اسم العداد يجب أن يكون بين حرفين و60 حرفاً."
        }
        require(target in TasbihCounterRules.MIN_TARGET..TasbihCounterRules.MAX_TARGET) {
            "الهدف يجب أن يكون بين 1 و${TasbihCounterRules.MAX_TARGET}."
        }
        val now = System.currentTimeMillis()
        dao.insertTasbihCounter(
            TasbihCounterEntity(
                title = title,
                targetCount = target,
                currentCount = 0,
                createdAtEpochMillis = now,
                updatedAtEpochMillis = now,
                isBuiltIn = false
            )
        )
    }

    suspend fun update(id: Long, titleInput: String, target: Int): Boolean = mutex.withLock {
        val title = requireNotNull(TasbihCounterRules.normalizeTitle(titleInput)) {
            "اسم العداد يجب أن يكون بين حرفين و60 حرفاً."
        }
        require(target in TasbihCounterRules.MIN_TARGET..TasbihCounterRules.MAX_TARGET) {
            "الهدف يجب أن يكون بين 1 و${TasbihCounterRules.MAX_TARGET}."
        }
        dao.updateTasbihCounter(id, title, target, System.currentTimeMillis()) > 0
    }

    suspend fun deleteCustom(id: Long): Boolean = mutex.withLock {
        dao.deleteCustomTasbihCounter(id) > 0
    }

    private companion object {
        val mutex = Mutex()
        val DEFAULT_COUNTERS = listOf(
            "سُبْحَانَ اللهِ",
            "الْحَمْدُ لِلَّهِ",
            "اللَّهُ أَكْبَرُ",
            "لَا إِلَهَ إِلَّا اللَّهُ",
            "أَسْتَغْفِرُ اللَّهَ"
        )
    }
}
