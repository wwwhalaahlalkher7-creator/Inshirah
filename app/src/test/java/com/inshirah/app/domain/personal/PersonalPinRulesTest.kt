package com.inshirah.app.domain.personal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PersonalPinRulesTest {
    @Test
    fun normalizesAsciiAndArabicDigits() {
        assertEquals("123456", PersonalPinRules.normalize("123456"))
        assertEquals("123456", PersonalPinRules.normalize("١٢٣٤٥٦"))
        assertEquals("123456", PersonalPinRules.normalize("۱۲۳۴۵۶"))
    }

    @Test
    fun requiresExactlySixDigits() {
        assertThrows(IllegalArgumentException::class.java) { PersonalPinRules.normalize("12345") }
        assertThrows(IllegalArgumentException::class.java) { PersonalPinRules.normalize("1234567") }
        assertThrows(IllegalArgumentException::class.java) { PersonalPinRules.normalize("12ab56") }
    }

    @Test
    fun lockoutIncreasesAfterFiveFailuresAndIsBounded() {
        assertEquals(0L, PersonalPinRules.lockoutDelayMillis(4))
        assertEquals(30_000L, PersonalPinRules.lockoutDelayMillis(5))
        assertEquals(60_000L, PersonalPinRules.lockoutDelayMillis(6))
        assertEquals(15 * 60_000L, PersonalPinRules.lockoutDelayMillis(10))
        assertEquals(10, PersonalPinRules.nextFailureCount(Int.MAX_VALUE))
        assertEquals(1, PersonalPinRules.nextFailureCount(-100))
    }
}
