package com.inshirah.app

/** Lightweight offline retrieval: no model file, a few KB. Swap in a small embedding model later. */
object SmartSearch {
    fun norm(s: String) = s.replace(Regex("[\\u064B-\\u0652\\u0640]"), "")
        .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ى', 'ي').replace('ة', 'ه')

    private fun tokens(s: String): Set<String> =
        norm(s).split(Regex("[^\\p{L}]+")).map { it.removePrefix("ال") }.filter { it.length >= 2 }.toSet()

    fun search(q: String, limit: Int = 3): List<Zikr> {
        val qt = tokens(q)
        if (qt.isEmpty()) return emptyList()
        return Data.adhkar
            .map { z -> z to (qt.count { it in tokens(z.tags) } * 3 + qt.count { it in tokens(z.text) }) }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .take(limit).map { it.first }
    }
}
