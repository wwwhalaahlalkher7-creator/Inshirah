package com.inshirah.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val ar = Locale("ar")
private fun clock(ms: Long) = SimpleDateFormat("hh:mm a", ar).format(Date(ms))
private fun day(epoch: Long) = LocalDate.ofEpochDay(epoch).format(DateTimeFormatter.ofPattern("d MMMM", ar))

@SuppressLint("MissingPermission")
private fun updateLocation(ctx: Context, p: Prefs): Boolean {
    val lm = ctx.getSystemService(LocationManager::class.java)
    val loc = lm.getProviders(true).mapNotNull { lm.getLastKnownLocation(it) }.maxByOrNull { it.time } ?: return false
    p.lat = loc.latitude; p.lon = loc.longitude
    return true
}

@Composable
private fun Page(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) =
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)

// ---------------------------------------------------------------- Prayer times
@Composable
fun HomeScreen(modifier: Modifier) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    var version by remember { mutableIntStateOf(0) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var msg by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(1000) } }

    val locLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        msg = if (ok && updateLocation(ctx, prefs)) "تم تحديث الموقع" else "تعذّر تحديد الموقع"
        Alarms.scheduleNext(ctx); version++
    }

    val today = remember(version) { Schedule.eventsFor(0, prefs).filter { it.kind != Kind.ADHKAR } }
    val next = remember(version, now / 1000) { Schedule.next(prefs, now) }

    Page(modifier) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
            Column(Modifier.padding(16.dp).fillMaxWidth()) {
                if (prefs.periodActive) Text("وضع الدورة: تنبيهات الصلاة متوقفة، وتبقى الأذكار", fontSize = 13.sp)
                Text("الموعد القادم", fontSize = 14.sp)
                if (next != null) {
                    Text(next.name, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    val s = ((next.millis - now) / 1000).coerceAtLeast(0)
                    Text("بعد %02d:%02d:%02d".format(s / 3600, s % 3600 / 60, s % 60), fontSize = 18.sp)
                }
            }
        }
        today.forEach { e ->
            val isNext = next != null && e.name == next.name && e.millis == next.millis
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(e.name, fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal)
                Text(clock(e.millis), fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal)
            }
        }
        Text("اتجاه القبلة: ${PrayerCalc.qibla(prefs.lat, prefs.lon).roundToInt()}° من الشمال")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Method.values().forEach { m ->
                FilterChip(selected = prefs.method == m, onClick = { prefs.method = m; Alarms.scheduleNext(ctx); version++ },
                    label = { Text(m.label) })
            }
        }
        Button(onClick = { locLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }) { Text("تحديث موقعي") }
        if (msg.isNotEmpty()) Text(msg, fontSize = 13.sp)
    }
}

// ---------------------------------------------------------------- Adhkar
@Composable
fun AdhkarScreen(modifier: Modifier) {
    var cat by remember { mutableStateOf(Data.categories.first()) }
    val counts = remember { mutableStateMapOf<Int, Int>() }
    Page(modifier) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Data.categories.forEach { c -> FilterChip(selected = cat == c, onClick = { cat = c }, label = { Text(c) }) }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(Data.adhkar.filter { it.category == cat }, key = { it.id }) { z ->
                val left = (z.count - (counts[z.id] ?: 0)).coerceAtLeast(0)
                Card(Modifier.fillMaxWidth().clickable { if (left > 0) counts[z.id] = (counts[z.id] ?: 0) + 1 },
                    colors = CardDefaults.cardColors(containerColor = if (left == 0) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(16.dp)) {
                        Text(z.text, fontSize = 20.sp, lineHeight = 34.sp)
                        Text(if (left == 0) "تم ✓" else "المتبقي: $left من ${z.count}", fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Women
@Composable
fun WomenScreen(modifier: Modifier) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    var v by remember { mutableIntStateOf(0) }
    val today = LocalDate.now().toEpochDay()
    val active = remember(v) { prefs.periodActive }
    val last = remember(v) { prefs.periods.lastOrNull() }
    val qada = remember(v) { prefs.qadaDays }

    Page(modifier) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
            Column(Modifier.padding(16.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (active && last != null) {
                    Text("الدورة جارية منذ ${today - last.start + 1} يوم", fontWeight = FontWeight.Bold)
                    Text("الصلاة والصيام معلّقان، وتنبيهات الأذكار مستمرة.", fontSize = 13.sp)
                    Button(onClick = { prefs.endPeriod(); v++ }) { Text("انتهت الدورة") }
                } else {
                    if (last != null) {
                        val nextStart = last.start + prefs.avgCycle()
                        Text("الدورة القادمة المتوقعة: ${day(nextStart)}", fontWeight = FontWeight.Bold)
                        Text("بعد ${(nextStart - today).coerceAtLeast(0)} يوم (متوسط الدورة ${prefs.avgCycle()} يوم)", fontSize = 13.sp)
                    } else Text("سجّلي أول دورة ليبدأ التتبّع والتنبؤ.")
                    Button(onClick = { prefs.startPeriod(); v++ }) { Text("بدأت الدورة") }
                }
            }
        }
        Card {
            Column(Modifier.padding(16.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("أيام قضاء الصيام: $qada", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { prefs.qadaDays = qada - 1; v++ }) { Text("−") }
                    OutlinedButton(onClick = { prefs.qadaDays = qada + 1; v++ }) { Text("+") }
                }
                prefs.lastLength()?.let { len ->
                    TextButton(onClick = { prefs.qadaDays = qada + len; v++ }) { Text("أضيفي أيام آخر دورة ($len)") }
                    Text("أضيفيها فقط إن وقعت في رمضان.", fontSize = 12.sp)
                }
            }
        }
        Text("بياناتك تُحفظ على جهازك فقط، ولا تُرسل لأي جهة.", fontSize = 12.sp)
    }
}

// ---------------------------------------------------------------- Assistant
@Composable
fun AssistantScreen(modifier: Modifier) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    var q by remember { mutableStateOf("") }
    val nq = SmartSearch.norm(q)
    val asksNext = nq.contains("القادم") || nq.contains("متي")
    val results = remember(q) { if (asksNext) emptyList() else SmartSearch.search(q) }

    Page(modifier) {
        OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth(), label = { Text("اسألي أو ابحثي: مثلاً «ذكر قبل النوم» أو «الصلاة القادمة»") })
        if (asksNext) {
            Schedule.next(prefs)?.let { Text("القادم: ${it.name} الساعة ${clock(it.millis)}", fontSize = 18.sp) }
        } else if (q.isNotBlank() && results.isEmpty()) {
            Text("لم أجد نتيجة. جرّبي كلمات مثل: نوم، صباح، استغفار، ضيق.")
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(results, key = { it.id }) { z ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(z.text, fontSize = 18.sp, lineHeight = 30.sp)
                        Text("${z.category} • ${z.count} مرة", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }
    }
}
