package com.inshirah.app.features.home

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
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
import com.inshirah.app.data.preferences.Prefs
import com.inshirah.app.domain.prayer.Method
import com.inshirah.app.domain.prayer.PrayerCalc
import com.inshirah.app.domain.schedule.Kind
import com.inshirah.app.domain.schedule.Schedule
import com.inshirah.app.notifications.Alarms
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val arabicLocale = Locale("ar")
private fun formatClock(millis: Long) = SimpleDateFormat("hh:mm a", arabicLocale).format(Date(millis))
private fun formatToday() = SimpleDateFormat("EEEE، d MMMM yyyy", arabicLocale).format(Date())

@SuppressLint("MissingPermission")
private fun updateLastKnownLocation(context: Context, prefs: Prefs): Boolean {
    val locationManager = context.getSystemService(LocationManager::class.java)
    val location = locationManager.getProviders(true)
        .mapNotNull { provider -> runCatching { locationManager.getLastKnownLocation(provider) }.getOrNull() }
        .maxByOrNull { it.time } ?: return false
    prefs.lat = location.latitude
    prefs.lon = location.longitude
    return true
}

@Composable
fun HomeScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val prefs = remember { Prefs(context) }
    var refresh by remember { mutableIntStateOf(0) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var locationMessage by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1_000)
        }
    }

    val locationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        locationMessage = if (granted && updateLastKnownLocation(context, prefs)) {
            "تم تحديث الموقع من آخر قراءة متاحة للهاتف"
        } else {
            "تعذّر تحديث الموقع؛ يمكنك الاستمرار بالموقع المحفوظ"
        }
        Alarms.scheduleNext(context)
        refresh++
    }

    val todaysEvents = remember(refresh, now / 60_000) {
        Schedule.eventsFor(0, prefs).filter { it.kind != Kind.ADHKAR }
    }
    val nextEvent = remember(refresh, now / 1_000) { Schedule.next(prefs, now) }
    val qibla = remember(refresh) { PrayerCalc.qibla(prefs.lat, prefs.lon).roundToInt() }

    ScreenPage(modifier.verticalScroll(rememberScrollState())) {
        ScreenHeading("يومك في إنشراح", formatToday())

        DarkCard(delayMs = 0, brush = BrandPalette.AccentGradient) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AccentLabel("الموعد القادم")
                if (nextEvent != null) {
                    Text(nextEvent.name, color = BrandPalette.Black, fontSize = 29.sp, fontWeight = FontWeight.Bold)
                    val remainingSeconds = ((nextEvent.millis - now) / 1_000).coerceAtLeast(0)
                    RollingClock(
                        listOf(remainingSeconds / 3_600, remainingSeconds % 3_600 / 60, remainingSeconds % 60)
                            .joinToString(":") { it.toString().padStart(2, '0') }
                    )
                    Text("عند ${formatClock(nextEvent.millis)}", color = BrandPalette.Black, fontSize = 14.sp)
                } else {
                    Text("لا توجد مواعيد قادمة محسوبة", color = BrandPalette.Black)
                }
                if (prefs.periodActive) {
                    Text(color = BrandPalette.Black, fontSize = 12.sp, text = "وضع المتابعة الشخصية نشط: تذكيرات الصلاة متوقفة وتبقى تذكيرات الأذكار.")
                }
            }
        }

        DarkCard(delayMs = 90) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionTitle("مواقيت اليوم", "حسب الموقع المحفوظ")
                todaysEvents.forEach { event ->
                    val selected = nextEvent?.millis == event.millis && nextEvent.name == event.name
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) BrandPalette.SelectedSurface else BrandPalette.Black)
                            .padding(vertical = 8.dp, horizontal = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(event.name, color = if (selected) BrandPalette.GradientEnd else BrandPalette.White,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                        Text(formatClock(event.millis), color = BrandPalette.SoftWhite)
                    }
                }
            }
        }

        DarkCard(delayMs = 180) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionTitle("اتجاه القبلة")
                Text("$qibla°", color = BrandPalette.GradientEnd, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                MutedNote("الزاوية محسوبة من الشمال الحقيقي. توجيه البوصلة الحية سيأتي في إصدار لاحق.")
            }
        }

        DarkCard(delayMs = 270) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionTitle("طريقة حساب الصلاة")
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Method.values().forEach { method ->
                        FilterChip(
                            selected = prefs.method == method,
                            onClick = {
                                prefs.method = method
                                Alarms.scheduleNext(context)
                                refresh++
                            },
                            label = { Text(method.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BrandPalette.SelectedSurface,
                                selectedLabelColor = BrandPalette.GradientEnd,
                                labelColor = BrandPalette.White
                            )
                        )
                    }
                }
                GradientActionButton(
                    text = "تحديث موقعي",
                    onClick = { locationPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }
                )
                if (locationMessage.isNotBlank()) MutedNote(locationMessage)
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
