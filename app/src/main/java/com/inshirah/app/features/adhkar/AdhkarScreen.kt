package com.inshirah.app.features.adhkar

import androidx.compose.animation.togetherWith
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.runtime.DisposableEffect
import com.inshirah.app.core.designsystem.AppSounds
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inshirah.app.core.designsystem.AccentLabel
import com.inshirah.app.core.designsystem.BrandPalette
import com.inshirah.app.core.designsystem.DarkCard
import com.inshirah.app.core.designsystem.GradientActionButton
import com.inshirah.app.core.designsystem.MutedNote
import com.inshirah.app.core.designsystem.ScreenHeading
import com.inshirah.app.core.designsystem.ScreenPage
import com.inshirah.app.core.designsystem.SectionTitle
import com.inshirah.app.data.content.AdhkarData
import com.inshirah.app.data.content.Zikr
import com.inshirah.app.data.local.TasbihCounterEntity
import com.inshirah.app.data.repository.AdhkarFavoritesRepository
import com.inshirah.app.data.repository.AdhkarProgressRepository
import com.inshirah.app.data.repository.TasbihCounterRepository
import com.inshirah.app.domain.search.SmartSearch
import com.inshirah.app.domain.tasbih.TasbihCounterRules
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val FAVORITES_CATEGORY = "المفضلة"
private const val ADHKAR_TAB = "الأذكار"
private const val TASBIH_TAB = "التسبيح"

@Composable
fun AdhkarScreen(modifier: Modifier = Modifier, favoritesOnly: Boolean = false) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val sounds = remember(context) { AppSounds(context.applicationContext) }
    DisposableEffect(sounds) { onDispose { sounds.release() } }
    val progressRepository = remember(context) { AdhkarProgressRepository(context) }
    val favoritesRepository = remember(context) { AdhkarFavoritesRepository(context) }
    val tasbihRepository = remember(context) { TasbihCounterRepository(context) }

    var selectedTab by rememberSaveable { mutableStateOf(ADHKAR_TAB) }
    var selectedCategory by rememberSaveable { mutableStateOf(if (favoritesOnly) FAVORITES_CATEGORY else AdhkarData.categoryFor(java.time.LocalTime.now().hour)) }
    var query by rememberSaveable { mutableStateOf("") }
    var today by remember { mutableStateOf(LocalDate.now().toString()) }
    var storageError by remember { mutableStateOf(false) }
    var sourceError by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            val updatedDay = LocalDate.now().toString()
            if (updatedDay != today) today = updatedDay
        }
    }

    LaunchedEffect(Unit) {
        runCatching { tasbihRepository.ensureDefaults() }
            .onFailure { storageError = true }
    }

    val counts by progressRepository.observe(today).collectAsState(initial = emptyMap())
    val favoriteIds by favoritesRepository.observeIds().collectAsState(initial = emptySet())
    val counters by tasbihRepository.observe().collectAsState(initial = emptyList())
    val historyFrom = remember(today) { LocalDate.parse(today).minusDays(6).toString() }
    val history by progressRepository.observeHistory(historyFrom).collectAsState(initial = emptyList())

    ScreenPage(modifier.verticalScroll(rememberScrollState())) {
        if (favoritesOnly) {
            ScreenHeading("المفضلة", "أذكارك المحفوظة")
        } else {
            ScreenHeading("الأذكار والتسبيح", "اضغط على البطاقة للعدّ؛ المكتمل ينتقل إلى الأسفل")
        }

        if (!favoritesOnly) Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedTab == ADHKAR_TAB,
                onClick = { selectedTab = ADHKAR_TAB },
                label = { Text(ADHKAR_TAB) },
                colors = tabChipColors()
            )
            FilterChip(
                selected = selectedTab == TASBIH_TAB,
                onClick = { selectedTab = TASBIH_TAB },
                label = { Text(TASBIH_TAB) },
                colors = tabChipColors()
            )
        }

        AnimatedContent(targetState = selectedTab, label = "adhkar-tabs") { tab ->
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            when (tab) {
                ADHKAR_TAB -> AdhkarContent(
                    selectedCategory = selectedCategory,
                    onCategorySelected = { selectedCategory = it },
                    query = query,
                    onQueryChanged = { query = it },
                    counts = counts,
                    favoriteIds = favoriteIds,
                    history = history,
                    onIncrement = { zikr ->
                        scope.launch {
                            runCatching {
                                progressRepository.increment(today, zikr.id, zikr.count)
                            }.onSuccess {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                if ((counts[zikr.id] ?: 0) + 1 == zikr.count) sounds.done() else sounds.tick()
                            }.onFailure { storageError = true }
                        }
                    },
                    onReset = { zikrIds ->
                        scope.launch {
                            runCatching { progressRepository.reset(today, zikrIds) }
                                .onFailure { storageError = true }
                        }
                    },
                    onToggleFavorite = { zikrId ->
                        scope.launch {
                            runCatching { favoritesRepository.toggle(zikrId) }
                                .onFailure { storageError = true }
                        }
                    },
                    onOpenSource = { url ->
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        }.onFailure { sourceError = true }
                    }
                )
                else -> TasbihContent(
                    counters = counters,
                    onIncrement = { id ->
                        scope.launch {
                            runCatching { tasbihRepository.increment(id) }
                                .onSuccess {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    val c = counters.firstOrNull { it.id == id }
                                    if (c != null && c.currentCount + 1 == c.targetCount) sounds.done() else sounds.tick()
                                }
                                .onFailure { storageError = true }
                        }
                    },
                    onDecrement = { id ->
                        scope.launch {
                            runCatching { tasbihRepository.decrement(id) }
                                .onFailure { storageError = true }
                        }
                    },
                    onReset = { id ->
                        scope.launch {
                            runCatching { tasbihRepository.reset(id) }
                                .onFailure { storageError = true }
                        }
                    },
                    onCreate = { title, target ->
                        scope.launch {
                            runCatching { tasbihRepository.create(title, target) }
                                .onFailure { storageError = true }
                        }
                    },
                    onUpdate = { id, title, target ->
                        scope.launch {
                            runCatching { tasbihRepository.update(id, title, target) }
                                .onFailure { storageError = true }
                        }
                    },
                    onDelete = { id ->
                        scope.launch {
                            runCatching { tasbihRepository.deleteCustom(id) }
                                .onFailure { storageError = true }
                        }
                    }
                )
            }
            }
        }

        if (storageError) {
            MutedNote("تعذّر حفظ بعض التغييرات. بياناتك السابقة لم تُحذف؛ تحقق من مساحة التخزين ثم حاول مجدداً.")
        }
        if (sourceError) {
            MutedNote("تعذّر فتح صفحة المرجع. يمكنك البحث عن اسم الكتاب ورقم الحديث الظاهرين أسفل الذكر.")
        }
    }
}

@Composable
private fun AdhkarContent(
    selectedCategory: String,
    onCategorySelected: (String) -> Unit,
    query: String,
    onQueryChanged: (String) -> Unit,
    counts: Map<Int, Int>,
    favoriteIds: Set<Int>,
    history: List<com.inshirah.app.data.repository.AdhkarDaySummary>,
    onIncrement: (Zikr) -> Unit,
    onReset: (List<Int>) -> Unit,
    onToggleFavorite: (Int) -> Unit,
    onOpenSource: (String) -> Unit
) {
    val normalizedTokens = remember(query) {
        SmartSearch.norm(query).trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    }
    val visibleAdhkar = AdhkarData.adhkar.filter { zikr ->
        val categoryMatches = when (selectedCategory) {
            FAVORITES_CATEGORY -> zikr.id in favoriteIds
            else -> zikr.category == selectedCategory
        }
        val searchable = SmartSearch.norm("${zikr.text} ${zikr.tags} ${zikr.category} ${zikr.source}")
        categoryMatches && normalizedTokens.all { it in searchable }
    }
    val done = visibleAdhkar.count { (counts[it.id] ?: 0) >= it.count }
    val progress by animateFloatAsState(
        done.toFloat() / visibleAdhkar.size.coerceAtLeast(1),
        tween(500),
        label = "adhkar-progress"
    )

    OutlinedTextField(
        value = query,
        onValueChange = onQueryChanged,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        label = { Text("ابحث في الأذكار") },
        placeholder = { Text("مثلاً: استغفار، نوم، صباح") },
        colors = searchFieldColors()
    )

    if (selectedCategory != FAVORITES_CATEGORY) Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AdhkarData.categories.forEach { category ->
            FilterChip(
                selected = selectedCategory == category,
                onClick = { onCategorySelected(category) },
                label = { Text(category) },
                colors = tabChipColors()
            )
        }
    }

    AccentLabel(if (selectedCategory == FAVORITES_CATEGORY) "أذكارك المفضلة" else "ورد $selectedCategory")
    LinearProgressIndicator(
        progress = { progress },
        modifier = Modifier.fillMaxWidth(),
        color = BrandPalette.GradientEnd,
        trackColor = BrandPalette.Black
    )
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("المكتمل: $done / ${visibleAdhkar.size}", color = BrandPalette.White, fontSize = 13.sp)
        TextButton(onClick = { onReset(visibleAdhkar.map { it.id }) }, enabled = visibleAdhkar.isNotEmpty()) {
            Text("إعادة عدادات القسم", color = BrandPalette.GradientEnd)
        }
    }

    if (visibleAdhkar.isEmpty()) {
        DarkCard {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text(
                    if (selectedCategory == FAVORITES_CATEGORY) "لم تضف أذكاراً إلى المفضلة بعد" else "لا توجد نتائج مطابقة",
                    color = BrandPalette.White,
                    fontWeight = FontWeight.SemiBold
                )
                MutedNote("يمكنك حفظ أي ذكر بالضغط على نجمة المفضلة في بطاقته.")
            }
        }
    }

    visibleAdhkar.sortedBy { (counts[it.id] ?: 0) >= it.count }.forEachIndexed { index, zikr -> key(zikr.id) {
        val completed = (counts[zikr.id] ?: 0).coerceIn(0, zikr.count)
        val remaining = (zikr.count - completed).coerceAtLeast(0)
        DarkCard(
            modifier = Modifier.animateContentSize(),
            delayMs = index.coerceAtMost(5) * 45,
            onClick = if (remaining > 0) ({ onIncrement(zikr) }) else null
        ) {
            Column(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(zikr.category, color = BrandPalette.Muted, fontSize = 12.sp)
                    TextButton(onClick = { onToggleFavorite(zikr.id) }) {
                        Text(
                            if (zikr.id in favoriteIds) "★ محفوظ" else "☆ المفضلة",
                            color = BrandPalette.GradientEnd,
                            fontSize = 12.sp
                        )
                    }
                }
                Text(
                    zikr.text,
                    color = BrandPalette.White,
                    fontSize = 19.sp,
                    lineHeight = 34.sp
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            if (remaining == 0) "اكتمل الذكر ✓" else "المتبقي: $remaining من ${zikr.count}",
                            color = BrandPalette.GradientEnd,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text("${completed} / ${zikr.count}", color = BrandPalette.Muted, fontSize = 12.sp)
                    }
                    Box(contentAlignment = Alignment.Center) {
                        val ring by animateFloatAsState(
                            completed.toFloat() / zikr.count.coerceAtLeast(1),
                            tween(300),
                            label = "zikr-ring-${zikr.id}"
                        )
                        CircularProgressIndicator(
                            progress = { ring },
                            modifier = Modifier.size(46.dp),
                            color = BrandPalette.GradientEnd,
                            trackColor = BrandPalette.SelectedSurface
                        )
                        Text(if (remaining == 0) "✓" else "$remaining", color = BrandPalette.White, fontSize = 13.sp)
                    }
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { onOpenSource(zikr.sourceUrl ?: "") }, enabled = zikr.sourceUrl != null) {
                        Text("المصدر", color = BrandPalette.GradientEnd, fontSize = 12.sp)
                    }
                    GradientActionButton(
                        text = if (remaining == 0) "اكتمل" else "تسبيح +1",
                        onClick = { onIncrement(zikr) },
                        enabled = remaining > 0
                    )
                }
                Text(zikr.source, color = BrandPalette.Muted, fontSize = 11.sp, lineHeight = 17.sp)
            }
        }
    }

    }

    if (selectedCategory != FAVORITES_CATEGORY) DarkCard {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionTitle("سجل وردك", "آخر 7 أيام")
            if (history.isEmpty()) {
                MutedNote("سيظهر هنا نشاط الأذكار في الأيام السابقة. لا نحذف سجل الأيام عند بدء يوم جديد.")
            } else {
                history.take(7).forEach { day ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(formatDay(day.dayKey), color = BrandPalette.White, fontSize = 13.sp)
                        Text(
                            "${day.totalRepeats} تكرار • ${day.completedItems} أذكار مكتملة",
                            color = BrandPalette.GradientEnd,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
    MutedNote("يظهر مع كل ذكر مصدره. «العدد للتنظيم» يعني أنه ليس عدداً تعبدياً ملزماً.")
}

@Composable
private fun TasbihContent(
    counters: List<TasbihCounterEntity>,
    onIncrement: (Long) -> Unit,
    onDecrement: (Long) -> Unit,
    onReset: (Long) -> Unit,
    onCreate: (String, Int) -> Unit,
    onUpdate: (Long, String, Int) -> Unit,
    onDelete: (Long) -> Unit
) {
    var showEditor by rememberSaveable { mutableStateOf(false) }
    var editorMode by rememberSaveable { mutableStateOf("create") }
    var editorId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editorTitle by rememberSaveable { mutableStateOf("") }
    var editorTarget by rememberSaveable { mutableStateOf("33") }
    var editorError by rememberSaveable { mutableStateOf("") }
    var pendingDeleteId by rememberSaveable { mutableStateOf<Long?>(null) }

    AccentLabel("عدادات التسبيح")
    MutedNote("الهدف يساعدك على تنظيم وردك ويمكن تغييره كما تشاء؛ ليس تحديداً لعدد تعبدي لازم.")
    GradientActionButton(
        text = "إضافة عدّاد مخصص +",
        onClick = {
            editorMode = "create"
            editorId = null
            editorTitle = ""
            editorTarget = "33"
            editorError = ""
            showEditor = true
        },
        modifier = Modifier.fillMaxWidth()
    )

    if (counters.isEmpty()) {
        DarkCard {
            Text("جارٍ تجهيز العدّادات…", modifier = Modifier.padding(16.dp), color = BrandPalette.White)
        }
    }

    counters.forEachIndexed { index, counter ->
        TasbihCounterCard(
            counter = counter,
            delayMs = index.coerceAtMost(5) * 40,
            onIncrement = { onIncrement(counter.id) },
            onDecrement = { onDecrement(counter.id) },
            onReset = { onReset(counter.id) },
            onEdit = {
                editorMode = "edit"
                editorId = counter.id
                editorTitle = counter.title
                editorTarget = counter.targetCount.toString()
                editorError = ""
                showEditor = true
            },
            onDelete = { pendingDeleteId = counter.id }
        )
    }

    if (showEditor) {
        AlertDialog(
            onDismissRequest = { showEditor = false },
            containerColor = BrandPalette.Black,
            titleContentColor = BrandPalette.White,
            textContentColor = BrandPalette.White,
            title = { Text(if (editorMode == "create") "إنشاء عدّاد" else "تعديل العدّاد") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editorTitle,
                        onValueChange = { editorTitle = it; editorError = "" },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("اسم الذكر") },
                        colors = searchFieldColors()
                    )
                    OutlinedTextField(
                        value = editorTarget,
                        onValueChange = { editorTarget = it; editorError = "" },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        label = { Text("الهدف") },
                        colors = searchFieldColors()
                    )
                    if (editorError.isNotBlank()) Text(editorError, color = BrandPalette.GradientEnd, fontSize = 12.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val normalizedTitle = TasbihCounterRules.normalizeTitle(editorTitle)
                    val target = TasbihCounterRules.parseTarget(editorTarget)
                    when {
                        normalizedTitle == null -> editorError = "اكتب اسماً من حرفين إلى 60 حرفاً."
                        target == null -> editorError = "أدخل هدفاً بين 1 و${TasbihCounterRules.MAX_TARGET}."
                        editorMode == "create" -> {
                            onCreate(normalizedTitle, target)
                            showEditor = false
                        }
                        editorId != null -> {
                            onUpdate(editorId!!, normalizedTitle, target)
                            showEditor = false
                        }
                    }
                }) { Text("حفظ", color = BrandPalette.GradientEnd) }
            },
            dismissButton = {
                TextButton(onClick = { showEditor = false }) { Text("إلغاء", color = BrandPalette.Muted) }
            }
        )
    }

    if (pendingDeleteId != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            containerColor = BrandPalette.Black,
            titleContentColor = BrandPalette.White,
            textContentColor = BrandPalette.White,
            title = { Text("حذف العدّاد؟") },
            text = { Text("سيُحذف هذا العدّاد المخصص وسجله من هذا الجهاز.") },
            confirmButton = {
                TextButton(onClick = {
                    pendingDeleteId?.let(onDelete)
                    pendingDeleteId = null
                }) { Text("حذف", color = BrandPalette.GradientEnd) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteId = null }) { Text("إلغاء", color = BrandPalette.Muted) }
            }
        )
    }
}

@Composable
private fun TasbihCounterCard(
    counter: TasbihCounterEntity,
    delayMs: Int,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onReset: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val progress by animateFloatAsState(
        TasbihCounterRules.progress(counter.currentCount, counter.targetCount),
        tween(300),
        label = "tasbih-progress-${counter.id}"
    )
    DarkCard(modifier = Modifier.animateContentSize(), delayMs = delayMs) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(counter.title, color = BrandPalette.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                TextButton(onClick = onEdit) {
                    Text("تعديل", color = BrandPalette.GradientEnd, fontSize = 12.sp)
                }
            }
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                AnimatedContent(
                    targetState = counter.currentCount,
                    transitionSpec = { (slideInVertically { it / 2 } + fadeIn()) togetherWith (slideOutVertically { -it / 2 } + fadeOut()) },
                    label = "tasbih-count"
                ) { count ->
                    Text(count.toString(), color = BrandPalette.White, fontSize = 48.sp, fontWeight = FontWeight.Bold)
                }
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth(),
                color = BrandPalette.GradientEnd,
                trackColor = BrandPalette.SelectedSurface
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("الهدف: ${counter.targetCount}", color = BrandPalette.Muted, fontSize = 12.sp)
                Text(
                    if (counter.currentCount >= counter.targetCount) "اكتمل الهدف ✓" else "المتبقي: ${counter.targetCount - counter.currentCount}",
                    color = BrandPalette.GradientEnd,
                    fontSize = 12.sp
                )
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDecrement, enabled = counter.currentCount > 0) {
                    Text("−1", color = BrandPalette.White)
                }
                GradientActionButton(
                    text = "+1 تسبيح",
                    onClick = onIncrement,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onReset, enabled = counter.currentCount > 0) {
                    Text("تصفير", color = BrandPalette.Muted)
                }
            }
            if (counter.currentCount >= counter.targetCount) {
                MutedNote("وصلت إلى هدفك. يمكنك مواصلة العد أو تصفير العداد لبدء ورد جديد.")
            }
            if (!counter.isBuiltIn) {
                TextButton(onClick = onDelete) {
                    Text("حذف العداد المخصص", color = BrandPalette.GradientEnd, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun tabChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = BrandPalette.SelectedSurface,
    selectedLabelColor = BrandPalette.GradientEnd,
    labelColor = BrandPalette.White
)

@Composable
private fun searchFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = BrandPalette.White,
    unfocusedTextColor = BrandPalette.White,
    focusedBorderColor = BrandPalette.GradientEnd,
    unfocusedBorderColor = BrandPalette.Muted,
    focusedLabelColor = BrandPalette.GradientEnd,
    unfocusedLabelColor = BrandPalette.Muted,
    cursorColor = BrandPalette.GradientEnd
)

private fun formatDay(dayKey: String): String = runCatching {
    LocalDate.parse(dayKey).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
}.getOrDefault(dayKey)
