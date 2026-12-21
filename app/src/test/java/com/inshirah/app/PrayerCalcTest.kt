package com.inshirah.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PrayerCalcTest {
    @Test
    fun makkahPrayerTimesAreFiniteAndChronological() {
        val times = PrayerCalc.compute(
            y = 2026,
            m = 12,
            d = 21,
            lat = 21.4225,
            lon = 39.8262,
            tz = 3.0,
            method = Method.MWL
        )

        val hours = listOf(
            times.fajr,
            times.sunrise,
            times.dhuhr,
            times.asr,
            times.maghrib,
            times.isha
        )

        assertTrue("All sample prayer times must be finite", hours.all { it.isFinite() })
        assertTrue("Prayer times must be in chronological order", hours.zipWithNext().all { (a, b) -> a < b })
    }

    @Test
    fun qiblaForAtbaraIsApproximatelyNorthEast() {
        // Approximate Atbara coordinates; the expected initial bearing is about 55 degrees.
        assertEquals(55.0, PrayerCalc.qibla(17.7, 33.98), 0.2)
    }
}
