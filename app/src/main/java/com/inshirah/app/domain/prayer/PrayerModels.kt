package com.inshirah.app.domain.prayer

import com.batoulapps.adhan2.CalculationMethod as AdhanCalculationMethod
import com.batoulapps.adhan2.HighLatitudeRule as AdhanHighLatitudeRule
import com.batoulapps.adhan2.Madhab as AdhanMadhab

/** Calculation method selected by the user. The enum names preserve v0.3.0 stored values. */
enum class Method(val label: String, internal val adhanMethod: AdhanCalculationMethod) {
    MWL("رابطة العالم الإسلامي", AdhanCalculationMethod.MUSLIM_WORLD_LEAGUE),
    EGYPT("الهيئة المصرية العامة للمساحة", AdhanCalculationMethod.EGYPTIAN),
    KARACHI("جامعة العلوم الإسلامية - كراتشي", AdhanCalculationMethod.KARACHI),
    UMM_AL_QURA("أم القرى - مكة", AdhanCalculationMethod.UMM_AL_QURA),
    DUBAI("دبي", AdhanCalculationMethod.DUBAI),
    MOONSIGHTING_COMMITTEE("لجنة رؤية الهلال", AdhanCalculationMethod.MOON_SIGHTING_COMMITTEE),
    NORTH_AMERICA("أمريكا الشمالية (ISNA)", AdhanCalculationMethod.NORTH_AMERICA),
    KUWAIT("الكويت", AdhanCalculationMethod.KUWAIT),
    QATAR("قطر", AdhanCalculationMethod.QATAR),
    SINGAPORE("سنغافورة", AdhanCalculationMethod.SINGAPORE),
    TURKEY("تركيا - ديانت", AdhanCalculationMethod.TURKEY);

    companion object {
        /** Sensible default from the phone's time zone; the user can override it in settings. */
        fun forZone(zone: String): Method = when {
            zone in setOf("Asia/Riyadh", "Asia/Aden") -> UMM_AL_QURA
            zone in setOf("Africa/Cairo", "Africa/Khartoum", "Africa/Tripoli", "Asia/Damascus", "Asia/Beirut") -> EGYPT
            zone in setOf("Asia/Dubai", "Asia/Muscat") -> DUBAI
            zone == "Asia/Kuwait" -> KUWAIT
            zone in setOf("Asia/Qatar", "Asia/Bahrain") -> QATAR
            zone in setOf("Asia/Karachi", "Asia/Kolkata", "Asia/Dhaka", "Asia/Kabul") -> KARACHI
            zone in setOf("Asia/Singapore", "Asia/Kuala_Lumpur", "Asia/Jakarta") -> SINGAPORE
            zone == "Europe/Istanbul" -> TURKEY
            zone.startsWith("America/") -> NORTH_AMERICA
            else -> MWL
        }
    }
}

enum class Madhab(val label: String, internal val adhanMadhab: AdhanMadhab) {
    SHAFI("الشافعي", AdhanMadhab.SHAFI),
    HANAFI("الحنفي", AdhanMadhab.HANAFI)
}

enum class HighLatitudePolicy(val label: String, internal val adhanRule: AdhanHighLatitudeRule?) {
    AUTO("تلقائي حسب خط العرض", null),
    MIDDLE_OF_NIGHT("منتصف الليل", AdhanHighLatitudeRule.MIDDLE_OF_THE_NIGHT),
    SEVENTH_OF_NIGHT("سُبع الليل", AdhanHighLatitudeRule.SEVENTH_OF_THE_NIGHT),
    TWILIGHT_ANGLE("زاوية الشفق", AdhanHighLatitudeRule.TWILIGHT_ANGLE)
}

/** Actual instants for the selected local civil date, represented as epoch milliseconds. */
data class Times(
    val fajr: Long,
    val sunrise: Long,
    val dhuhr: Long,
    val asr: Long,
    val maghrib: Long,
    val isha: Long
) {
    fun prayerInstants(): List<Long> = listOf(fajr, dhuhr, asr, maghrib, isha)
    fun allInstants(): List<Long> = listOf(fajr, sunrise, dhuhr, asr, maghrib, isha)
}
