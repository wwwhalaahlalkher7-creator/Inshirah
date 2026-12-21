package com.inshirah.app.data.repository

import android.content.Context
import com.inshirah.app.data.content.AdhkarData
import com.inshirah.app.data.local.AdhkarProgressEntity
import com.inshirah.app.data.local.InshirahDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class AdhkarDaySummary(
    val dayKey: String,
    val totalRepeats: Long,
    val completedItems: Int
)

class AdhkarProgressRepository(context: Context) {
    private val dao = InshirahDatabase.get(context).dao()

    fun observe(dayKey: String): Flow<Map<Int, Int>> = dao.observeAdhkarForDay(dayKey).map { rows ->
        rows.associate { it.zikrId to it.count }
    }

    /** Historical progress is retained; the old daily cleanup behavior is intentionally removed. */
    fun observeHistory(fromDay: String): Flow<List<AdhkarDaySummary>> =
        dao.observeAdhkarHistory(fromDay).map { rows ->
            val targets = AdhkarData.adhkar.associate { it.id to it.count }
            rows.groupBy { it.dayKey }.map { (day, dayRows) ->
                AdhkarDaySummary(
                    dayKey = day,
                    totalRepeats = dayRows.sumOf { it.count.toLong() },
                    completedItems = dayRows.count { row ->
                        val target = targets[row.zikrId]
                        target != null && row.count >= target
                    }
                )
            }.sortedByDescending { it.dayKey }
        }

    suspend fun increment(dayKey: String, zikrId: Int, target: Int): Int = mutationMutex.withLock {
        val current = dao.getAdhkarCount(dayKey, zikrId) ?: 0
        val next = (current + 1).coerceAtMost(target.coerceAtLeast(0))
        dao.upsertAdhkarProgress(AdhkarProgressEntity(dayKey, zikrId, next))
        next
    }

    suspend fun reset(dayKey: String, zikrIds: List<Int>) = mutationMutex.withLock {
        if (zikrIds.isNotEmpty()) dao.deleteAdhkarForIds(dayKey, zikrIds)
    }

    private companion object {
        val mutationMutex = Mutex()
    }
}
