package com.inshirah.app.domain.search

import com.inshirah.app.data.content.AdhkarData
import com.inshirah.app.data.content.Zikr

/** Lightweight offline retrieval over text, tags, categories, and source references. */
object SmartSearch {
    fun norm(value: String): String = ArabicTextNormalizer.normalize(value)

    fun search(query: String, limit: Int = 5): List<Zikr> {
        val queryTokens = ArabicTextNormalizer.tokens(query)
        if (queryTokens.isEmpty() || limit <= 0) return emptyList()
        val normalizedQuery = norm(query)

        return AdhkarData.adhkar
            .map { zikr ->
                val text = norm(zikr.text)
                val tags = ArabicTextNormalizer.tokens(zikr.tags)
                val category = ArabicTextNormalizer.tokens(zikr.category)
                val source = ArabicTextNormalizer.tokens(zikr.source)
                val textTokens = ArabicTextNormalizer.tokens(zikr.text)
                val tokenScore = queryTokens.fold(0) { total, token ->
                    total + when {
                        token in tags -> 5
                        token in category -> 4
                        token in source -> 3
                        token in textTokens -> 2
                        textTokens.any { it.startsWith(token) } -> 1
                        else -> 0
                    }
                }
                val score = tokenScore + if (normalizedQuery.length >= 4 && text.contains(normalizedQuery)) 8 else 0
                zikr to score
            }
            .filter { it.second > 0 }
            .sortedWith(compareByDescending<Pair<Zikr, Int>> { it.second }.thenBy { it.first.id })
            .take(limit)
            .map { it.first }
    }
}
