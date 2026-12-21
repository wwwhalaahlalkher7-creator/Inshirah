package com.inshirah.app.features.search

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inshirah.app.core.designsystem.AccentLabel
import com.inshirah.app.core.designsystem.BrandPalette
import com.inshirah.app.core.designsystem.DarkCard
import com.inshirah.app.core.designsystem.MutedNote
import com.inshirah.app.core.designsystem.ScreenHeading
import com.inshirah.app.core.designsystem.ScreenPage
import com.inshirah.app.data.content.Zikr
import com.inshirah.app.data.preferences.PrayerSettings
import com.inshirah.app.data.preferences.SettingsRepository
import com.inshirah.app.data.quran.QuranAssetLoader
import com.inshirah.app.domain.quran.QuranSearch
import com.inshirah.app.domain.quran.QuranSurah
import com.inshirah.app.domain.search.PrayerQuery
import com.inshirah.app.domain.search.PrayerQueryParser
import com.inshirah.app.domain.search.SmartSearch
import com.inshirah.app.domain.schedule.Event
import com.inshirah.app.domain.schedule.Schedule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun formatClock(millis: Long) = SimpleDateFormat("hh:mm a", Locale("ar")).format(Date(millis))

@Composable
fun AssistantScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val settingsRepository = remember(context) { SettingsRepository(context) }
    val settings by settingsRepository.settings.collectAsState(initial = PrayerSettings())
    val quran by produceState<List<QuranSurah>?>(initialValue = null, context) {
        value = withContext(Dispatchers.IO) { runCatching { QuranAssetLoader.load(context) }.getOrNull() }
    }
    var query by rememberSaveable { mutableStateOf("") }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            now = System.currentTimeMillis()
        }
    }
    val prayerQuery = remember(query) { PrayerQueryParser.parse(query) }
    val adhkarResults = remember(query) { SmartSearch.search(query, limit = 5) }
    val quranResults by produceState(initialValue = emptyList<com.inshirah.app.domain.quran.QuranVerseMatch>(), quran, query) {
        if (quran == null || query.isBlank()) {
            value = emptyList()
        } else {
            delay(180)
            value = withContext(Dispatchers.Default) { QuranSearch.search(quran.orEmpty(), query, limit = 5) }
        }
    }
    val prayerResults = remember(settings, prayerQuery, now) {
        when (val request = prayerQuery) {
            PrayerQuery.Next -> listOfNotNull(Schedule.nextPrayer(settings, now))
            PrayerQuery.Timetable -> Schedule.prayerTimetable(settings, now)
            is PrayerQuery.Named -> listOfNotNull(Schedule.nextPrayerNamed(request.prayerName, settings, now))
            null -> emptyList()
        }
    }

    ScreenPage(modifier.verticalScroll(rememberScrollState())) {
        ScreenHeading("اسأل وابحث", "بحث محلي في القرآن والأذكار ومواقيت الصلاة، دون اتصال بالإنترنت")
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("ماذا تبحث عنه؟") },
            placeholder = { Text("مثال: آية الرحمة، ذكر النوم، متى المغرب") },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            trailingIcon = {
                if (query.isNotEmpty()) IconButton(onClick = { query = "" }) {
                    Icon(Icons.Filled.Clear, contentDescription = "مسح")
                }
            }
        )
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("الصلاة القادمة", "ذكر النوم", "آية الرحمة", "أذكار الصباح", "مواقيت الصلاة").forEach { word ->
                SuggestionChip(
                    onClick = { query = word },
                    label = { Text(word) },
                    colors = SuggestionChipDefaults.suggestionChipColors(
                        containerColor = BrandPalette.Black,
                        labelColor = BrandPalette.White
                    )
                )
            }
        }

        if (prayerQuery != null) {
            PrayerAnswer(prayerQuery, prayerResults)
        }

        if (adhkarResults.isNotEmpty()) {
            AccentLabel("أذكار ذات صلة")
            adhkarResults.forEach { zikr -> AdhkarResultCard(zikr) }
        }

        if (quranResults.isNotEmpty()) {
            AccentLabel("آيات من القرآن الكريم")
            quranResults.forEach { match ->
                DarkCard {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(match.text, color = BrandPalette.White, fontSize = 20.sp, lineHeight = 36.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Serif)
                        Text(match.reference, color = BrandPalette.GradientEnd, fontSize = 12.sp)
                    }
                }
            }
        }

        if (query.isNotBlank() && prayerResults.isEmpty() && adhkarResults.isEmpty() && quranResults.isEmpty()) {
            MutedNote(
                if (quran == null && (query.contains("قرآن") || query.contains("آية") || query.contains("ايه")))
                    "تعذر تحميل فهرس القرآن المحلي في هذه النسخة. افتح قسم القرآن للتحقق من توفر النص."
                else "لم أجد نتيجة مناسبة. جرّب عبارة أقصر أو كلمات مثل: نوم، صباح، استغفار، الرحمة."
            )
        }
        MutedNote("يعرض إنشراح نتائج محلية مع مصادرها. هذا القسم ليس نموذج ذكاء اصطناعي ولا يصدر فتاوى أو أحكاماً شرعية.")
    }
}

@Composable
private fun PrayerAnswer(request: PrayerQuery, events: List<Event>) {
    AccentLabel(
        when (request) {
            PrayerQuery.Next -> "الصلاة القادمة"
            PrayerQuery.Timetable -> "مواقيت اليوم"
            is PrayerQuery.Named -> "موعد ${request.prayerName} القادم"
        }
    )
    if (events.isEmpty()) {
        MutedNote("لم تُحسب المواقيت بعد. افتح قسم الصلاة وتأكد من إعداد الموقع.")
        return
    }
    DarkCard {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            events.forEach { event ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(event.name, color = BrandPalette.White, fontSize = 17.sp)
                    Text(formatClock(event.millis), color = BrandPalette.GradientEnd, fontSize = 16.sp)
                }
            }
        }
    }
}

@Composable
private fun AdhkarResultCard(zikr: Zikr) {
    DarkCard {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(zikr.text, color = BrandPalette.White, fontSize = 18.sp, lineHeight = 31.sp)
            Text("${zikr.category} • ${zikr.count} مرة", color = BrandPalette.GradientEnd, fontSize = 12.sp)
            Text(zikr.source, color = BrandPalette.Muted, fontSize = 11.sp, lineHeight = 17.sp)
        }
    }
}
