package com.inshirah.app.features.adhkar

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
    val counts = remember { mutableStateMapOf<Int, Int>() }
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
        visibleAdhkar.forEach { zikr ->
            val completed = (counts[zikr.id] ?: 0).coerceAtMost(zikr.count)
            val remaining = (zikr.count - completed).coerceAtLeast(0)
            DarkCard(
                modifier = Modifier.clickable {
                    if (remaining > 0) counts[zikr.id] = completed + 1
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
        }
        MutedNote("المحتوى الحالي أولي، وستتم مراجعته وتوثيق مصادره قبل الإصدار المستقر. حفظ التقدم الدائم ضمن v0.3.0.")
    }
}
