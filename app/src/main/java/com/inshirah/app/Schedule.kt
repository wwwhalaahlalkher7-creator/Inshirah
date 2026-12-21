package com.inshirah.app

import java.util.Calendar
import java.util.TimeZone

enum class Kind { PRAYER, SUNRISE, ADHKAR }
data class Event(val name: String, val millis: Long, val kind: Kind)

object Schedule {
    fun eventsFor(daysFromToday: Int, p: Prefs): List<Event> {
        val cal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, daysFromToday)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val tz = TimeZone.getDefault().getOffset(cal.timeInMillis + 12 * 3_600_000L) / 3_600_000.0
        val t = PrayerCalc.compute(cal[Calendar.YEAR], cal[Calendar.MONTH] + 1, cal[Calendar.DAY_OF_MONTH], p.lat, p.lon, tz, p.method)
        fun ev(n: String, h: Double, k: Kind) = if (h.isNaN()) null else Event(n, cal.timeInMillis + (h * 3_600_000).toLong(), k)
        return listOfNotNull(
            ev("الفجر", t.fajr, Kind.PRAYER), ev("الشروق", t.sunrise, Kind.SUNRISE),
            ev("الظهر", t.dhuhr, Kind.PRAYER), ev("العصر", t.asr, Kind.PRAYER),
            ev("المغرب", t.maghrib, Kind.PRAYER), ev("العشاء", t.isha, Kind.PRAYER),
            ev("أذكار الصباح", t.fajr + 0.5, Kind.ADHKAR),
            ev("أذكار المساء", t.asr + 0.5, Kind.ADHKAR),
            ev("أذكار النوم", t.isha + 1.0, Kind.ADHKAR)
        ).sortedBy { it.millis }
    }

    fun next(p: Prefs, now: Long = System.currentTimeMillis()): Event? =
        (0..1).flatMap { eventsFor(it, p) }.firstOrNull { it.millis > now }
}
