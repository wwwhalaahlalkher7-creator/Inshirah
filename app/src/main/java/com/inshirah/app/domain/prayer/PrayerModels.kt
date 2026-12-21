package com.inshirah.app.domain.prayer

enum class Method(val label: String, val fajr: Double, val isha: Double) {
    MWL("رابطة العالم الإسلامي", 18.0, 17.0),
    EGYPT("الهيئة المصرية", 19.5, 17.5)
}

/** Prayer times expressed as hours in local civil time. NaN means unavailable at this latitude. */
data class Times(
    val fajr: Double,
    val sunrise: Double,
    val dhuhr: Double,
    val asr: Double,
    val maghrib: Double,
    val isha: Double
)
