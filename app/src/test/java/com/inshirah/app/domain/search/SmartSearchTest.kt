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
    fun searchFindsSleepAdhkar() {
        val results = SmartSearch.search("ذكر قبل النوم")
        assertTrue("Search should return at least one matching result", results.isNotEmpty())
        assertTrue("The bedtime remembrance should be present", results.any { it.id == 14 })
    }
}
