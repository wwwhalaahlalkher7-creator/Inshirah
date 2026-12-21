package com.inshirah.app.features.adhkar

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inshirah.app.core.designsystem.AccentLabel
import com.inshirah.app.core.designsystem.BrandPalette
import com.inshirah.app.core.designsystem.DarkCard
import com.inshirah.app.core.designsystem.MutedNote
import com.inshirah.app.core.designsystem.ScreenHeading
import com.inshirah.app.core.designsystem.ScreenPage
import com.inshirah.app.data.content.AdhkarData

@Composable
fun AdhkarScreen(modifier: Modifier = Modifier) {
    var selectedCategory by remember { mutableStateOf(AdhkarData.categories.first()) }
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    // Progress is kept for the current day only.
    val store = remember { context.getSharedPreferences("adhkar_progress", 0) }
    val today = remember { java.time.LocalDate.now().toString() }
    val counts = remember {
        if (store.getString("day", null) != today) store.edit().clear().putString("day", today).apply()
        mutableStateMapOf<Int, Int>().apply {
            AdhkarData.adhkar.forEach { put(it.id, store.getInt("z${it.id}", 0)) }
        }
    }
    val visibleAdhkar = AdhkarData.adhkar.filter { it.category == selectedCategory }

    ScreenPage(modifier.verticalScroll(rememberScrollState())) {
        ScreenHeading("الأذكار", "مساحة هادئة لوردك اليومي")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AdhkarData.categories.forEach { category ->
                FilterChip(
                    selected = selectedCategory == category,
                    onClick = { selectedCategory = category },
                    label = { Text(category) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BrandPalette.SelectedSurface,
                        selectedLabelColor = BrandPalette.GradientEnd,
                        labelColor = BrandPalette.White
                    )
                )
            }
        }
        AccentLabel("ورد ${selectedCategory}")
        val done = visibleAdhkar.count { (counts[it.id] ?: 0) >= it.count }
        val progress by animateFloatAsState(done.toFloat() / visibleAdhkar.size.coerceAtLeast(1), tween(600), label = "progress")
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth(),
            color = BrandPalette.GradientEnd,
            trackColor = BrandPalette.Black
        )
        visibleAdhkar.forEachIndexed { index, zikr -> key(zikr.id) {
            val completed = (counts[zikr.id] ?: 0).coerceAtMost(zikr.count)
            val remaining = (zikr.count - completed).coerceAtLeast(0)
            DarkCard(
                modifier = Modifier.animateContentSize(),
                delayMs = index.coerceAtMost(5) * 70,
                onClick = {
                    if (remaining > 0) {
                        counts[zikr.id] = completed + 1
                        store.edit().putInt("z${zikr.id}", completed + 1).apply()
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                }
            ) {
                Column(Modifier.fillMaxWidth().padding(17.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(zikr.text, color = BrandPalette.White, fontSize = 19.sp, lineHeight = 34.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            if (remaining == 0) "اكتمل الذكر ✓" else "اضغط لزيادة العدّاد",
                            color = BrandPalette.GradientEnd,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text("$remaining / ${zikr.count}", color = BrandPalette.Muted, fontSize = 12.sp)
                    }
                }
            }
        } }
        MutedNote("المحتوى الحالي أولي، وستتم مراجعته وتوثيق مصادره قبل الإصدار المستقر. يُحفظ تقدمك حتى نهاية اليوم.")
    }
}
