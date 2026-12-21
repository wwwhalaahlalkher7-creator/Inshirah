package com.inshirah.app.domain.tasbih

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TasbihCounterRulesTest {
    @Test
    fun titleIsTrimmedAndWhitespaceIsCollapsed() {
        assertEquals("ذكر مخصص", TasbihCounterRules.normalizeTitle("  ذكر   مخصص  "))
        assertNull(TasbihCounterRules.normalizeTitle(" "))
        assertNull(TasbihCounterRules.normalizeTitle("أ"))
    }

    @Test
    fun targetMustBeWithinSupportedRange() {
        assertEquals(33, TasbihCounterRules.parseTarget("33"))
        assertEquals(33, TasbihCounterRules.parseTarget("٣٣"))
        assertEquals(TasbihCounterRules.MAX_TARGET, TasbihCounterRules.parseTarget("1000000"))
        assertNull(TasbihCounterRules.parseTarget("0"))
        assertNull(TasbihCounterRules.parseTarget("1000001"))
        assertNull(TasbihCounterRules.parseTarget("abc"))
    }

    @Test
    fun incrementAndDecrementNeverOverflowOrGoNegative() {
        assertEquals(1, TasbihCounterRules.increment(0))
        assertEquals(Int.MAX_VALUE, TasbihCounterRules.increment(Int.MAX_VALUE))
        assertEquals(0, TasbihCounterRules.decrement(0))
        assertEquals(0, TasbihCounterRules.decrement(-7))
        assertEquals(4, TasbihCounterRules.decrement(5))
    }

    @Test
    fun progressIsBoundedBetweenZeroAndOne() {
        assertEquals(0f, TasbihCounterRules.progress(0, 33), 0.0001f)
        assertEquals(0.5f, TasbihCounterRules.progress(5, 10), 0.0001f)
        assertEquals(1f, TasbihCounterRules.progress(20, 10), 0.0001f)
        assertTrue(TasbihCounterRules.progress(5, 0) in 0f..1f)
    }
}
