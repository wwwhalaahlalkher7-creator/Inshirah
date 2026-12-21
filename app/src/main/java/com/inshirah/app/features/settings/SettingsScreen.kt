package com.inshirah.app.features.settings

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inshirah.app.core.designsystem.BrandPalette
import com.inshirah.app.core.designsystem.DarkCard
import com.inshirah.app.core.designsystem.MutedNote
import com.inshirah.app.core.designsystem.ScreenHeading
import com.inshirah.app.core.designsystem.ScreenPage
import com.inshirah.app.core.designsystem.SectionTitle
import com.inshirah.app.data.preferences.PrayerSettings
import com.inshirah.app.data.preferences.SettingsRepository
import com.inshirah.app.domain.prayer.HighLatitudePolicy
import com.inshirah.app.domain.prayer.Madhab
import com.inshirah.app.domain.prayer.Method
import com.inshirah.app.features.prayer.NotificationSettingsCard
import com.inshirah.app.notifications.Alarms
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val repository = remember(context) { SettingsRepository(context) }
    val settings by repository.settings.collectAsState(initial = PrayerSettings())
    val scope = rememberCoroutineScope()
    fun save(change: suspend () -> Unit) {
        scope.launch { change(); Alarms.scheduleNext(context) }
    }

    ScreenPage(modifier.verticalScroll(rememberScrollState())) {
        ScreenHeading("الإعدادات", "كل خيارات التطبيق في مكان واحد")
        NotificationSettingsCard(settings = settings, repository = repository)
        AdhanSoundCard()
        DarkCard {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionTitle("طريقة حساب المواقيت")
                Choice("تلقائي حسب بلدك", settings.methodAuto) { save { repository.useAutomaticMethod() } }
                Method.values().forEach { method ->
                    Choice(method.label, !settings.methodAuto && settings.method == method) {
                        save { repository.updateMethod(method) }
                    }
                }
                SectionTitle("حساب العصر")
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Madhab.values().forEach { madhab ->
                        Choice(madhab.label, settings.madhab == madhab) { save { repository.updateMadhab(madhab) } }
                    }
                }
                SectionTitle("خطوط العرض المرتفعة")
                HighLatitudePolicy.values().forEach { policy ->
                    Choice(policy.label, settings.highLatitudePolicy == policy) {
                        save { repository.updateHighLatitudePolicy(policy) }
                    }
                }
                MutedNote("قد تختلف النتائج دقائق عن التقويم المحلي. اترك المنطقة الزمنية في الهاتف تلقائية.")
            }
        }
        MutedNote("نص القرآن الكريم: مشروع Tanzil (tanzil.net) عبر AlQuran Cloud.")
    }
}

@Composable
private fun Choice(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, fontSize = 13.sp) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = BrandPalette.SelectedSurface,
            selectedLabelColor = BrandPalette.GradientEnd,
            labelColor = BrandPalette.White
        )
    )
}
