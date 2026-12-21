package com.inshirah.app

import android.content.Context
import java.time.LocalDate

/** A period record: start/end as epoch days (end = null while ongoing). */
data class Period(val start: Long, val end: Long?)

/** Everything is stored locally on the device. */
class Prefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("inshirah", Context.MODE_PRIVATE)

    var lat: Double
        get() = sp.getFloat("lat", 21.4225f).toDouble()   // default: Makkah until location is set
        set(v) = sp.edit().putFloat("lat", v.toFloat()).apply()
    var lon: Double
        get() = sp.getFloat("lon", 39.8262f).toDouble()
        set(v) = sp.edit().putFloat("lon", v.toFloat()).apply()
    var method: Method
        get() = Method.valueOf(sp.getString("method", Method.MWL.name)!!)
        set(v) = sp.edit().putString("method", v.name).apply()
    var qadaDays: Int
        get() = sp.getInt("qada", 0)
        set(v) = sp.edit().putInt("qada", v.coerceAtLeast(0)).apply()

    var periods: List<Period>
        get() = (sp.getString("periods", "") ?: "").split(";").filter { it.isNotBlank() }.map {
            val (s, e) = it.split("-")
            Period(s.toLong(), e.toLongOrNull())
        }
        set(v) = sp.edit().putString("periods", v.joinToString(";") { "${it.start}-${it.end ?: ""}" }).apply()

    /** While true: prayer notifications pause; adhkar reminders continue. */
    val periodActive: Boolean get() = periods.lastOrNull()?.end == null && periods.isNotEmpty()

    fun startPeriod() { periods = periods + Period(LocalDate.now().toEpochDay(), null) }
    fun endPeriod() {
        val l = periods.toMutableList()
        if (l.isNotEmpty() && l.last().end == null) l[l.lastIndex] = l.last().copy(end = LocalDate.now().toEpochDay())
        periods = l
    }
    fun avgCycle(): Int {
        val s = periods.map { it.start }
        if (s.size < 2) return 28
        return s.zipWithNext { a, b -> (b - a).toInt() }.takeLast(6).average().toInt().coerceIn(21, 45)
    }
    fun lastLength(): Int? = periods.lastOrNull { it.end != null }?.let { (it.end!! - it.start + 1).toInt() }
}
