package com.inshirah.app.domain.quran

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuranSearchTest {
    private val sample = listOf(
        QuranSurah(1, "الفاتحة", listOf("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ")),
        QuranSurah(2, "البقرة", listOf("اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ"))
    )

    @Test
    fun searchIgnoresArabicDiacriticsAndAlefForms() {
        val results = QuranSearch.search(sample, "الرحمن الرحيم")
        assertEquals(1, results.size)
        assertEquals("الفاتحة", results.single().surahName)
        assertEquals(1, results.single().ayahNumber)
    }

    @Test
    fun searchReturnsAccurateSurahAndAyahReference() {
        val result = QuranSearch.search(sample, "الحمد لله", limit = 5).single()
        assertEquals("سورة الفاتحة • الآية 2", result.reference)
    }

    @Test
    fun invalidVerseReferenceReturnsNull() {
        assertEquals(null, QuranSearch.find(sample, 99, 1))
        assertEquals(null, QuranSearch.find(sample, 1, 99))
    }

    @Test
    fun resultLimitIsRespected() {
        assertTrue(QuranSearch.search(sample, "الله", limit = 1).size <= 1)
    }
}
