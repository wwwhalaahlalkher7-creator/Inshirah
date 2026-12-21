package com.inshirah.app.domain.schedule

import com.inshirah.app.data.preferences.PrayerSettings
import com.inshirah.app.domain.prayer.PrayerCalc
import com.inshirah.app.domain.prayer.PrayerCalculationUnavailableException
import java.time.LocalDate
import java.time.ZoneId


enum class Kind { PRAYER, SUNRISE, ADHKAR }
data class Event(val name: String, val millis: Long, val kind: Kind)

/** Pure scheduling rules. Displayed timetable events are independent from reminder preferences. */
object Schedule {
    fun eventsFor(
        daysFromToday: Int,
        settings: PrayerSettings,
        now: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<Event> {
        if (!settings.locationConfigured) return emptyList()
        val date = java.time.Instant.ofEpochMilli(now).atZone(zoneId).toLocalDate().plusDays(daysFromToday.toLong())
        return eventsFor(date, settings)
    }

    fun eventsFor(date: LocalDate, settings: PrayerSettings): List<Event> {
        if (!settings.locationConfigured) return emptyList()
        if (!settings.latitude.isFinite() || settings.latitude !in -90.0..90.0 ||
            !settings.longitude.isFinite() || settings.longitude !in -180.0..180.0
        ) return emptyList()
        val times = try {
            PrayerCalc.compute(
                y = date.year,
                m = date.monthValue,
                d = date.dayOfMonth,
                lat = settings.latitude,
                lon = settings.longitude,
                method = settings.method,
                madhab = settings.madhab,
                highLatitudePolicy = settings.highLatitudePolicy
            )
        } catch (_: PrayerCalculationUnavailableException) {
            return emptyList()
        }

        fun event(name: String, millis: Long, kind: Kind) = Event(name, millis, kind)
        return listOf(
            event("الفجر", times.fajr, Kind.PRAYER),
            event("الشروق", times.sunrise, Kind.SUNRISE),
            event("الظهر", times.dhuhr, Kind.PRAYER),
            event("العصر", times.asr, Kind.PRAYER),
            event("المغرب", times.maghrib, Kind.PRAYER),
            event("العشاء", times.isha, Kind.PRAYER),
            event("أذكار الصباح", times.fajr + 30 * 60_000L, Kind.ADHKAR),
            event("أذكار المساء", times.asr + 30 * 60_000L, Kind.ADHKAR),
            event("أذكار النوم", times.isha + 60 * 60_000L, Kind.ADHKAR)
        ).sortedBy { it.millis }
    }

    /** Returns only enabled reminders; sunrise is a timetable event, never a notification. */
    fun remindersFor(date: LocalDate, settings: PrayerSettings): List<Event> =
        eventsFor(date, settings).filter { isReminderEnabled(it, settings) }

    fun isReminderEnabled(kind: Kind, name: String, settings: PrayerSettings): Boolean =
        isReminderEnabled(Event(name, 0L, kind), settings)

    private fun isReminderEnabled(event: Event, settings: PrayerSettings): Boolean = when (event.kind) {
        Kind.SUNRISE -> false
        Kind.PRAYER -> settings.prayerRemindersEnabled && when (event.name) {
            "الفجر" -> settings.fajrReminderEnabled
            "الظهر" -> settings.dhuhrReminderEnabled
            "العصر" -> settings.asrReminderEnabled
            "المغرب" -> settings.maghribReminderEnabled
            "العشاء" -> settings.ishaReminderEnabled
            else -> false
        }
        Kind.ADHKAR -> settings.adhkarRemindersEnabled && when (event.name) {
            "أذكار الصباح" -> settings.morningAdhkarReminderEnabled
            "أذكار المساء" -> settings.eveningAdhkarReminderEnabled
            "أذكار النوم" -> settings.sleepAdhkarReminderEnabled
            else -> false
        }
    }

    fun nextReminder(
        settings: PrayerSettings,
        now: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Event? = (0..3).asSequence()
        .flatMap { day ->
            val date = java.time.Instant.ofEpochMilli(now).atZone(zoneId).toLocalDate().plusDays(day.toLong())
            remindersFor(date, settings).asSequence()
        }
        .firstOrNull { it.millis > now }

    /** Next actual prayer, excluding sunrise and adhkar reminders. */
    fun nextPrayer(
        settings: PrayerSettings,
        now: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Event? = (0..2).asSequence()
        .flatMap { eventsFor(it, settings, now, zoneId).asSequence() }
        .firstOrNull { it.kind == Kind.PRAYER && it.millis > now }

    /** Next occurrence of a named prayer, including the next local day when today's time passed. */
    fun nextPrayerNamed(
        prayerName: String,
        settings: PrayerSettings,
        now: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Event? = (0..2).asSequence()
        .flatMap { eventsFor(it, settings, now, zoneId).asSequence() }
        .firstOrNull { it.kind == Kind.PRAYER && it.name == prayerName && it.millis > now }

    /** Current local day's prayer timetable, excluding sunrise and adhkar reminder events. */
    fun prayerTimetable(
        settings: PrayerSettings,
        now: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<Event> = eventsFor(0, settings, now, zoneId).filter { it.kind == Kind.PRAYER }

    /** The Home page uses this for the complete timetable, including the next non-reminder event. */
    fun next(settings: PrayerSettings, now: Long = System.currentTimeMillis(), zoneId: ZoneId = ZoneId.systemDefault()): Event? =
        (0..2).asSequence()
            .flatMap { eventsFor(it, settings, now, zoneId).asSequence() }
            .firstOrNull { it.millis > now }
}
