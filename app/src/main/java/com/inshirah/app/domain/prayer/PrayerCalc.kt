package com.inshirah.app.domain.prayer

import com.batoulapps.adhan2.Coordinates
import com.batoulapps.adhan2.PrayerTimes as AdhanPrayerTimes
import com.batoulapps.adhan2.Qibla as AdhanQibla
import com.batoulapps.adhan2.data.DateComponents
import java.time.LocalDate
import kotlin.time.toEpochMilliseconds

/**
 * Offline prayer-time and Qibla adapter around the MIT-licensed Adhan Kotlin engine.
 * Prayer instants are UTC epoch values; UI formatting applies the device time zone.
 */
object PrayerCalc {
    fun compute(
        y: Int,
        m: Int,
        d: Int,
        lat: Double,
        lon: Double,
        method: Method,
        madhab: Madhab = Madhab.SHAFI,
        highLatitudePolicy: HighLatitudePolicy = HighLatitudePolicy.AUTO
    ): Times {
        require(lat.isFinite() && lat in -90.0..90.0) { "Invalid latitude." }
        require(lon.isFinite() && lon in -180.0..180.0) { "Invalid longitude." }
        val date = LocalDate.of(y, m, d)
        val coordinates = Coordinates(lat, lon)
        val parameters = method.adhanMethod.parameters.copy(
            madhab = madhab.adhanMadhab,
            highLatitudeRule = highLatitudePolicy.adhanRule
        )
        val calculated = try {
            AdhanPrayerTimes(
                coordinates,
                DateComponents(date.year, date.monthValue, date.dayOfMonth),
                parameters
            )
        } catch (error: IllegalStateException) {
            throw PrayerCalculationUnavailableException(
                "The selected location/date has no calculable sunrise or sunset.", error
            )
        }

        return Times(
            fajr = calculated.fajr.toEpochMilliseconds(),
            sunrise = calculated.sunrise.toEpochMilliseconds(),
            dhuhr = calculated.dhuhr.toEpochMilliseconds(),
            asr = calculated.asr.toEpochMilliseconds(),
            maghrib = calculated.maghrib.toEpochMilliseconds(),
            isha = calculated.isha.toEpochMilliseconds()
        )
    }

    /** Bearing clockwise from true north, in degrees in [0, 360). */
    fun qibla(lat: Double, lon: Double): Double {
        require(lat.isFinite() && lat in -90.0..90.0) { "Invalid latitude." }
        require(lon.isFinite() && lon in -180.0..180.0) { "Invalid longitude." }
        val direction = AdhanQibla(Coordinates(lat, lon)).direction
        return ((direction % 360.0) + 360.0) % 360.0
    }
}


class PrayerCalculationUnavailableException(message: String, cause: Throwable? = null) :
    IllegalStateException(message, cause)
