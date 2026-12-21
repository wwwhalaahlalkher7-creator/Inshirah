package com.inshirah.app.domain.quran

import com.inshirah.app.domain.search.ArabicTextNormalizer

/** Search the locally bundled Quran text. The source text is never normalized for display. */
object QuranSearch {
    fun search(
        surahs: List<QuranSurah>,
        query: String,
        limit: Int = 20
    ): List<QuranVerseMatch> {
        if (limit <= 0) return emptyList()
        val normalizedQuery = ArabicTextNormalizer.normalize(query)
        val queryTokens = ArabicTextNormalizer.tokens(query)
        if (normalizedQuery.length < 2 || queryTokens.isEmpty()) return emptyList()

        return buildList {
            surahs.forEach { surah ->
                surah.ayahs.forEachIndexed { index, text ->
                    val normalizedText = ArabicTextNormalizer.normalize(text)
                    val verseTokens = ArabicTextNormalizer.tokens(text)
                    val matched = queryTokens.count { token ->
                        token in verseTokens || verseTokens.any { it.startsWith(token) }
                    }
                    if (matched > 0) {
                        val score = matched * 4 +
                            if (normalizedText.contains(normalizedQuery)) 8 else 0
                        add(
                            QuranVerseMatch(
                                surahNumber = surah.number,
                                surahName = surah.name,
                                ayahNumber = index + 1,
                                text = text,
                                score = score
                            )
                        )
                    }
                }
            }
        }.sortedWith(compareByDescending<QuranVerseMatch> { it.score }
            .thenBy { it.surahNumber }
            .thenBy { it.ayahNumber })
            .take(limit)
    }

    fun find(surahs: List<QuranSurah>, surahNumber: Int, ayahNumber: Int): QuranVerseMatch? {
        val surah = surahs.getOrNull(surahNumber - 1)?.takeIf { it.number == surahNumber } ?: return null
        val text = surah.ayahs.getOrNull(ayahNumber - 1) ?: return null
        return QuranVerseMatch(surah.number, surah.name, ayahNumber, text, score = 0)
    }
}
