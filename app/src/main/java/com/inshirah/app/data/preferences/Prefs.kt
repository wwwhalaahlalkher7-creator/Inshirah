package com.inshirah.app.data.preferences

import android.content.Context
import com.inshirah.app.domain.prayer.Method
import java.time.LocalDate

/** A period record: start/end as epoch days (end = null while ongoing). */
data class Period(val start: Long, val end: Long?)

/** Legacy local preferences retained unchanged in v0.2.0; migration is planned for v0.3.0. */
class Prefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("inshirah", Context.MODE_PRIVATE)

    var lat: Double
        get() = sp.getFloat("lat", 21.4225f).toDouble()
        set(value) { sp.edit().putFloat("lat", value.toFloat()).apply() }

    var lon: Double
        get() = sp.getFloat("lon", 39.8262f).toDouble()
        set(value) { sp.edit().putFloat("lon", value.toFloat()).apply() }

    var method: Method
        get() = runCatching { Method.valueOf(sp.getString("method", Method.MWL.name)!!) }
            .getOrDefault(Method.MWL)
        set(value) { sp.edit().putString("method", value.name).apply() }

    var qadaDays: Int
        get() = sp.getInt("qada", 0)
        set(value) { sp.edit().putInt("qada", value.coerceAtLeast(0)).apply() }

    var periods: List<Period>
        get() = (sp.getString("periods", "") ?: "")
            .split(";")
            .filter { it.isNotBlank() }
            .mapNotNull { encoded ->
                val parts = encoded.split("-")
                val start = parts.getOrNull(0)?.toLongOrNull() ?: return@mapNotNull null
                val end = parts.getOrNull(1)?.toLongOrNull()
                Period(start, end)
            }
        set(value) {
            sp.edit().putString("periods", value.joinToString(";") { "${it.start}-${it.end ?: ""}" }).apply()
        }

    /** While true, prayer reminders are paused and adhkar reminders remain active. */
    val periodActive: Boolean get() = periods.lastOrNull()?.end == null && periods.isNotEmpty()

    fun startPeriod() {
        if (!periodActive) periods = periods + Period(LocalDate.now().toEpochDay(), null)
    }

    fun endPeriod() {
        val updated = periods.toMutableList()
        if (updated.isNotEmpty() && updated.last().end == null) {
            updated[updated.lastIndex] = updated.last().copy(end = LocalDate.now().toEpochDay())
        }
        periods = updated
    }

    fun avgCycle(): Int {
        val starts = periods.map { it.start }
        if (starts.size < 2) return 28
        return starts.zipWithNext { first, second -> (second - first).toInt() }
            .takeLast(6).average().toInt().coerceIn(21, 45)
    }

    fun lastLength(): Int? = periods.lastOrNull { it.end != null }
        ?.let { (it.end!! - it.start + 1).toInt().coerceAtLeast(1) }
}
