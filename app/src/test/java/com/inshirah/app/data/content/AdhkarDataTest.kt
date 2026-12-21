package com.inshirah.app.data.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdhkarDataTest {
    @Test
    fun idsAreStableAndUniqueAndCountsArePositive() {
        val ids = AdhkarData.adhkar.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(AdhkarData.adhkar.all { it.id > 0 && it.count > 0 })
    }

    @Test
    fun everyPublishedDhikrHasCategoryAndSourceReference() {
        assertTrue(AdhkarData.adhkar.all { it.category in AdhkarData.categories })
        assertTrue(AdhkarData.adhkar.all { it.source.isNotBlank() })
        assertFalse(AdhkarData.adhkar.any { it.sourceUrl != null && !it.sourceUrl.startsWith("https://") })
    }

    @Test
    fun generalDailyIstighfarIsNotMisclassifiedAsEveningOnly() {
        val istighfar = AdhkarData.adhkar.single { it.id == 7 }
        assertEquals(AdhkarData.GENERAL_CATEGORY, istighfar.category)
        assertEquals(100, istighfar.count)
    }
}
