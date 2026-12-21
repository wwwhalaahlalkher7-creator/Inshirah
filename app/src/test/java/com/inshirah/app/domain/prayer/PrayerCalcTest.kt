package com.inshirah.app.domain.prayer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class PrayerCalcTest {
    @Test
    fun allSupportedMethodsProduceOrderedPrayerTimesForAtbara() {
        for (method in Method.values()) {
            val times = PrayerCalc.compute(
                y = 2026, m = 12, d = 21,
                lat = 17.7, lon = 33.98,
                method = method
            )
            val all = times.allInstants()
            assertTrue("${method.name}: times should be positive", all.all { it > 0L })
            assertTrue("${method.name}: times should be chronological", all.zipWithNext().all { (a, b) -> a < b })
        }
    }

    @Test
    fun qiblaForAtbaraIsApproximatelyNorthEast() {
        assertEquals(55.0, PrayerCalc.qibla(17.7, 33.98), 0.2)
    }

    @Test
    fun qiblaForCairoMatchesReferenceBearing() {
        assertEquals(136.137, PrayerCalc.qibla(30.0444, 31.2357), 0.01)
    }

    @Test
    fun hanafiAsrIsLaterThanShafiiAsr() {
        val base = PrayerCalc.compute(2026, 12, 21, 17.7, 33.98, Method.MWL, Madhab.SHAFI)
        val hanafi = PrayerCalc.compute(2026, 12, 21, 17.7, 33.98, Method.MWL, Madhab.HANAFI)
        assertTrue(hanafi.asr > base.asr)
    }

    @Test
    fun highLatitudeRuleKeepsReykjavikTimesFinite() {
        val times = PrayerCalc.compute(
            2026, 12, 21, 64.1466, -21.9426, Method.MWL,
            highLatitudePolicy = HighLatitudePolicy.AUTO
        )
        assertTrue(times.allInstants().all { it > 0L })
        assertTrue(times.allInstants().zipWithNext().all { (a, b) -> a < b })
    }

    @Test
    fun publishedAdhanExampleFormatsCorrectlyInNewYorkTimeZone() {
        val times = PrayerCalc.compute(
            y = 2015, m = 7, d = 12,
            lat = 35.7750, lon = -78.6336,
            method = Method.NORTH_AMERICA,
            madhab = Madhab.HANAFI
        )
        val zone = ZoneId.of("America/New_York")
        val formatter = DateTimeFormatter.ofPattern("hh:mm a", Locale.US)
        fun formatted(millis: Long) = Instant.ofEpochMilli(millis).atZone(zone).format(formatter)
        assertEquals("04:42 AM", formatted(times.fajr))
        assertEquals("06:08 AM", formatted(times.sunrise))
        assertEquals("01:21 PM", formatted(times.dhuhr))
        assertEquals("06:22 PM", formatted(times.asr))
        assertEquals("08:32 PM", formatted(times.maghrib))
        assertEquals("09:57 PM", formatted(times.isha))
    }
}
