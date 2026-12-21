package com.inshirah.app.data.quran

import android.content.Context
import com.inshirah.app.domain.quran.QuranSurah
import org.json.JSONObject

/** Loads the complete Tanzil text from the APK asset; no Quran text is requested at runtime. */
object QuranAssetLoader {
    const val EXPECTED_SURAH_COUNT = 114
    const val EXPECTED_AYAH_COUNT = 6236
    const val NOTICE_PREFIX = "Tanzil Quran Text"
    const val EXPECTED_EDITION = "quran-simple"
    const val EXPECTED_SOURCE = "https://api.alquran.cloud/v1/quran/quran-simple"
    private val expectedAyahCounts = intArrayOf(7, 286, 200, 176, 120, 165, 206, 75, 129, 109, 123, 111, 43, 52, 99, 128, 111, 110, 98, 135, 112, 78, 118, 64, 77, 227, 93, 88, 69, 60, 34, 30, 73, 54, 45, 83, 182, 88, 75, 85, 54, 53, 89, 59, 37, 35, 38, 29, 18, 45, 60, 49, 62, 55, 78, 96, 29, 22, 24, 13, 14, 11, 11, 18, 12, 12, 30, 52, 52, 44, 28, 28, 20, 56, 40, 31, 50, 40, 46, 42, 29, 19, 36, 25, 22, 17, 19, 26, 30, 20, 15, 21, 11, 8, 8, 19, 5, 8, 8, 11, 11, 8, 3, 9, 5, 4, 7, 3, 6, 3, 5, 4, 5, 6)

    internal fun stripBasmala(text: String): String {
        val words = text.split(" ")
        val first = words.first().filter { it in '\u0621'..'\u064A' && it != '\u0640' }
        return if (first == "بسم" && words.size > 4) words.drop(4).joinToString(" ") else text
    }

    fun load(context: Context): List<QuranSurah> {
        val json = context.assets.open("quran.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        val root = JSONObject(json)
        val notice = root.optString("notice")
        require(notice.startsWith(NOTICE_PREFIX) &&
            notice.contains("Copyright (C) 2007-2021 Tanzil Project") &&
            notice.contains("License: Creative Commons Attribution 3.0") &&
            notice.contains("CHANGING IT IS NOT ALLOWED") &&
            notice.contains("a link is made to tanzil.net")
        ) { "The complete Tanzil attribution and terms notice is missing." }
        require(root.optString("source") == EXPECTED_SOURCE) {
            "Unexpected Quran text source endpoint."
        }
        require(root.optString("mushaf") == "madani-604") { "Expected Madani 604-page mapping." }
        require(root.optString("edition") == EXPECTED_EDITION) {
            "Unexpected Quran edition."
        }
        val source = root.getJSONArray("surahs")
        require(source.length() == EXPECTED_SURAH_COUNT) {
            "Expected $EXPECTED_SURAH_COUNT surahs; found ${source.length()}."
        }

        var ayahCount = 0
        var previousMushafPage = 0
        val surahs = List(source.length()) { index ->
            val item = source.getJSONObject(index)
            val name = item.getString("name").trim()
            require(name.isNotEmpty()) { "Surah ${index + 1} has no name." }
            val sourceAyahs = item.getJSONArray("ayahs")
            require(sourceAyahs.length() == expectedAyahCounts[index]) {
                "Surah ${index + 1} must contain ${expectedAyahCounts[index]} ayahs; found ${sourceAyahs.length()}."
            }
            val raw = List(sourceAyahs.length()) { ayahIndex ->
                sourceAyahs.getString(ayahIndex).also { text ->
                    require(text.isNotBlank()) { "Empty verse at ${index + 1}:${ayahIndex + 1}." }
                    require('\u0000' !in text) { "Invalid null character in Quran text." }
                }
            }
            // The source prefixes the basmala to verse 1; only in Al-Fatiha is it a numbered verse.
            val ayahs = if (index == 0 || index == 8) raw else listOf(stripBasmala(raw.first())) + raw.drop(1)
            val sourcePages = item.optJSONArray("pages")
            require(sourcePages != null && sourcePages.length() == ayahs.size) {
                "Surah ${index + 1} has incomplete Madani page mapping."
            }
            val pages = List(sourcePages.length()) { pageIndex ->
                sourcePages.optInt(pageIndex).also { page ->
                    require(page in 1..604) { "Invalid Mushaf page $page at ${index + 1}:${pageIndex + 1}." }
                    require(page >= previousMushafPage) { "Mushaf page order moved backwards at ${index + 1}:${pageIndex + 1}." }
                    previousMushafPage = page
                }
            }
            ayahCount += ayahs.size
            val shown = item.getJSONArray("display")
            require(shown.length() == ayahs.size) { "Surah ${index + 1} has incomplete display text." }
            val juz = item.getJSONArray("juz")
            QuranSurah(
                number = index + 1,
                // The source names start with the word "surah"; the UI adds it itself.
                name = if (name.substringBefore(' ').filter { it in '\u0621'..'\u064A' } == "سورة") name.substringAfter(' ') else name, ayahs = ayahs, pageNumbers = pages,
                display = List(shown.length()) { shown.getString(it) },
                makki = item.getBoolean("makki"),
                juz = List(juz.length()) { juz.getInt(it) }
            )
        }
        require(ayahCount == EXPECTED_AYAH_COUNT) {
            "Expected $EXPECTED_AYAH_COUNT ayahs; found $ayahCount."
        }
        require(surahs.first().pageNumbers.first() == 1 && surahs.last().pageNumbers.last() == 604) {
            "Madani Mushaf page map must span pages 1 through 604."
        }
        return surahs
    }
}
