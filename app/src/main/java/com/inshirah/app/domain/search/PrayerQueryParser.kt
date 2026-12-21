package com.inshirah.app.domain.search

sealed class PrayerQuery {
    data object Next : PrayerQuery()
    data object Timetable : PrayerQuery()
    data class Named(val prayerName: String) : PrayerQuery()
}

/** Detects explicit timetable requests; it does not try to infer a prayer ruling or fatwa. */
object PrayerQueryParser {
    private val prayerNames = listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء")
    private val timeWords = listOf("متي", "وقت", "موعد", "اذان", "متبقي", "باقي", "الساعه")

    fun parse(query: String): PrayerQuery? {
        val normalized = ArabicTextNormalizer.normalize(query)
        if (normalized.isBlank()) return null

        val asksForPrayer = normalized.contains("صلاه") || normalized.contains("اذان") ||
            normalized.contains("مواقيت") || prayerNames.any { normalized.contains(it) }
        if (!asksForPrayer) return null

        if (normalized.contains("مواقيت") || normalized.contains("جدول الصلاه") ||
            normalized.contains("كل الصلوات") || normalized.contains("مواعيد الصلاه")
        ) return PrayerQuery.Timetable

        val namedPrayer = prayerNames.firstOrNull { normalized.contains(it) }
        if (namedPrayer != null && timeWords.any(normalized::contains)) {
            return PrayerQuery.Named(namedPrayer)
        }

        if (normalized.contains("القادمه") || normalized.contains("القادم") ||
            normalized.contains("التالي") || normalized.contains("باقي") ||
            normalized.contains("متبقي") || normalized.contains("كم") ||
            normalized.contains("متي")
        ) return PrayerQuery.Next
        return null
    }
}
