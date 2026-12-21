package com.inshirah.app.features.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import androidx.compose.ui.platform.LocalContext
import com.inshirah.app.core.designsystem.AccentLabel
import com.inshirah.app.core.designsystem.BrandPalette
import com.inshirah.app.core.designsystem.DarkCard
import com.inshirah.app.core.designsystem.GradientActionButton
import com.inshirah.app.core.designsystem.MutedNote
import com.inshirah.app.core.designsystem.ScreenHeading
import com.inshirah.app.core.designsystem.ScreenPage
import com.inshirah.app.core.designsystem.SectionTitle
import com.inshirah.app.data.preferences.PrayerSettings
import com.inshirah.app.data.preferences.SettingsRepository
import com.inshirah.app.data.repository.PersonalRepository
import com.inshirah.app.data.repository.PersonalVaultState
import com.inshirah.app.domain.schedule.Kind
import com.inshirah.app.domain.schedule.Schedule
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val arabicLocale = Locale("ar")
private fun formatClock(millis: Long) = SimpleDateFormat("hh:mm a", arabicLocale).format(Date(millis))
private fun formatToday() = SimpleDateFormat("EEEE، d MMMM yyyy", arabicLocale).format(Date())

@Composable
fun HomeScreen(modifier: Modifier = Modifier, onOpenPrayer: () -> Unit = {}) {
    val context = LocalContext.current
    val settingsRepository = remember(context) { SettingsRepository(context) }
    val personalRepository = remember(context) { PersonalRepository(context) }
    val settings by settingsRepository.settings.collectAsState(initial = PrayerSettings())
    val personalState by personalRepository.state.collectAsState(initial = PersonalVaultState())
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1_000)
        }
    }

    val todaysEvents = remember(settings, now / 60_000) {
        Schedule.eventsFor(0, settings, now).filter { it.kind != Kind.ADHKAR }
    }
    val nextEvent = remember(settings, now / 1_000) { Schedule.next(settings, now) }
    val periodActive = personalState.records?.isPeriodActive == true

    ScreenPage(modifier.verticalScroll(rememberScrollState())) {
        ScreenHeading("يومك في إنشراح", formatToday())

        DarkCard(delayMs = 0, brush = BrandPalette.AccentGradient) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AccentLabel("الموعد القادم")
                when {
                    !settings.locationConfigured -> {
                        Text("ابدأ بتحديد موقعك", color = BrandPalette.Black, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                        Text("حتى نحسب مواقيت الصلاة لمدينتك بدقة.", color = BrandPalette.Black, fontSize = 14.sp)
                        GradientActionButton(text = "ضبط مواقيت الصلاة", onClick = onOpenPrayer, onGradient = true)
                    }
                    nextEvent != null -> {
                        Text(nextEvent.name, color = BrandPalette.Black, fontSize = 29.sp, fontWeight = FontWeight.Bold)
                        val remainingSeconds = ((nextEvent.millis - now) / 1_000).coerceAtLeast(0)
                        RollingClock(
                            listOf(remainingSeconds / 3_600, remainingSeconds % 3_600 / 60, remainingSeconds % 60)
                                .joinToString(":") { it.toString().padStart(2, '0') }
                        )
                        Text("عند ${formatClock(nextEvent.millis)}", color = BrandPalette.Black, fontSize = 14.sp)
                    }
                    else -> Text("لا توجد مواعيد قادمة محسوبة", color = BrandPalette.Black)
                }
                if (periodActive) {
                    Text(color = BrandPalette.Black, fontSize = 12.sp, text = "وضع المتابعة الشخصية نشط: تذكيرات الصلاة متوقفة وتبقى تذكيرات الأذكار.")
                }
            }
        }

        DarkCard(delayMs = 90) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionTitle("مواقيت اليوم", settings.locationName.ifBlank { "حسب موقعك المحفوظ" })
                if (!settings.locationConfigured) {
                    MutedNote("لم يتم تحديد الموقع بعد. لن نستخدم موقعاً افتراضياً قد يعطي مواقيت غير صحيحة.")
                } else {
                    todaysEvents.forEach { event ->
                        val isNext = event.millis == nextEvent?.millis
                        val rowColor by animateColorAsState(
                            if (isNext) BrandPalette.SelectedSurface else BrandPalette.Black, tween(400), label = "nextRow"
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(rowColor)
                                .padding(vertical = 8.dp, horizontal = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(event.name, color = if (isNext) BrandPalette.GradientEnd else BrandPalette.White, fontWeight = FontWeight.Medium)
                            Text(formatClock(event.millis), color = BrandPalette.SoftWhite)
                        }
                    }
                }
                GradientActionButton(text = "إعداد الصلاة والقبلة", onClick = onOpenPrayer)
            }
        }
    }
}

@Composable
private fun RollingClock(value: String) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row {
            value.forEach { char ->
                AnimatedContent(
                    targetState = char,
                    transitionSpec = {
                        (slideInVertically { it } + fadeIn()) togetherWith (slideOutVertically { -it } + fadeOut())
                    },
                    label = "digit"
                ) { digit ->
                    Text(digit.toString(), color = BrandPalette.Black, fontSize = 40.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
