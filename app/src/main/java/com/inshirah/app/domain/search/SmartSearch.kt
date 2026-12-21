package com.inshirah.app.domain.search

import com.inshirah.app.data.content.AdhkarData
import com.inshirah.app.data.content.Zikr

/** Lightweight offline retrieval with no model file or network dependency. */
object SmartSearch {
    fun norm(value: String): String = value
        .replace(Regex("[\\u064B-\\u0652\\u0640]"), "")
        .replace('أ', 'ا')
        .replace('إ', 'ا')
        .replace('آ', 'ا')
        .replace('ى', 'ي')
        .replace('ة', 'ه')

    private fun tokens(value: String): Set<String> = norm(value)
        .split(Regex("[^\\p{L}]+"))
        .map { it.removePrefix("ال") }
        .filter { it.length >= 2 }
        .toSet()

    fun search(query: String, limit: Int = 3): List<Zikr> {
        val queryTokens = tokens(query)
        if (queryTokens.isEmpty() || limit <= 0) return emptyList()
        return AdhkarData.adhkar
            .map { zikr ->
                val score = queryTokens.count { it in tokens(zikr.tags) } * 3 +
                    queryTokens.count { it in tokens(zikr.text) }
                zikr to score
            }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
    }
}
