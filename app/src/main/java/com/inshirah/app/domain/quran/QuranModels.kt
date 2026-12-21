package com.inshirah.app.domain.quran

data class QuranSurah(
    val number: Int,
    val name: String,
    val ayahs: List<String>,
    val pageNumbers: List<Int> = emptyList(),
    val display: List<String> = ayahs,
    val makki: Boolean = true,
    val juz: List<Int> = emptyList()
)

data class QuranVerseMatch(
    val surahNumber: Int,
    val surahName: String,
    val ayahNumber: Int,
    val text: String,
    val score: Int
) {
    val reference: String get() = "سورة $surahName • الآية $ayahNumber"
    val bookmarkKey: String get() = "$surahNumber:$ayahNumber"
}
