package com.inshirah.app.domain.schedule

import com.inshirah.app.data.preferences.PrayerSettings
import com.inshirah.app.domain.prayer.PrayerCalc
import com.inshirah.app.domain.prayer.PrayerCalculationUnavailableException
import java.time.LocalDate
import java.time.ZoneId


enum class Kind { PRAYER, SUNRISE, ADHKAR }
data class Event(val name: String, val millis: Long, val kind: Kind)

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

    fun next(settings: PrayerSettings, now: Long = System.currentTimeMillis(), zoneId: ZoneId = ZoneId.systemDefault()): Event? =
        (0..2).asSequence()
            .flatMap { eventsFor(it, settings, now, zoneId).asSequence() }
            .firstOrNull { it.millis > now }
}
