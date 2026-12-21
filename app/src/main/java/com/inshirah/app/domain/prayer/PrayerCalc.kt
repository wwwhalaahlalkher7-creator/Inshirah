package com.inshirah.app.domain.prayer

import kotlin.math.*

/** Offline astronomical calculation. This engine is retained from v0.1.1 and covered by unit tests. */
object PrayerCalc {
    private fun rad(d: Double) = Math.toRadians(d)
    private fun deg(r: Double) = Math.toDegrees(r)
    private fun fix(a: Double, m: Double) = a - m * floor(a / m)

    private fun julian(y0: Int, m0: Int, d: Int): Double {
        var y = y0
        var m = m0
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + d + b - 1524.5
    }

    fun compute(
        y: Int,
        m: Int,
        d: Int,
        lat: Double,
        lon: Double,
        tz: Double,
        method: Method
    ): Times {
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
        fun hourAngle(angleDeg: Double): Double {
            val x = (-sin(rad(angleDeg)) - sin(decl) * sin(phi)) / (cos(decl) * cos(phi))
            return if (x < -1 || x > 1) Double.NaN else deg(acos(x)) / 15.0
        }

        val asrAltitude = atan(1.0 / (1 + tan(abs(phi - decl))))
        val asrCosine = (sin(asrAltitude) - sin(decl) * sin(phi)) / (cos(decl) * cos(phi))
        val asr = if (asrCosine < -1 || asrCosine > 1) {
            Double.NaN
        } else {
            noon + deg(acos(asrCosine)) / 15.0
        }

        return Times(
            fajr = noon - hourAngle(method.fajr),
            sunrise = noon - hourAngle(0.833),
            dhuhr = noon,
            asr = asr,
            maghrib = noon + hourAngle(0.833),
            isha = noon + hourAngle(method.isha)
        )
    }

    /** Qibla bearing in degrees clockwise from true north. */
    fun qibla(lat: Double, lon: Double): Double {
        val kaabaLatitude = rad(21.4225)
        val kaabaLongitude = rad(39.8262)
        val latitude = rad(lat)
        val longitudeDifference = kaabaLongitude - rad(lon)
        return fix(
            deg(
                atan2(
                    sin(longitudeDifference),
                    cos(latitude) * tan(kaabaLatitude) - sin(latitude) * cos(longitudeDifference)
                )
            ),
            360.0
        )
    }
}
