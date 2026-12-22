package com.inshirah.app.features.quran

import com.inshirah.app.core.designsystem.appear
import androidx.compose.foundation.clickable
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.withStyle
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.Canvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import com.inshirah.app.core.designsystem.BrandPalette
import com.inshirah.app.core.designsystem.MutedNote
import com.inshirah.app.core.designsystem.ScreenHeading
import com.inshirah.app.data.quran.QuranAssetLoader
import com.inshirah.app.data.quran.audio.QuranAudioRepository
import com.inshirah.app.domain.quran.QuranSearch
import com.inshirah.app.domain.quran.QuranSurah
import com.inshirah.app.domain.quran.QuranVerseMatch
import com.inshirah.app.domain.search.ArabicTextNormalizer
import com.inshirah.app.features.quran.playback.rememberQuranMediaController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext

private const val QURAN_PREFS = "inshirah_quran"
private const val BOOKMARKS_KEY = "bookmarks"
private val MushafPaper = Color(0xFFFFF8E9)
private val MushafInk = Color(0xFF352C22)
private val MushafGold = Color(0xFFB28A55)
private val MushafHighlight = Color(0xFFEAD9A7)

private data class MushafPage(val number: Int, val verses: List<Pair<Int, String>>)

private val MushafReciting = Color(0xFFA0287F)
private val SajdaAyahs = setOf("7:206","13:15","16:50","17:109","19:58","22:18","22:77","25:60","27:26","32:15","38:24","41:38","53:62","84:21","96:19")

private val HizbStarts: List<Pair<Int, Int>> = "1:1 2:75 2:142 2:203 2:253 3:15 3:93 3:171 4:24 4:88 4:148 5:27 5:82 6:36 6:111 7:1 7:88 7:170 8:41 9:34 9:93 10:26 11:6 11:84 12:53 13:19 15:1 16:51 17:1 17:99 18:75 20:1 21:1 22:1 23:1 24:21 25:21 26:111 27:56 28:51 29:46 31:22 33:31 34:24 36:28 37:145 39:32 40:41 41:47 43:24 46:1 48:18 51:31 55:1 58:1 62:1 67:1 72:1 78:1 87:1"
    .split(" ").map { it.substringBefore(':').toInt() to it.substringAfter(':').toInt() }

private fun hizbOf(surah: Int, ayah: Int) = HizbStarts.indexOfLast { it.first < surah || (it.first == surah && it.second <= ayah) } + 1

@UnstableApi
@Composable
fun QuranScreen(
    modifier: Modifier = Modifier,
    bookmarksOnly: Boolean = false,
    onOpenQuranIndex: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(QURAN_PREFS, Context.MODE_PRIVATE) }
    val audioRepository = remember(context) { QuranAudioRepository(context) }
    val mediaController = rememberQuranMediaController()
    var playbackSurahNumber by remember { mutableIntStateOf(0) }
    var playbackReciterId by remember { mutableStateOf("") }
    var playbackAyahNumber by remember { mutableIntStateOf(0) }
    var playbackIsPlaying by remember { mutableStateOf(false) }
    var playbackTimings by remember { mutableStateOf<List<QuranAudioRepository.AyahTiming>>(emptyList()) }

    LaunchedEffect(mediaController) {
        var previousMediaId = ""
        while (true) {
            val controller = mediaController
            val item = controller?.currentMediaItem
            val mediaId = item?.mediaId.orEmpty()
            if (mediaId != previousMediaId) {
                previousMediaId = mediaId
                val parts = mediaId.split(':')
                playbackReciterId = parts.getOrNull(0).orEmpty()
                playbackSurahNumber = parts.getOrNull(1)?.toIntOrNull() ?: 0
                playbackTimings = if (playbackReciterId.isNotBlank() && playbackSurahNumber in 1..114) {
                    withContext(Dispatchers.IO) { audioRepository.readAyahTimings(playbackReciterId, playbackSurahNumber) }
                } else emptyList()
                playbackAyahNumber = 0
            }
            playbackIsPlaying = controller?.isPlaying == true
            val position = controller?.currentPosition ?: 0L
            playbackAyahNumber = playbackTimings.lastOrNull { position >= it.startMs && position < it.endMs }?.ayah ?: 0
            delay(250)
        }
    }

    var reloadToken by remember { mutableIntStateOf(0) }
    val loadResult by produceState<Result<List<QuranSurah>>?>(initialValue = null, context, reloadToken) {
        value = withContext(Dispatchers.IO) { runCatching { QuranAssetLoader.load(context) } }
    }
    var openSurahNumber by rememberSaveable { mutableIntStateOf(0) }
    var pendingAyahIndex by rememberSaveable { mutableIntStateOf(-1) }
    var query by rememberSaveable { mutableStateOf("") }
    var showingBookmarks by rememberSaveable { mutableStateOf(bookmarksOnly) }
    var bookmarks by remember { mutableStateOf(prefs.getStringSet(BOOKMARKS_KEY, emptySet()).orEmpty().toSet()) }
    var fontSize by rememberSaveable { mutableIntStateOf(prefs.getInt("font_size", 25).coerceIn(20, 36)) }

    LaunchedEffect(playbackSurahNumber, playbackAyahNumber, playbackIsPlaying) {
        if (playbackIsPlaying && playbackSurahNumber in 1..QuranAssetLoader.EXPECTED_SURAH_COUNT) {
            // Follow the active local playlist across surah boundaries, even when timing data is absent.
            if (openSurahNumber != playbackSurahNumber) {
                openSurahNumber = playbackSurahNumber
                pendingAyahIndex = (playbackAyahNumber - 1).coerceAtLeast(0)
            } else if (playbackAyahNumber > 0) {
                pendingAyahIndex = playbackAyahNumber - 1
            }
        }
    }

    BackHandler(enabled = openSurahNumber != 0) { openSurahNumber = 0; pendingAyahIndex = -1 }

    val surahs = loadResult?.getOrNull()
    if (loadResult == null) {
        Column(modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("جارٍ تجهيز المصحف…", color = BrandPalette.White, fontSize = 18.sp)
        }
        return
    }
    if (surahs == null) {
        Column(modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ScreenHeading("تعذر فتح المصحف", "لم يتم العثور على ملف النص القرآني أو تعذر التحقق من سلامته.")
            MutedNote("يُضمّن نص القرآن ومواضع صفحاته محلياً ليعملا دون اتصال. عند بناء المشروع شغّل scripts/fetch_quran.py ثم scripts/verify_quran_asset.py.")
            TextButton(onClick = { reloadToken++ }) {
                Text("إعادة المحاولة", color = BrandPalette.GradientEnd)
            }
        }
        return
    }

    // 0 = index, -1 = saved verses, otherwise the open surah. The index keeps its scroll position.
    val indexState = rememberLazyListState()
    val target = when {
        openSurahNumber in 1..surahs.size -> openSurahNumber
        bookmarksOnly || showingBookmarks -> -1
        else -> 0
    }
    AnimatedContent(
        targetState = target,
        transitionSpec = {
            val motion = tween<IntOffset>(280, easing = FastOutSlowInEasing)
            val enter = if (initialState > 0 && targetState > 0) {
                // Right-to-left reading: the next surah arrives from the left.
                slideInHorizontally(motion) { if (targetState > initialState) -it / 4 else it / 4 }
            } else if (targetState != 0) slideInVertically(motion) { it / 10 }
            else slideInVertically(motion) { -it / 20 }
            (enter + fadeIn(tween(220, 60))) togetherWith fadeOut(tween(120))
        },
        label = "quran-screen"
    ) { screen ->
    val activeSurah = surahs.getOrNull(screen - 1)
    if (activeSurah != null) {
        QuranReader(
            modifier = modifier.appear(),
            surah = activeSurah,
            allSurahs = surahs,
            prefs = prefs,
            bookmarks = bookmarks,
            fontSize = fontSize,
            mediaController = mediaController,
            playbackSurahNumber = playbackSurahNumber,
            playbackReciterId = playbackReciterId,
            playbackAyahNumber = playbackAyahNumber,
            playbackIsPlaying = playbackIsPlaying,
            onFontSizeChange = { size ->
                fontSize = size.coerceIn(20, 36)
                prefs.edit().putInt("font_size", fontSize).apply()
            },
            onToggleBookmark = { verse -> bookmarks = toggleBookmark(prefs, bookmarks, verse.bookmarkKey) },
            onPreviousSurah = { number ->
                if (number > 1) {
                    openSurahNumber = number - 1
                    pendingAyahIndex = 0
                }
            },
            onNextSurah = { number ->
                if (number < QuranAssetLoader.EXPECTED_SURAH_COUNT) {
                    openSurahNumber = number + 1
                    pendingAyahIndex = 0
                }
            },
            startAyahIndex = pendingAyahIndex.takeIf { it >= 0 }
                ?: if (prefs.getInt("surah", 0) == activeSurah.number) prefs.getInt("ayah", 0) else 0
        )
    } else if (screen < 0) {
        QuranBookmarks(
            modifier = modifier,
            surahs = surahs,
            bookmarks = bookmarks,
            onOpen = { match ->
                pendingAyahIndex = match.ayahNumber - 1
                openSurahNumber = match.surahNumber
            },
            onRemove = { key -> bookmarks = toggleBookmark(prefs, bookmarks, key) },
            onOpenIndex = {
                if (bookmarksOnly && onOpenQuranIndex != null) onOpenQuranIndex()
                else showingBookmarks = false
            }
        )
    } else {
        QuranIndex(
            modifier = modifier.appear(),
            listState = indexState,
            surahs = surahs,
            prefs = prefs,
            bookmarks = bookmarks,
            query = query,
            onQueryChange = { query = it },
            onOpenSurah = { number -> pendingAyahIndex = 0; openSurahNumber = number },
            onContinueReading = { number -> pendingAyahIndex = -1; openSurahNumber = number },
            onOpenVerse = { match -> pendingAyahIndex = match.ayahNumber - 1; openSurahNumber = match.surahNumber },
            onOpenBookmarks = { showingBookmarks = true },
            onOpenAyah = { surah, ayah -> pendingAyahIndex = ayah - 1; openSurahNumber = surah }
        )
    }
    }
}

@Composable
private fun QuranIndex(
    modifier: Modifier,
    listState: androidx.compose.foundation.lazy.LazyListState,
    surahs: List<QuranSurah>,
    prefs: android.content.SharedPreferences,
    bookmarks: Set<String>,
    query: String,
    onQueryChange: (String) -> Unit,
    onOpenSurah: (Int) -> Unit,
    onContinueReading: (Int) -> Unit,
    onOpenVerse: (QuranVerseMatch) -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenAyah: (Int, Int) -> Unit
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val context = LocalContext.current
    val lastSurahNumber = prefs.getInt("surah", 0)
    val lastSurah = surahs.getOrNull(lastSurahNumber - 1)
    val normalized = ArabicTextNormalizer.normalize(query)
    val numericSurah = normalized.toIntOrNull()?.takeIf { it in 1..114 }
    val matchingSurahs = remember(surahs, normalized) {
        if (normalized.isBlank()) emptyList()
        else surahs.filter { surah ->
            val name = ArabicTextNormalizer.normalize(surah.name)
            (numericSurah == surah.number) || name.contains(normalized)
        }
    }
    val verseMatches by produceState<List<QuranVerseMatch>>(emptyList(), surahs, query) {
        if (query.isBlank()) value = emptyList()
        else {
            delay(180)
            value = withContext(Dispatchers.Default) { QuranSearch.search(surahs, query, limit = 80) }
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ScreenHeading("القرآن الكريم", "مصحف محلي كامل • قراءة واستماع دون اتصال") }
        item { QuranAudioLibrary() }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                label = { Text("ابحث باسم السورة أو داخل الآيات") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp)
            )
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = onOpenBookmarks) {
                    Text("الآيات المحفوظة (${bookmarks.size})", color = BrandPalette.GradientEnd)
                }
            }
        }
        if (lastSurah != null && query.isBlank()) {
            item {
                Button(
                    onClick = { onContinueReading(lastSurah.number) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandPalette.SelectedSurface, contentColor = BrandPalette.GradientEnd)
                ) {
                    Text("تابع القراءة: ${lastSurah.name} • الآية ${prefs.getInt("ayah", 0) + 1}")
                }
            }
        }
        if (query.isNotBlank()) {
            if (matchingSurahs.isNotEmpty()) {
                item { Text("السور المطابقة", color = BrandPalette.GradientEnd, fontWeight = FontWeight.Bold) }
                items(matchingSurahs, key = { "surah-${it.number}" }) { surah -> SurahRow(surah, onClick = { onOpenSurah(surah.number) }) }
            }
            if (verseMatches.isNotEmpty()) {
                item { Text("نتائج البحث في الآيات", color = BrandPalette.GradientEnd, fontWeight = FontWeight.Bold) }
                items(verseMatches, key = { it.bookmarkKey }) { match -> VerseSearchRow(match, onClick = { onOpenVerse(match) }) }
            }
            if (matchingSurahs.isEmpty() && verseMatches.isEmpty()) item { MutedNote("لم نعثر على نتائج. جرّب اسماً أو عبارة أقصر من الآية.") }
        } else {
            item {
                TabRow(selectedTabIndex = tab, containerColor = Color.Transparent, contentColor = BrandPalette.GradientEnd) {
                    listOf("السور", "الأجزاء", "الأحزاب").forEachIndexed { i, title ->
                        Tab(selected = tab == i, onClick = { tab = i }, text = { Text(title) })
                    }
                }
            }
            if (tab == 0) {
                items(surahs, key = { "index-${it.number}" }) { surah -> SurahRow(surah, onClick = { onOpenSurah(surah.number) }) }
            } else {
                val step = if (tab == 1) 2 else 1
                items(60 / step, key = { "part-$tab-$it" }) { i ->
                    val (surah, ayah) = HizbStarts[i * step]
                    Column(
                        Modifier.fillMaxWidth()
                            .background(BrandPalette.SelectedSurface, RoundedCornerShape(16.dp))
                            .clickable { onOpenAyah(surah, ayah) }
                            .padding(16.dp)
                    ) {
                        Text("${if (tab == 1) "الجزء" else "الحزب"} ${toArabicDigits(i + 1)}", color = BrandPalette.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        Text("سورة ${surahs[surah - 1].name} • الآية ${toArabicDigits(ayah)}", color = BrandPalette.Muted, fontSize = 12.sp)
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                MutedNote("نص القرآن من مشروع Tanzil، محفوظ كما ورد دون تعديل، وفق شروط الاستخدام وCC BY 3.0.")
                TextButton(onClick = { openTanzilSource(context) }) {
                    Text("المصدر وشروط الاستخدام: Tanzil.net ↗", color = BrandPalette.GradientEnd, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun SurahRow(surah: QuranSurah, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, label = "surah-press")
    Row(
        Modifier.fillMaxWidth()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .background(BrandPalette.Black, RoundedCornerShape(18.dp))
            .border(1.dp, MushafGold.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            .combinedClickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            toArabicDigits(surah.number),
            color = MushafGold,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.size(38.dp).background(BrandPalette.SelectedSurface, CircleShape).padding(top = 8.dp),
            textAlign = TextAlign.Center
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("سورة ${surah.name}", color = BrandPalette.White, fontSize = 20.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold)
            val place = if (surah.makki) "مكية" else "مدنية"
            Text("$place، آياتها ${toArabicDigits(surah.ayahs.size)}، الجزء ${toArabicDigits(surah.juz.firstOrNull() ?: 1)}", color = BrandPalette.Muted, fontSize = 12.sp)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(toArabicDigits(surah.pageNumbers.firstOrNull() ?: 1), color = MushafGold, fontSize = 16.sp)
            Text("صفحة", color = BrandPalette.Muted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun VerseSearchRow(match: QuranVerseMatch, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(BrandPalette.Black, RoundedCornerShape(14.dp))
            .clickableCompat(onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(match.text, color = BrandPalette.White, fontFamily = FontFamily.Serif, fontSize = 19.sp, lineHeight = 34.sp, textAlign = TextAlign.Center)
        Text(match.reference, color = BrandPalette.GradientEnd, fontSize = 12.sp)
    }
}

@Composable
private fun QuranBookmarks(
    modifier: Modifier,
    surahs: List<QuranSurah>,
    bookmarks: Set<String>,
    onOpen: (QuranVerseMatch) -> Unit,
    onRemove: (String) -> Unit,
    onOpenIndex: () -> Unit
) {
    val saved = remember(surahs, bookmarks) {
        bookmarks.mapNotNull { key ->
            val parts = key.split(":")
            val surah = parts.getOrNull(0)?.toIntOrNull()
            val ayah = parts.getOrNull(1)?.toIntOrNull()
            if (surah == null || ayah == null) null else QuranSearch.find(surahs, surah, ayah)
        }.sortedWith(compareBy<QuranVerseMatch> { it.surahNumber }.thenBy { it.ayahNumber })
    }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { ScreenHeading("الآيات المحفوظة", "مواضع قرآنية احتفظت بها للرجوع إليها") }
        item { TextButton(onClick = onOpenIndex) { Text("العودة إلى فهرس القرآن", color = BrandPalette.GradientEnd) } }
        if (saved.isEmpty()) item { MutedNote("لم تحفظ أي آية بعد. افتح سورة واضغط «حفظ الآية» لإضافتها هنا.") }
        items(saved, key = { it.bookmarkKey }) { match ->
            Column(
                Modifier.fillMaxWidth().background(BrandPalette.Black, RoundedCornerShape(16.dp)).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(match.text, color = BrandPalette.White, fontFamily = FontFamily.Serif, fontSize = 21.sp, lineHeight = 38.sp, textAlign = TextAlign.Center)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = { onOpen(match) }) { Text("فتح موضع الآية", color = BrandPalette.GradientEnd) }
                    TextButton(onClick = { onRemove(match.bookmarkKey) }) { Text("إزالة", color = BrandPalette.Muted) }
                }
                Text(match.reference, color = BrandPalette.Muted, fontSize = 11.sp)
            }
        }
    }
}

@UnstableApi
@OptIn(ExperimentalFoundationApi::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun QuranReader(
    modifier: Modifier,
    surah: QuranSurah,
    allSurahs: List<QuranSurah>,
    prefs: android.content.SharedPreferences,
    bookmarks: Set<String>,
    fontSize: Int,
    mediaController: MediaController?,
    playbackSurahNumber: Int,
    playbackReciterId: String,
    playbackAyahNumber: Int,
    playbackIsPlaying: Boolean,
    onFontSizeChange: (Int) -> Unit,
    onToggleBookmark: (QuranVerseMatch) -> Unit,
    onPreviousSurah: (Int) -> Unit,
    onNextSurah: (Int) -> Unit,
    startAyahIndex: Int
) {
    val context = LocalContext.current
    val repository = remember(context) { QuranAudioRepository(context) }
    var downloadedReaders by remember { mutableStateOf(repository.downloadedReciters()) }
    var selectedReaderId by rememberSaveable { mutableStateOf("") }
    var selectedAyahIndex by remember(surah.number) { mutableIntStateOf(startAyahIndex.coerceIn(0, surah.ayahs.lastIndex)) }
    val pages = remember(surah) { buildMushafPages(surah) }
    val assets = LocalContext.current.assets
    val quranFont = remember {
        if (assets.list("fonts")?.contains("quran.ttf") == true) FontFamily(Font("fonts/quran.ttf", assets))
        else FontFamily.Serif
    }
    val initialPage = remember(pages, startAyahIndex) {
        pages.indexOfFirst { page -> page.verses.any { it.first == startAyahIndex } }.coerceAtLeast(0)
    }

    LaunchedEffect(downloadedReaders) {
        if (selectedReaderId.isBlank() || downloadedReaders.none { it.id == selectedReaderId }) {
            selectedReaderId = downloadedReaders.firstOrNull()?.id.orEmpty()
        }
    }

    key(surah.number) {
        val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialPage)
        LaunchedEffect(surah.number) {
            snapshotFlow { listState.firstVisibleItemIndex }
                .distinctUntilChanged()
                .collect { pageIndex ->
                    val ayahIndex = pages.getOrNull(pageIndex)?.verses?.firstOrNull()?.first ?: 0
                    prefs.edit().putInt("surah", surah.number).putInt("ayah", ayahIndex).apply()
                }
        }
        LaunchedEffect(startAyahIndex, playbackAyahNumber, playbackSurahNumber) {
            val targetAyah = when {
                playbackSurahNumber == surah.number && playbackAyahNumber > 0 -> playbackAyahNumber - 1
                startAyahIndex >= 0 -> startAyahIndex
                else -> -1
            }
            if (targetAyah >= 0) {
                val pageIndex = pages.indexOfFirst { page -> page.verses.any { it.first == targetAyah } }
                if (pageIndex >= 0 && listState.layoutInfo.visibleItemsInfo.none { it.index == pageIndex }) listState.animateScrollToItem(pageIndex)
                selectedAyahIndex = targetAyah.coerceIn(0, surah.ayahs.lastIndex)
            }
        }

        Column(modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(surah.name, color = BrandPalette.White, fontSize = 25.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { onPreviousSurah(surah.number) }, enabled = surah.number > 1) {
                    Text("السابق", color = if (surah.number > 1) BrandPalette.GradientEnd else BrandPalette.Muted)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { onFontSizeChange(fontSize - 1) }, enabled = fontSize > 20) { Text("A−", color = BrandPalette.GradientEnd) }
                    TextButton(onClick = { onFontSizeChange(fontSize + 1) }, enabled = fontSize < 36) { Text("A+", color = BrandPalette.GradientEnd) }
                }
                TextButton(onClick = { onNextSurah(surah.number) }, enabled = surah.number < QuranAssetLoader.EXPECTED_SURAH_COUNT) {
                    Text("التالي", color = if (surah.number < QuranAssetLoader.EXPECTED_SURAH_COUNT) BrandPalette.GradientEnd else BrandPalette.Muted)
                }
            }

            QuranPlaybackBar(
                surah = surah,
                allSurahs = allSurahs,
                readers = downloadedReaders,
                selectedReaderId = selectedReaderId,
                onReaderSelected = { selectedReaderId = it },
                controller = mediaController,
                playbackSurahNumber = playbackSurahNumber,
                playbackReciterId = playbackReciterId,
                playbackIsPlaying = playbackIsPlaying,
                repository = repository,
                onReadersChanged = { downloadedReaders = repository.downloadedReciters() }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(pages, key = { "mushaf-page-${it.number}-${surah.number}" }) { page ->
                    val selectedOnPage = page.verses.firstOrNull { it.first == selectedAyahIndex }
                    val selectedVerseNumber = selectedOnPage?.first?.plus(1)
                    val follow = remember { BringIntoViewRequester() }
                    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
                    val starts = remember(page) { mutableMapOf<Int, Int>() }
                    val reciting = if (playbackIsPlaying && playbackSurahNumber == surah.number) playbackAyahNumber - 1 else -1
                    val recitingInk by animateColorAsState(if (page.verses.any { it.first == reciting }) MushafReciting else MushafInk, tween(450), label = "ayah")
                    LaunchedEffect(reciting, layout) {
                        val offset = starts[reciting] ?: return@LaunchedEffect
                        val l = layout ?: return@LaunchedEffect
                        if (offset < l.layoutInput.text.length) {
                            val box = l.getBoundingBox(offset)
                            follow.bringIntoView(box.copy(top = box.top - 150f, bottom = box.bottom + 350f))
                        }
                    }
                    Column(
                        Modifier.fillMaxWidth()
                            .background(MushafPaper, RoundedCornerShape(7.dp))
                            .border(1.5.dp, MushafGold, RoundedCornerShape(16.dp))
                            .padding(5.dp)
                            .border(0.5.dp, MushafGold, RoundedCornerShape(12.dp))
                            .border(2.dp, MushafGold, RoundedCornerShape(7.dp))
                            .padding(8.dp)
                            .border(1.dp, MushafGold.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 12.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("سورة ${surah.name}", color = MushafInk, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Text("الجزء ${toArabicDigits(surah.juz.getOrElse(page.verses.first().first) { 1 })} • الحزب ${toArabicDigits(hizbOf(surah.number, page.verses.first().first + 1))}", color = MushafGold, fontSize = 10.sp)
                        }
                        if (surah.number != 1 && surah.number != 9 && page.verses.firstOrNull()?.first == 0) {
                            Text("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", color = MushafInk, fontSize = fontSize.sp, fontFamily = quranFont, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                        }
                        val flow = buildAnnotatedString {
                            page.verses.forEach { (ayahIndex, _) ->
                                val style = SpanStyle(color = if (reciting == ayahIndex) recitingInk else MushafInk)
                                val hizb = HizbStarts.indexOf(surah.number to ayahIndex + 1) + 1
                                if (hizb > 0) withStyle(SpanStyle(color = MushafGold)) {
                                    val juz = if (hizb % 2 == 1) "الجزء ${toArabicDigits((hizb + 1) / 2)} • " else ""
                                    append("\n۞ ${juz}الحزب ${toArabicDigits(hizb)} ۞\n")
                                }
                                starts[ayahIndex] = length
                                withLink(LinkAnnotation.Clickable("$ayahIndex", TextLinkStyles(style)) { selectedAyahIndex = ayahIndex }) {
                                    append(surah.display[ayahIndex])
                                }
                                append(" \u06DD${toArabicDigits(ayahIndex + 1)} ")
                                if ("${surah.number}:${ayahIndex + 1}" in SajdaAyahs) withStyle(SpanStyle(color = MushafGold)) { append("۩ سجدة ") }
                            }
                        }
                        Text(
                            flow,
                            color = MushafInk,
                            fontSize = fontSize.sp,
                            lineHeight = (fontSize * 2.3f).sp,
                            fontFamily = quranFont,
                            textAlign = TextAlign.Justify,
                            style = TextStyle(textDirection = TextDirection.Rtl),
                            modifier = Modifier.fillMaxWidth().bringIntoViewRequester(follow),
                            onTextLayout = { layout = it }
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("صفحة ${toArabicDigits(page.number)}", color = MushafGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            if (selectedVerseNumber != null) {
                                TextButton(onClick = {
                                    val verse = QuranVerseMatch(surah.number, surah.name, selectedVerseNumber, surah.ayahs[selectedAyahIndex], 0)
                                    onToggleBookmark(verse)
                                }) {
                                    Text(
                                        if ("${surah.number}:${selectedVerseNumber}" in bookmarks) "إزالة الحفظ" else "حفظ الآية ${toArabicDigits(selectedVerseNumber)}",
                                        color = MushafInk,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }
                item {
                    TextButton(onClick = { onNextSurah(surah.number) }, enabled = surah.number < QuranAssetLoader.EXPECTED_SURAH_COUNT, modifier = Modifier.fillMaxWidth()) {
                        Text(if (surah.number < QuranAssetLoader.EXPECTED_SURAH_COUNT) "الانتقال إلى السورة التالية" else "نهاية المصحف", color = BrandPalette.GradientEnd)
                    }
                }
            }
        }
    }
}

@UnstableApi
@Composable
private fun QuranPlaybackBar(
    surah: QuranSurah,
    allSurahs: List<QuranSurah>,
    readers: List<QuranAudioRepository.DownloadedReciter>,
    selectedReaderId: String,
    onReaderSelected: (String) -> Unit,
    controller: MediaController?,
    playbackSurahNumber: Int,
    playbackReciterId: String,
    playbackIsPlaying: Boolean,
    repository: QuranAudioRepository,
    onReadersChanged: () -> Unit
) {
    val localReader = readers.firstOrNull { it.id == selectedReaderId }
    val currentForThisReader = playbackReciterId == selectedReaderId && playbackSurahNumber == surah.number
    val currentIsPlaying = currentForThisReader && playbackIsPlaying
    Column(
        Modifier.fillMaxWidth().background(BrandPalette.Black, RoundedCornerShape(16.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (readers.isEmpty()) {
            MutedNote("استورد ختمة الشيخ الزين من فهرس القرآن لتبدأ الاستماع.")
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("القارئ", color = BrandPalette.Muted, fontSize = 11.sp)
                Text(localReader?.name.orEmpty(), color = BrandPalette.White, fontSize = 13.sp)
            }
            if (readers.size > 1) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    readers.forEach { reader ->
                        TextButton(onClick = { onReaderSelected(reader.id) }) {
                            Text(reader.name, color = if (reader.id == selectedReaderId) BrandPalette.GradientEnd else BrandPalette.Muted, fontSize = 10.sp)
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = {
                        val activeReader = localReader ?: return@Button
                        val available = activeReader.surahs.sorted().mapNotNull { number ->
                            val uri = repository.audioUri(activeReader.id, number) ?: return@mapNotNull null
                            val title = allSurahs.getOrNull(number - 1)?.name ?: "سورة $number"
                            MediaItem.Builder()
                                .setMediaId("${activeReader.id}:$number")
                                .setUri(uri)
                                .setMediaMetadata(
                                    MediaMetadata.Builder().setTitle(title).setArtist(activeReader.name).build()
                                )
                                .build()
                        }
                        val targetIndex = available.indexOfFirst { it.mediaId == "${activeReader.id}:${surah.number}" }
                        if (targetIndex < 0) return@Button
                        if (currentForThisReader && controller != null) {
                            if (controller.isPlaying) controller.pause() else controller.play()
                        } else if (controller != null) {
                            controller.setMediaItems(available, targetIndex, 0L)
                            controller.prepare()
                            controller.play()
                        }
                        onReadersChanged()
                    },
                    enabled = localReader?.surahs?.contains(surah.number) == true && controller != null,
                    colors = ButtonDefaults.buttonColors(containerColor = BrandPalette.SelectedSurface, contentColor = BrandPalette.GradientEnd)
                ) {
                    if (currentIsPlaying) PauseGlyph(BrandPalette.GradientEnd)
                    else Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Text(
                        when {
                            currentIsPlaying -> "إيقاف مؤقت"
                            currentForThisReader -> "استئناف التلاوة"
                            else -> "استمع إلى السورة"
                        },
                        modifier = Modifier.padding(start = 5.dp)
                    )
                }
                if (playbackReciterId.isNotBlank() && controller != null) {
                    TextButton(onClick = { controller.stop(); controller.clearMediaItems() }) {
                        StopGlyph(BrandPalette.Muted)
                        Text("إيقاف", color = BrandPalette.Muted, fontSize = 11.sp)
                    }
                }
            }
            if (localReader?.surahs?.contains(surah.number) == false) {
                MutedNote("تلاوة هذه السورة غير متوفرة.")
            }
        }
    }
}


@Composable
private fun PauseGlyph(tint: Color) {
    Canvas(Modifier.size(18.dp)) {
        val barWidth = size.width * 0.23f
        val barHeight = size.height * 0.72f
        val top = size.height * 0.14f
        drawRoundRect(
            color = tint,
            topLeft = Offset(size.width * 0.18f, top),
            size = Size(barWidth, barHeight),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(barWidth * 0.18f)
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(size.width * 0.59f, top),
            size = Size(barWidth, barHeight),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(barWidth * 0.18f)
        )
    }
}

@Composable
private fun StopGlyph(tint: Color) {
    Canvas(Modifier.size(16.dp)) {
        val side = size.minDimension * 0.62f
        val left = (size.width - side) / 2f
        val top = (size.height - side) / 2f
        drawRoundRect(
            color = tint,
            topLeft = Offset(left, top),
            size = Size(side, side),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(side * 0.08f)
        )
    }
}

private fun buildMushafPages(surah: QuranSurah): List<MushafPage> {
    val grouped = linkedMapOf<Int, MutableList<Pair<Int, String>>>()
    surah.ayahs.forEachIndexed { index, text ->
        val page = surah.pageNumbers.getOrNull(index) ?: (index / 10 + 1)
        grouped.getOrPut(page) { mutableListOf() }.add(index to text)
    }
    return grouped.map { (number, verses) -> MushafPage(number, verses) }
}

private fun toggleBookmark(
    prefs: android.content.SharedPreferences,
    current: Set<String>,
    key: String
): Set<String> {
    val updated = current.toMutableSet().apply { if (!add(key)) remove(key) }.toSet()
    prefs.edit().putStringSet(BOOKMARKS_KEY, updated).apply()
    return updated
}

private fun openTanzilSource(context: Context) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://tanzil.net")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

private fun toArabicDigits(value: Int): String = value.toString().map { char ->
    when (char) {
        '0' -> '٠'; '1' -> '١'; '2' -> '٢'; '3' -> '٣'; '4' -> '٤'
        '5' -> '٥'; '6' -> '٦'; '7' -> '٧'; '8' -> '٨'; '9' -> '٩'
        else -> char
    }
}.joinToString("")

@Composable
private fun Modifier.clickableCompat(onClick: () -> Unit): Modifier = this.then(
    Modifier.combinedClickable(onClick = onClick)
)
