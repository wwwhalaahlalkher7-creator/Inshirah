package com.inshirah.app.domain.schedule

import com.inshirah.app.data.preferences.Prefs
import com.inshirah.app.domain.prayer.PrayerCalc
import java.util.Calendar
import java.util.TimeZone

enum class Kind { PRAYER, SUNRISE, ADHKAR }
data class Event(val name: String, val millis: Long, val kind: Kind)

object Schedule {
    fun eventsFor(daysFromToday: Int, prefs: Prefs): List<Event> {
        val calendar = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, daysFromToday)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val timezoneOffset = TimeZone.getDefault().getOffset(
            calendar.timeInMillis + 12 * 3_600_000L
        ) / 3_600_000.0
        val times = PrayerCalc.compute(
            calendar[Calendar.YEAR],
            calendar[Calendar.MONTH] + 1,
            calendar[Calendar.DAY_OF_MONTH],
            prefs.lat,
            prefs.lon,
            timezoneOffset,
            prefs.method
        )

        fun event(name: String, hour: Double, kind: Kind) =
            if (hour.isNaN()) null else Event(name, calendar.timeInMillis + (hour * 3_600_000).toLong(), kind)

        return listOfNotNull(
            event("الفجر", times.fajr, Kind.PRAYER),
            event("الشروق", times.sunrise, Kind.SUNRISE),
            event("الظهر", times.dhuhr, Kind.PRAYER),
            event("العصر", times.asr, Kind.PRAYER),
            event("المغرب", times.maghrib, Kind.PRAYER),
            event("العشاء", times.isha, Kind.PRAYER),
            event("أذكار الصباح", times.fajr + 0.5, Kind.ADHKAR),
            event("أذكار المساء", times.asr + 0.5, Kind.ADHKAR),
            event("أذكار النوم", times.isha + 1.0, Kind.ADHKAR)
        ).sortedBy { it.millis }
    }

    fun next(prefs: Prefs, now: Long = System.currentTimeMillis()): Event? =
        (0..1).asSequence()
            .flatMap { eventsFor(it, prefs).asSequence() }
            .firstOrNull { it.millis > now }
}
