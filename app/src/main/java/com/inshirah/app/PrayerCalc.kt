package com.inshirah.app

import kotlin.math.*

enum class Method(val label: String, val fajr: Double, val isha: Double) {
    MWL("رابطة العالم الإسلامي", 18.0, 17.0),
    EGYPT("الهيئة المصرية", 19.5, 17.5)
}

/** Hours in local time (may be NaN at extreme latitudes). */
data class Times(val fajr: Double, val sunrise: Double, val dhuhr: Double,
                 val asr: Double, val maghrib: Double, val isha: Double)

/** Offline astronomical calculation (no network, no external library). */
object PrayerCalc {
    private fun rad(d: Double) = Math.toRadians(d)
    private fun deg(r: Double) = Math.toDegrees(r)
    private fun fix(a: Double, m: Double) = a - m * floor(a / m)

    private fun julian(y0: Int, m0: Int, d: Int): Double {
        var y = y0; var m = m0
        if (m <= 2) { y -= 1; m += 12 }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + d + b - 1524.5
    }

    fun compute(y: Int, m: Int, d: Int, lat: Double, lon: Double, tz: Double, method: Method): Times {
        val dd = julian(y, m, d) - 2451545.0
        val g = rad(fix(357.529 + 0.98560028 * dd, 360.0))
        val q = fix(280.459 + 0.98564736 * dd, 360.0)
        val l = rad(fix(q + 1.915 * sin(g) + 0.020 * sin(2 * g), 360.0))
        val e = rad(23.439 - 0.00000036 * dd)
        val ra = fix(deg(atan2(cos(e) * sin(l), cos(l))) / 15.0, 24.0)
        val eqt = q / 15.0 - ra
        val decl = asin(sin(e) * sin(l))
        val phi = rad(lat)

        val noon = 12 + tz - lon / 15.0 - eqt
        fun t(angleDeg: Double): Double {
            val x = (-sin(rad(angleDeg)) - sin(decl) * sin(phi)) / (cos(decl) * cos(phi))
            return if (x < -1 || x > 1) Double.NaN else deg(acos(x)) / 15.0
        }
        val asrAlt = atan(1.0 / (1 + tan(abs(phi - decl)))) // shadow factor 1 (Shafi'i/Maliki/Hanbali)
        val xa = (sin(asrAlt) - sin(decl) * sin(phi)) / (cos(decl) * cos(phi))
        val asr = if (xa < -1 || xa > 1) Double.NaN else noon + deg(acos(xa)) / 15.0

        return Times(
            fajr = noon - t(method.fajr), sunrise = noon - t(0.833), dhuhr = noon,
            asr = asr, maghrib = noon + t(0.833), isha = noon + t(method.isha)
        )
    }

    /** Qibla bearing in degrees clockwise from true north. */
    fun qibla(lat: Double, lon: Double): Double {
        val kLat = rad(21.4225); val kLon = rad(39.8262)
        val p = rad(lat); val dl = kLon - rad(lon)
        return fix(deg(atan2(sin(dl), cos(p) * tan(kLat) - sin(p) * cos(dl))), 360.0)
    }
}
