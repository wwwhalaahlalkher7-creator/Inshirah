package com.inshirah.app.data.repository

import android.content.Context
import com.inshirah.app.data.local.AdhkarFavoriteEntity
import com.inshirah.app.data.local.InshirahDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class AdhkarFavoritesRepository(context: Context) {
    private val dao = InshirahDatabase.get(context).dao()

    fun observeIds(): Flow<Set<Int>> = dao.observeAdhkarFavorites().map { rows ->
        rows.mapTo(mutableSetOf<Int>()) { it.zikrId }
    }

    suspend fun toggle(zikrId: Int): Boolean = mutex.withLock {
        if (dao.isAdhkarFavorite(zikrId)) {
            dao.removeAdhkarFavorite(zikrId)
            false
        } else {
            dao.addAdhkarFavorite(AdhkarFavoriteEntity(zikrId, System.currentTimeMillis()))
            true
        }
    }

    private companion object {
        val mutex = Mutex()
    }
}
