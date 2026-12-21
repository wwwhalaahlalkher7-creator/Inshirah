package com.inshirah.app.data.quran.audio

import android.content.Context
import android.net.Uri
import android.os.StatFs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.coroutines.coroutineContext

/**
 * Quran audio is never streamed. Network access is used only after the user explicitly starts a
 * download; playback reads completed files from the app-private files directory.
 */
class QuranAudioRepository(context: Context) {
    private val appContext = context.applicationContext
    private val audioRoot = File(appContext.filesDir, "quran_audio")
    private val apiRoot = "https://api.mp3quran.net/v4"

    data class DefaultReciter(val id: String, val name: String, val searchNames: List<String>)
    data class ReciterCandidate(val code: String, val name: String, val latinName: String)
    data class AudioTrack(
        val surahNumber: Int,
        val url: String,
        val bytes: Long,
        val hasAyahTimings: Boolean
    )
    data class ReciterPackage(
        val id: String,
        val name: String,
        val code: String,
        val tracks: List<AudioTrack>
    ) {
        val totalBytes: Long get() = tracks.sumOf { it.bytes.coerceAtLeast(0L) }
    }
    data class DownloadProgress(
        val completedTracks: Int,
        val totalTracks: Int,
        val currentSurah: Int,
        val downloadedBytes: Long,
        val totalBytes: Long
    )
    data class AyahTiming(val ayah: Int, val startMs: Long, val endMs: Long)
    data class DownloadedReciter(
        val id: String,
        val name: String,
        val code: String,
        val surahs: Set<Int>
    )

    companion object {
        val DEFAULT_RECITERS = listOf(
            DefaultReciter("ayman-suwaid", "أيمن رشدي سويد", listOf("أيمن رشدي سويد", "أيمن سويد")),
            DefaultReciter("alzain", "الزين محمد أحمد", listOf("الزين محمد أحمد", "الزين محمد احمد")),
            DefaultReciter("sudais", "عبدالرحمن السديس", listOf("عبدالرحمن السديس", "عبد الرحمن السديس"))
        )

        const val TOTAL_SURAHS = 114
    }

    /** Search is deliberately called only from the user's explicit "discover readers" action. */
    suspend fun searchReciters(query: String): List<ReciterCandidate> = withContext(Dispatchers.IO) {
        val encoded = URLEncoder.encode(query.trim(), Charsets.UTF_8.name())
        val data = getJson("$apiRoot/reciters?q=$encoded").optJSONArray("data") ?: JSONArray()
        buildList {
            for (index in 0 until data.length()) {
                val item = data.optJSONObject(index) ?: continue
                val code = item.optString("code").trim()
                val name = item.optString("name").trim()
                if (code.isNotBlank() && name.isNotBlank()) {
                    add(ReciterCandidate(code, name, item.optString("name_latin")))
                }
            }
        }
    }

    suspend fun resolveDefault(reciter: DefaultReciter): ReciterPackage {
        val candidates = reciter.searchNames.flatMap { searchReciters(it) }.distinctBy { it.code }
        val targetNames = reciter.searchNames.map { name -> normalizeReaderName(name).split(Regex("\\s+")).filter(String::isNotBlank) }
        val exact = candidates.firstOrNull { candidate ->
            val candidateName = normalizeReaderName(candidate.name)
            targetNames.any { tokens -> tokens.all { token -> candidateName.contains(token) } }
        } ?: throw IOException("لم نعثر على تطابق موثوق للقارئ ${reciter.name}. جرّب البحث عنه بالاسم من قائمة القراء.")
        return resolveCandidate(reciter.id, exact.copy(name = reciter.name))
    }

    private fun normalizeReaderName(value: String): String = value
        .replace(Regex("[\u064B-\u065F\u0670ـ]"), "")
        .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا')
        .replace('ى', 'ي')
        .trim()

    suspend fun resolveCandidate(candidate: ReciterCandidate): ReciterPackage {
        val safeId = candidate.code.replace(Regex("[^A-Za-z0-9_-]"), "-").trim('-').ifBlank { "reader" }
        return resolveCandidate(safeId, candidate)
    }

    private suspend fun resolveCandidate(id: String, candidate: ReciterCandidate): ReciterPackage = withContext(Dispatchers.IO) {
        val encodedCode = candidate.code.split('/').joinToString("/") { Uri.encode(it) }
        val recitations = getJson("$apiRoot/recitations?reciter=${Uri.encode(candidate.code)}&all=true")
            .optJSONArray("data") ?: JSONArray()
        val best = (0 until recitations.length())
            .mapNotNull { recitations.optJSONObject(it) }
            .maxByOrNull { item ->
                val coverage = item.optJSONObject("coverage")
                val complete = if (coverage?.optBoolean("complete") == true) 1000 else 0
                complete + (coverage?.optJSONArray("surahs")?.length() ?: 0) +
                    if (item.optBoolean("has_ayah_timings")) 10 else 0
            } ?: throw IOException("لا توجد رواية صوتية متاحة لهذا القارئ حالياً.")
        val recitationCode = best.optString("code").ifBlank { encodedCode }
        val available = best.optJSONObject("coverage")?.optJSONArray("surahs")
        val availableSurahs = if (available == null) (1..TOTAL_SURAHS).toSet() else buildSet {
            for (index in 0 until available.length()) add(available.optInt(index))
        }.filter { it in 1..TOTAL_SURAHS }.toSet()
        val recitationPath = recitationCode.split('/').joinToString("/") { Uri.encode(it) }

        // v4 exposes reusable audio.base + audio.files patterns on the recitation resource.
        val recitationDetails = runCatching { getJson("$apiRoot/recitations/$recitationPath") }.getOrNull()
            ?.optJSONObject("data")
        val audio = recitationDetails?.optJSONObject("audio")
        val audioBase = audio?.optString("base").orEmpty().takeIf { it.startsWith("https://") }
        val filePatterns = audio?.optJSONObject("files")
        val selectedTier = when {
            !filePatterns?.optString("mp3_64").isNullOrBlank() -> "mp3_64"
            !filePatterns?.optString("original").isNullOrBlank() -> "original"
            else -> ""
        }
        val selectedPattern = filePatterns?.optString(selectedTier).orEmpty()

        // The all=true listing supplies per-file sizes and timing levels; URLs are built from the
        // documented recitation audio base/pattern because the listing itself need not return URLs.
        val listing = runCatching { getJson("$apiRoot/recitations/$recitationPath/surahs?all=true") }.getOrNull()
        val rows = listing?.optJSONArray("data")
            ?: listing?.optJSONObject("data")?.optJSONArray("items")
            ?: listing?.optJSONObject("data")?.optJSONArray("surahs")
        val rowBySurah = buildMap {
            if (rows != null) for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val number = row.optInt("surah", row.optInt("number", 0))
                if (number in 1..TOTAL_SURAHS) put(number, row)
            }
        }

        val tracks = if (audioBase != null && selectedPattern.isNotBlank()) {
            availableSurahs.sorted().mapNotNull { number ->
                val row = rowBySurah[number]
                val files = row?.optJSONObject("files")
                val selectedFile = files?.optJSONObject(selectedTier)
                val bytes = selectedFile?.optLong("bytes")?.takeIf { it > 0L }
                    ?: files?.optJSONObject("original")?.optLong("bytes")?.takeIf { it > 0L }
                    ?: row?.optLong("bytes")?.takeIf { it > 0L }
                    ?: 0L
                val timings = row?.optJSONArray("timings")
                val hasTimings = (0 until (timings?.length() ?: 0)).any { timings?.optString(it) == "ayah" } ||
                    best.optBoolean("has_ayah_timings")
                val filename = selectedPattern.replace("{surah:03d}", "%03d".format(number))
                val url = audioBase.trimEnd('/') + "/" + filename.trimStart('/')
                if (url.startsWith("https://")) AudioTrack(number, url, bytes, hasTimings) else null
            }
        } else emptyList()

        // Fallback: query a single surah resource when a provider response lacks reusable patterns.
        val finalTracks = if (tracks.isNotEmpty()) tracks else buildList {
            for (surah in availableSurahs.sorted()) {
                coroutineContext.ensureActive()
                val response = runCatching { getJson("$apiRoot/recitations/$recitationPath/surahs/$surah") }.getOrNull() ?: continue
                val data = response.optJSONObject("data") ?: continue
                val files = data.optJSONObject("files")
                val low = files?.optJSONObject("mp3_64")
                val original = files?.optJSONObject("original")
                val url = low?.optString("url").orEmpty().ifBlank { original?.optString("url").orEmpty() }
                if (url.startsWith("https://")) {
                    val timingLevels = data.optJSONArray("timings")
                    val hasTimings = (0 until (timingLevels?.length() ?: 0)).any { timingLevels?.optString(it) == "ayah" }
                    add(AudioTrack(
                        surah,
                        url,
                        low?.optLong("bytes")?.takeIf { it > 0L } ?: original?.optLong("bytes")?.coerceAtLeast(0L) ?: 0L,
                        hasTimings
                    ))
                }
            }
        }
        if (finalTracks.isEmpty()) throw IOException("لم تتوفر ملفات صوتية قابلة للتنزيل لهذا القارئ.")
        ReciterPackage(id, candidate.name, recitationCode, finalTracks.sortedBy { it.surahNumber })
    }

    suspend fun download(
        reciter: ReciterPackage,
        onProgress: (DownloadProgress) -> Unit
    ) = withContext(Dispatchers.IO) {
        if (reciter.totalBytes > 0L) {
            val availableBytes = StatFs(appContext.filesDir.absolutePath).availableBytes
            val requiredBytes = reciter.totalBytes + 24L * 1024L * 1024L
            if (availableBytes < requiredBytes) {
                throw IOException("المساحة المتاحة لا تكفي لهذا المصحف. احذف تنزيلات لا تحتاجها ثم أعد المحاولة.")
            }
        }
        val folder = File(audioRoot, reciter.id).apply { mkdirs() }
        if (!folder.isDirectory) throw IOException("تعذّر إنشاء مجلد التلاوات.")
        val manifest = JSONObject()
            .put("id", reciter.id)
            .put("name", reciter.name)
            .put("code", reciter.code)
        var completed = 0
        var bytesDownloaded = 0L
        val totalBytes = reciter.totalBytes
        for (track in reciter.tracks) {
            coroutineContext.ensureActive()
            val destination = File(folder, "%03d.mp3".format(track.surahNumber))
            if (!destination.isFile || destination.length() == 0L) {
                downloadFile(track.url, destination) { currentBytes ->
                    onProgress(DownloadProgress(completed, reciter.tracks.size, track.surahNumber,
                        bytesDownloaded + currentBytes, totalBytes))
                }
            }
            bytesDownloaded += destination.length()
            completed++
            if (track.hasAyahTimings) {
                try {
                    downloadAyahTimings(reciter.code, track.surahNumber, File(folder, "%03d.timings.json".format(track.surahNumber)))
                } catch (cancelled: kotlinx.coroutines.CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    // Audio remains fully usable when optional timing metadata is unavailable.
                }
            }
            manifest.put("surahs", downloadedSurahArray(folder))
            writeAtomically(File(folder, "manifest.json"), manifest.toString().toByteArray(Charsets.UTF_8))
            onProgress(DownloadProgress(completed, reciter.tracks.size, track.surahNumber,
                bytesDownloaded, totalBytes))
        }
    }

    fun downloadedReciters(): List<DownloadedReciter> {
        if (!audioRoot.exists()) return emptyList()
        return audioRoot.listFiles()?.mapNotNull { folder ->
            val manifestFile = File(folder, "manifest.json")
            if (!manifestFile.isFile) return@mapNotNull null
            runCatching {
                val manifest = JSONObject(manifestFile.readText(Charsets.UTF_8))
                val surahs = manifest.optJSONArray("surahs") ?: JSONArray()
                val numbers = buildSet { for (index in 0 until surahs.length()) add(surahs.optInt(index)) }
                    .filter { File(folder, "%03d.mp3".format(it)).isFile }.toSet()
                DownloadedReciter(folder.name, manifest.optString("name"), manifest.optString("code"), numbers)
            }.getOrNull()?.takeIf { it.surahs.isNotEmpty() }
        }?.sortedBy { DEFAULT_RECITERS.indexOfFirst { default -> default.id == it.id }.let { if (it < 0) Int.MAX_VALUE else it } }
            .orEmpty()
    }

    fun audioFile(reciterId: String, surahNumber: Int): File? {
        if (surahNumber !in 1..TOTAL_SURAHS) return null
        return File(File(audioRoot, reciterId), "%03d.mp3".format(surahNumber)).takeIf { it.isFile && it.length() > 0L }
    }

    fun readAyahTimings(reciterId: String, surahNumber: Int): List<AyahTiming> {
        val file = File(File(audioRoot, reciterId), "%03d.timings.json".format(surahNumber))
        if (!file.isFile) return emptyList()
        return runCatching {
            val rows = JSONObject(file.readText(Charsets.UTF_8)).optJSONObject("data")?.optJSONArray("ayahs") ?: JSONArray()
            buildList {
                for (index in 0 until rows.length()) {
                    val row = rows.optJSONArray(index) ?: continue
                    if (row.length() >= 3) add(AyahTiming(row.optInt(0), row.optLong(1), row.optLong(2)))
                }
            }.filter { it.ayah in 1..300 && it.endMs > it.startMs }
        }.getOrDefault(emptyList())
    }

    fun deleteReciter(id: String) {
        val safeId = id.takeIf { it.matches(Regex("[A-Za-z0-9_-]+")) } ?: return
        File(audioRoot, safeId).deleteRecursively()
    }

    private suspend fun downloadAyahTimings(code: String, surah: Int, destination: File) {
        val safeCode = code.split('/').joinToString("/") { Uri.encode(it) }
        val json = getJson("$apiRoot/recitations/$safeCode/surahs/$surah/ayah-timings")
        val rows = json.optJSONObject("data")?.optJSONArray("ayahs") ?: return
        if (rows.length() == 0) return
        writeAtomically(destination, json.toString().toByteArray(Charsets.UTF_8))
    }

    private suspend fun downloadFile(url: String, destination: File, onBytes: (Long) -> Unit) {
        val temporary = File(destination.parentFile, destination.name + ".part")
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 60_000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "Inshirah-Android")
        }
        try {
            connection.connect()
            if (connection.responseCode !in 200..299) throw IOException("تعذّر تنزيل السورة (HTTP ${connection.responseCode}).")
            val expected = connection.contentLengthLong
            var copied = 0L
            var lastReported = 0L
            connection.inputStream.use { input ->
                temporary.outputStream().buffered().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE * 4)
                    while (true) {
                        coroutineContext.ensureActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        copied += count
                        if (copied - lastReported >= 512L * 1024L) {
                            lastReported = copied
                            onBytes(copied)
                        }
                    }
                    output.flush()
                }
            }
            if (copied <= 0L || (expected > 0L && copied < expected)) {
                throw IOException("اكتمل ملف صوتي بحجم غير صحيح؛ أعد المحاولة.")
            }
            if (destination.exists()) destination.delete()
            if (!temporary.renameTo(destination)) throw IOException("تعذّر حفظ ملف التلاوة.")
        } catch (error: Throwable) {
            temporary.delete()
            throw error
        } finally {
            connection.disconnect()
        }
    }

    private fun downloadedSurahArray(folder: File): JSONArray = JSONArray().apply {
        (1..TOTAL_SURAHS).filter { File(folder, "%03d.mp3".format(it)).isFile }.forEach { put(it) }
    }

    private fun writeAtomically(destination: File, bytes: ByteArray) {
        val temporary = File(destination.parentFile, destination.name + ".tmp")
        temporary.writeBytes(bytes)
        if (destination.exists()) destination.delete()
        if (!temporary.renameTo(destination)) throw IOException("تعذّر حفظ بيانات مزامنة التلاوة.")
    }

    private fun getJson(address: String): JSONObject {
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "Inshirah-Android")
        }
        try {
            connection.connect()
            if (connection.responseCode !in 200..299) throw IOException("تعذّر الاتصال بفهرس التلاوات (HTTP ${connection.responseCode}).")
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            return JSONObject(body)
        } finally {
            connection.disconnect()
        }
    }
}
