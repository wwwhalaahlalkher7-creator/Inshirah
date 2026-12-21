package com.inshirah.app.data.quran.audio

import android.content.Context
import android.net.Uri
import java.io.File

/** Fully offline: the khatma of Al-Zain is bundled into the APK assets at build time. */
class QuranAudioRepository(context: Context) {
    private val app = context.applicationContext

    init {
        // Audio downloaded or imported by older versions is redundant now; free the space.
        File(app.filesDir, "quran_audio").takeIf { it.exists() }?.deleteRecursively()
    }

    data class AyahTiming(val ayah: Int, val startMs: Long, val endMs: Long)
    data class DownloadedReciter(val id: String, val name: String, val code: String, val surahs: Set<Int>)

    companion object {
        const val ID = "alzain"
        const val NAME = "الزين محمد أحمد"
        const val TOTAL_SURAHS = 114
        private const val DIR = "quran_audio/alzain"
    }

    private val bundled: Set<Int> by lazy {
        app.assets.list(DIR).orEmpty()
            .mapNotNull { it.removeSuffix(".opus").takeIf { n -> n != it }?.toIntOrNull() }
            .filter { it in 1..TOTAL_SURAHS }.toSet()
    }

    fun downloadedReciters(): List<DownloadedReciter> =
        if (bundled.isEmpty()) emptyList() else listOf(DownloadedReciter(ID, NAME, ID, bundled))

    fun audioUri(reciterId: String, surahNumber: Int): Uri? =
        if (reciterId != ID || surahNumber !in bundled) null
        else Uri.parse("file:///android_asset/$DIR/%03d.opus".format(java.util.Locale.US, surahNumber))

    /** The bundled recording has no verse timings. */
    fun readAyahTimings(reciterId: String, surahNumber: Int): List<AyahTiming> = emptyList()
}
