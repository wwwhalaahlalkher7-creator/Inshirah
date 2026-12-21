package com.inshirah.app.domain.schedule

import com.inshirah.app.data.preferences.PrayerSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ScheduleTest {
    @Test
    fun noDefaultMakkahScheduleIsReturnedUntilLocationIsSet() {
        assertTrue(Schedule.eventsFor(0, PrayerSettings()).isEmpty())
    }

    @Test
    fun polarDayCalculationFailureDoesNotCrashSchedule() {
        val settings = PrayerSettings(latitude = 89.9, longitude = 0.0, locationConfigured = true)
        val events = Schedule.eventsFor(LocalDate.of(2026, 6, 21), settings)
        assertTrue(events.isEmpty())
    }

    @Test
    fun invalidStoredCoordinatesDoNotCrashOrProduceEvents() {
        val settings = PrayerSettings(latitude = Double.NaN, longitude = 33.98, locationConfigured = true)
        assertTrue(Schedule.eventsFor(LocalDate.of(2026, 12, 21), settings).isEmpty())
    }

    @Test
    fun configuredLocationReturnsSixPrayerAndSunriseEvents() {
        val settings = PrayerSettings(latitude = 17.7, longitude = 33.98, locationConfigured = true, locationName = "عطبرة")
        val events = Schedule.eventsFor(LocalDate.of(2026, 12, 21), settings)
        assertEquals(9, events.size)
        assertEquals("الفجر", events.first().name)
        assertTrue(events.zipWithNext().all { (a, b) -> a.millis <= b.millis })
    }
}
