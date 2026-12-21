package com.inshirah.app.features.search

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.collectAsState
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
import com.inshirah.app.data.preferences.PrayerSettings
import com.inshirah.app.data.preferences.SettingsRepository
import com.inshirah.app.domain.search.SmartSearch
import com.inshirah.app.domain.schedule.Schedule
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun formatClock(millis: Long) =
    SimpleDateFormat("hh:mm a", Locale("ar")).format(Date(millis))

@Composable
fun AssistantScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val settingsRepository = remember(context) { SettingsRepository(context) }
    val settings by settingsRepository.settings.collectAsState(initial = PrayerSettings())
    var query by rememberSaveable { mutableStateOf("") }
    val normalizedQuery = SmartSearch.norm(query)
    val asksForNext = normalizedQuery.contains("القادم") || normalizedQuery.contains("متي") || normalizedQuery.contains("متى")
    val results = remember(query) {
        if (asksForNext) emptyList() else SmartSearch.search(query)
    }

    ScreenPage(modifier.verticalScroll(rememberScrollState())) {
        ScreenHeading("اسأل وابحث", "بحث محلي في محتوى إنشراح دون الحاجة إلى الإنترنت")
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("ماذا تبحث عنه؟") },
            placeholder = { Text("مثال: ذكر قبل النوم أو الصلاة القادمة") },
            singleLine = true,
            shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
            trailingIcon = {
                if (query.isNotEmpty()) IconButton(onClick = { query = "" }) {
                    Icon(Icons.Filled.Clear, contentDescription = "مسح")
                }
            }
        )
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("الصلاة القادمة", "نوم", "صباح", "استغفار", "ضيق").forEach { word ->
                SuggestionChip(
                    onClick = { query = word },
                    label = { Text(word) },
                    colors = SuggestionChipDefaults.suggestionChipColors(
                        containerColor = BrandPalette.Black, labelColor = BrandPalette.White
                    )
                )
            }
        }
        if (asksForNext) {
            val next = Schedule.next(settings)
            if (next != null) {
                DarkCard {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AccentLabel("الموعد القادم")
                        Text(next.name, color = BrandPalette.White, fontSize = 20.sp)
                        Text(formatClock(next.millis), color = BrandPalette.GradientEnd, fontSize = 18.sp)
                    }
                }
            } else {
                MutedNote("لا توجد مواعيد قادمة محسوبة حالياً.")
            }
        } else if (query.isNotBlank() && results.isEmpty()) {
            MutedNote("لم أجد نتيجة. جرّب كلمات مثل: نوم، صباح، استغفار، ضيق.")
        }
        results.forEach { zikr ->
            DarkCard {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(zikr.text, color = BrandPalette.White, fontSize = 18.sp, lineHeight = 30.sp)
                    Text("${zikr.category} • ${zikr.count} مرة", color = BrandPalette.GradientEnd, fontSize = 12.sp)
                }
            }
        }
        MutedNote("هذا بحث بالكلمات والمرادفات الأساسية، وليس مساعد ذكاء اصطناعي أو مصدراً للفتوى.")
    }
}
