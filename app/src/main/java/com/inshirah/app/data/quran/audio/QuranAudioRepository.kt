package com.inshirah.app.data.quran.audio

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.IOException
import java.util.zip.ZipInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Fully offline: the user imports the khatma ZIP once; it survives app updates. */
class QuranAudioRepository(context: Context) {
    private val app = context.applicationContext
    private val folder = File(app.filesDir, "quran_audio/alzain")

    data class AyahTiming(val ayah: Int, val startMs: Long, val endMs: Long)
    data class DownloadedReciter(val id: String, val name: String, val code: String, val surahs: Set<Int>)

    companion object {
        const val ID = "alzain"
        const val NAME = "الزين محمد أحمد"
        const val TOTAL_SURAHS = 114
    }

    suspend fun importPack(uri: Uri, onFile: (Int) -> Unit) = withContext(Dispatchers.IO) {
        folder.mkdirs()
        var count = 0
        val input = app.contentResolver.openInputStream(uri) ?: throw IOException("تعذّر فتح الملف.")
        ZipInputStream(input.buffered()).use { zip ->
            while (true) {
                ensureActive()
                val item = zip.nextEntry ?: break
                // Bare file name only, which also blocks path traversal.
                val name = item.name.substringAfterLast('/')
                val number = name.removeSuffix(".opus").toIntOrNull()
                if (!name.endsWith(".opus") || number !in 1..TOTAL_SURAHS) continue
                val part = File(folder, "$name.part")
                try {
                    part.outputStream().use { zip.copyTo(it) }
                    if (part.length() == 0L || !part.renameTo(fileOf(number!!))) throw IOException("تعذّر حفظ $name")
                } finally {
                    part.delete()
                }
                onFile(++count)
            }
        }
        if (count == 0) throw IOException("هذا الملف ليس حزمة ختمة إنشراح.")
    }

    private fun fileOf(surah: Int) = File(folder, "%03d.opus".format(java.util.Locale.US, surah))

    fun downloadedReciters(): List<DownloadedReciter> {
        val surahs = (1..TOTAL_SURAHS).filter { fileOf(it).isFile }.toSet()
        return if (surahs.isEmpty()) emptyList() else listOf(DownloadedReciter(ID, NAME, ID, surahs))
    }

    fun audioUri(reciterId: String, surahNumber: Int): Uri? =
        if (reciterId != ID || surahNumber !in 1..TOTAL_SURAHS) null
        else fileOf(surahNumber).takeIf { it.isFile }?.let { Uri.fromFile(it) }

    /** Word timings made by tools/make_timings.py, grouped into verses. Empty when not generated. */
    fun readAyahTimings(reciterId: String, surahNumber: Int): List<AyahTiming> = runCatching {
        if (reciterId != ID) return emptyList()
        val path = "timings/%03d.json".format(java.util.Locale.US, surahNumber)
        val text = app.assets.open(path).bufferedReader().use { it.readText() }.trim()
        // Accepts a bare array or an object that wraps one.
        val words = if (text.startsWith("[")) org.json.JSONArray(text) else org.json.JSONObject(text).let { root ->
            root.keys().asSequence().firstNotNullOf { root.optJSONArray(it) }
        }
        val verses = sortedMapOf<Int, Pair<Long, Long>>()
        for (i in 0 until words.length()) {
            val word = words.getJSONObject(i)
            val ayah = word.getString("verse_key").substringAfter(':').toInt()
            val start = word.getLong("start_ms")
            val end = word.getLong("end_ms")
            val old = verses[ayah]
            verses[ayah] = minOf(start, old?.first ?: start) to maxOf(end, old?.second ?: end)
        }
        val list = verses.entries.toList()
        list.mapIndexed { i, verse ->
            AyahTiming(verse.key, verse.value.first, list.getOrNull(i + 1)?.value?.first ?: verse.value.second)
        }
    }.getOrDefault(emptyList())
}
