package com.inshirah.app.features.quran

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.inshirah.app.core.designsystem.BrandPalette
import com.inshirah.app.core.designsystem.MutedNote
import com.inshirah.app.data.quran.audio.QuranAudioRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
internal fun QuranAudioLibrary(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val repository = remember(context) { QuranAudioRepository(context) }
    val scope = rememberCoroutineScope()
    var downloaded by remember { mutableStateOf(repository.downloadedReciters()) }
    var pendingPackage by remember { mutableStateOf<QuranAudioRepository.ReciterPackage?>(null) }
    var preparingId by remember { mutableStateOf<String?>(null) }
    var activeDownloadId by remember { mutableStateOf<String?>(null) }
    var progress by remember { mutableStateOf<QuranAudioRepository.DownloadProgress?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var downloadJob by remember { mutableStateOf<Job?>(null) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var searchText by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<QuranAudioRepository.ReciterCandidate>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }

    fun prepareDefault(reciter: QuranAudioRepository.DefaultReciter) {
        if (preparingId != null || activeDownloadId != null) return
        scope.launch {
            preparingId = reciter.id
            errorMessage = null
            runCatching { repository.resolveDefault(reciter) }
                .onSuccess { pendingPackage = it }
                .onFailure { errorMessage = it.localizedMessage ?: "تعذّر تجهيز التنزيل." }
            preparingId = null
        }
    }

    fun prepareCandidate(candidate: QuranAudioRepository.ReciterCandidate) {
        if (preparingId != null || activeDownloadId != null) return
        scope.launch {
            preparingId = candidate.code
            errorMessage = null
            runCatching { repository.resolveCandidate(candidate) }
                .onSuccess { pendingPackage = it; showSearchDialog = false }
                .onFailure { errorMessage = it.localizedMessage ?: "تعذّر تجهيز التنزيل." }
            preparingId = null
        }
    }

    fun startDownload(pack: QuranAudioRepository.ReciterPackage) {
        if (downloadJob?.isActive == true) return
        pendingPackage = null
        activeDownloadId = pack.id
        progress = null
        errorMessage = null
        downloadJob = scope.launch {
            try {
                repository.download(pack) { value ->
                    scope.launch { progress = value }
                }
                downloaded = withContext(Dispatchers.IO) { repository.downloadedReciters() }
            } catch (cancelled: CancellationException) {
                errorMessage = "أُلغي التنزيل. ستبقى السور المكتملة محفوظة ويمكن استكمال الباقي لاحقاً."
                throw cancelled
            } catch (error: Exception) {
                errorMessage = error.localizedMessage ?: "توقف التنزيل بسبب خطأ غير متوقع."
                downloaded = withContext(Dispatchers.IO) { repository.downloadedReciters() }
            } finally {
                // A cancelled coroutine cannot switch contexts itself; refresh through the parent scope.
                scope.launch {
                    downloaded = withContext(Dispatchers.IO) { repository.downloadedReciters() }
                }
                activeDownloadId = null
                downloadJob = null
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth()
            .background(BrandPalette.Black, RoundedCornerShape(22.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("مكتبة التلاوات الصوتية", color = BrandPalette.White, fontSize = 18.sp)
        MutedNote("إنشراح يعمل دون اتصال. لا يوجد بث مباشر؛ عند اختيار التنزيل فقط، تُحفظ ملفات القارئ على جهازك ثم تستمع إليها دون إنترنت.")

        QuranAudioRepository.DEFAULT_RECITERS.forEach { reciter ->
            val local = downloaded.firstOrNull { it.id == reciter.id }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(reciter.name, color = BrandPalette.SoftWhite, fontSize = 15.sp)
                    Text(
                        when {
                            activeDownloadId == reciter.id -> "جارٍ التنزيل…"
                            local?.surahs?.size == QuranAudioRepository.TOTAL_SURAHS -> "المصحف محفوظ على الجهاز • 114 سورة"
                            local != null -> "محفوظ ${local.surahs.size} من 114 سورة"
                            preparingId == reciter.id -> "جارٍ تجهيز قائمة التنزيل…"
                            else -> "متاح للتنزيل عند الطلب"
                        },
                        color = BrandPalette.Muted,
                        fontSize = 11.sp
                    )
                }
                if (activeDownloadId == reciter.id) {
                    TextButton(onClick = { downloadJob?.cancel() }) {
                        Text("إلغاء", color = BrandPalette.GradientEnd)
                    }
                } else if (local != null) {
                    TextButton(onClick = {
                        scope.launch {
                            withContext(Dispatchers.IO) { repository.deleteReciter(reciter.id) }
                            downloaded = withContext(Dispatchers.IO) { repository.downloadedReciters() }
                        }
                    }) {
                        Text("حذف", color = BrandPalette.Muted)
                    }
                    if (local.surahs.size < QuranAudioRepository.TOTAL_SURAHS) {
                        TextButton(onClick = { prepareDefault(reciter) }) {
                            Text("استكمال", color = BrandPalette.GradientEnd)
                        }
                    }
                } else {
                    TextButton(
                        onClick = { prepareDefault(reciter) },
                        enabled = preparingId == null && activeDownloadId == null
                    ) { Text("تنزيل", color = BrandPalette.GradientEnd) }
                }
            }
            if (activeDownloadId == reciter.id) {
                val p = progress
                LinearProgressIndicator(
                    progress = {
                        when {
                            p == null -> 0f
                            p.totalBytes > 0L -> (p.downloadedBytes.toFloat() / p.totalBytes).coerceIn(0f, 1f)
                            p.totalTracks > 0 -> p.completedTracks.toFloat() / p.totalTracks
                            else -> 0f
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    color = BrandPalette.GradientEnd,
                    trackColor = BrandPalette.Divider
                )
                Text(
                    p?.let {
                        if (it.totalBytes > 0L) {
                            val doneMb = it.downloadedBytes / (1024.0 * 1024.0)
                            val totalMb = it.totalBytes / (1024.0 * 1024.0)
                            String.format(Locale.US, "السورة %d • %.1f / %.1f MB", it.currentSurah, doneMb, totalMb)
                        } else "السورة ${it.currentSurah} • ${it.completedTracks}/${it.totalTracks}"
                    } ?: "جارٍ الاتصال بمكتبة التلاوات…",
                    color = BrandPalette.Muted,
                    fontSize = 11.sp
                )
            }
        }

        Button(
            onClick = { showSearchDialog = true; errorMessage = null },
            enabled = preparingId == null && activeDownloadId == null,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = BrandPalette.SelectedSurface,
                contentColor = BrandPalette.GradientEnd
            )
        ) { Text("اكتشاف قراء إضافيين") }

        if (errorMessage != null) {
            Text(errorMessage.orEmpty(), color = BrandPalette.GradientEnd, fontSize = 12.sp)
        }
        if (activeDownloadId != null) {
            TextButton(onClick = { downloadJob?.cancel() }, modifier = Modifier.fillMaxWidth()) {
                Text("إلغاء التنزيل", color = BrandPalette.GradientEnd)
            }
        }
    }

    pendingPackage?.let { pack ->
        val mb = pack.totalBytes / (1024.0 * 1024.0)
        AlertDialog(
            onDismissRequest = { pendingPackage = null },
            title = { Text("تنزيل تلاوات ${pack.name}") },
            text = {
                Text(
                    "سيتم تنزيل ${pack.tracks.size} سورة وحفظها داخل مساحة إنشراح الخاصة. الحجم التقديري: " +
                        (if (pack.totalBytes > 0L) String.format(Locale.US, "%.1f MB", mb) else "غير محدد") +
                        ". لا يحتاج الحفظ داخل مساحة التطبيق إلى إذن تخزين عام. بعد اكتمال التنزيل لن تحتاج إلى الإنترنت للاستماع؛ لا يوجد بث صوتي.",
                    color = BrandPalette.SoftWhite,
                    fontSize = 13.sp,
                    lineHeight = 22.sp
                )
            },
            confirmButton = {
                TextButton(onClick = { startDownload(pack) }) { Text("ابدأ التنزيل", color = BrandPalette.GradientEnd) }
            },
            dismissButton = {
                TextButton(onClick = { pendingPackage = null }) { Text("لاحقاً", color = BrandPalette.Muted) }
            },
            containerColor = BrandPalette.Black,
            titleContentColor = BrandPalette.White
        )
    }

    if (showSearchDialog) {
        AlertDialog(
            onDismissRequest = { showSearchDialog = false },
            title = { Text("اكتشاف قارئ") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("يُستخدم الإنترنت هنا فقط للبحث عن قارئ اختاره المستخدم. لن يتم تشغيل الصوت عبر الإنترنت.", color = BrandPalette.Muted, fontSize = 12.sp)
                    OutlinedTextField(
                        value = searchText,
                        onValueChange = { searchText = it },
                        singleLine = true,
                        label = { Text("اسم القارئ") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    TextButton(
                        onClick = {
                            if (searchText.isNotBlank()) scope.launch {
                                isSearching = true
                                runCatching { repository.searchReciters(searchText) }
                                    .onSuccess { searchResults = it.take(15) }
                                    .onFailure { errorMessage = it.localizedMessage ?: "تعذّر البحث." }
                                isSearching = false
                            }
                        },
                        enabled = searchText.isNotBlank() && !isSearching
                    ) { Text(if (isSearching) "جارٍ البحث…" else "بحث", color = BrandPalette.GradientEnd) }
                    searchResults.forEach { candidate ->
                        TextButton(onClick = { prepareCandidate(candidate) }, modifier = Modifier.fillMaxWidth()) {
                            Text(candidate.name, color = BrandPalette.SoftWhite)
                        }
                    }
                    if (searchResults.isEmpty() && !isSearching) MutedNote("اكتب اسم القارئ ثم اضغط بحث.")
                }
            },
            confirmButton = { TextButton(onClick = { showSearchDialog = false }) { Text("إغلاق", color = BrandPalette.Muted) } },
            containerColor = BrandPalette.Black,
            titleContentColor = BrandPalette.White
        )
    }
}
