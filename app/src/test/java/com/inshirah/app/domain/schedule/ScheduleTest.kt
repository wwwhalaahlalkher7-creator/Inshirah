package com.inshirah.app.domain.schedule

import com.inshirah.app.data.preferences.PrayerSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class ScheduleTest {
    private val date = LocalDate.of(2026, 12, 21)
    private val configuredSettings = PrayerSettings(
        latitude = 17.7,
        longitude = 33.98,
        locationConfigured = true,
        locationName = "عطبرة"
    )

    @Test
    fun noDefaultMakkahScheduleIsReturnedUntilLocationIsSet() {
        assertTrue(Schedule.eventsFor(0, PrayerSettings()).isEmpty())
        assertTrue(Schedule.remindersFor(date, PrayerSettings()).isEmpty())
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
        assertTrue(Schedule.eventsFor(date, settings).isEmpty())
    }

    @Test
    fun configuredLocationReturnsSixPrayerAndSunriseEventsAndThreeDhikrTimes() {
        val events = Schedule.eventsFor(date, configuredSettings)
        assertEquals(9, events.size)
        assertEquals("الفجر", events.first().name)
        assertTrue(events.zipWithNext().all { (a, b) -> a.millis <= b.millis })
    }

    @Test
    fun remindersExcludeSunriseAndRespectIndividualPrayerSwitches() {
        val settings = configuredSettings.copy(
            fajrReminderEnabled = false,
            asrReminderEnabled = false,
            adhkarRemindersEnabled = false
        )
        val reminders = Schedule.remindersFor(date, settings)

        assertEquals(listOf("الظهر", "المغرب", "العشاء"), reminders.map { it.name })
        assertTrue(reminders.all { it.kind == Kind.PRAYER })
        assertFalse(reminders.any { it.name == "الشروق" })
    }

    @Test
    fun disablingPrayerMasterSwitchKeepsDhikrMasterIndependent() {
        val prayersOff = configuredSettings.copy(prayerRemindersEnabled = false)
        val prayerAndDhikr = Schedule.remindersFor(date, prayersOff)
        assertEquals(3, prayerAndDhikr.size)
        assertTrue(prayerAndDhikr.all { it.kind == Kind.ADHKAR })

        val allOff = prayersOff.copy(adhkarRemindersEnabled = false)
        assertTrue(Schedule.remindersFor(date, allOff).isEmpty())
        assertNull(Schedule.nextReminder(allOff, date.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()))
    }

    @Test
    fun dhikrReminderSwitchesAreIndependent() {
        val settings = configuredSettings.copy(
            prayerRemindersEnabled = false,
            morningAdhkarReminderEnabled = false,
            sleepAdhkarReminderEnabled = false
        )
        val reminders = Schedule.remindersFor(date, settings)
        assertEquals(listOf("أذكار المساء"), reminders.map { it.name })
    }

    @Test
    fun nextReminderSkipsDisabledEventsAndReturnsNextEnabledEvent() {
        val settings = configuredSettings.copy(
            fajrReminderEnabled = false,
            adhkarRemindersEnabled = false
        )
        val startOfDay = date.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        val next = Schedule.nextReminder(settings, startOfDay, ZoneOffset.UTC)
        assertEquals("الظهر", next?.name)
    }

    @Test
    fun anAlarmThatWasAlreadyQueuedIsIgnoredAfterItsSettingIsDisabled() {
        val settings = configuredSettings.copy(fajrReminderEnabled = false)
        assertFalse(Schedule.isReminderEnabled(Kind.PRAYER, "الفجر", settings))
        assertTrue(Schedule.isReminderEnabled(Kind.PRAYER, "الظهر", settings))
        assertFalse(Schedule.isReminderEnabled(Kind.SUNRISE, "الشروق", settings))
    }
    @Test
    fun nextPrayerSkipsSunriseAndAdhkarEvents() {
        val startOfDay = date.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        val next = Schedule.nextPrayer(configuredSettings, startOfDay, ZoneOffset.UTC)
        assertEquals("الفجر", next?.name)
        assertEquals(Kind.PRAYER, next?.kind)
    }

    @Test
    fun namedPrayerCanResolveToTomorrowAfterTodaysOccurrence() {
        val afterIsha = date.plusDays(1).atStartOfDay().minusHours(1).toInstant(ZoneOffset.UTC).toEpochMilli()
        val nextMaghrib = Schedule.nextPrayerNamed("المغرب", configuredSettings, afterIsha, ZoneOffset.UTC)
        assertEquals("المغرب", nextMaghrib?.name)
        assertTrue(nextMaghrib!!.millis > afterIsha)
    }

}
