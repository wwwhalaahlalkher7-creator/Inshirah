package com.inshirah.app.domain.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartSearchTest {
    @Test
    fun arabicNormalizationRemovesDiacriticsAndNormalizesAlif() {
        assertEquals("اذا", SmartSearch.norm("إِذَا"))
    }

    @Test
    fun arabicIndicNumbersAreSearchableAsWesternDigits() {
        assertEquals("3469", SmartSearch.norm("٣٤٦٩"))
    }

    @Test
    fun searchFindsSleepAdhkar() {
        val results = SmartSearch.search("ذكر قبل النوم")
        assertTrue("Search should return at least one matching result", results.isNotEmpty())
        assertTrue("The bedtime remembrance should be present", results.any { it.id == 14 })
    }

    @Test
    fun searchIncludesCategoryAndSourceReferences() {
        val results = SmartSearch.search("الترمذي 3469")
        assertTrue(results.any { it.id == 1 })
    }
}
