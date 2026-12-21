package com.inshirah.app.features.quran

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inshirah.app.core.designsystem.BrandPalette
import com.inshirah.app.domain.search.SmartSearch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

private data class Surah(val number: Int, val name: String, val ayahs: List<String>)

private fun loadQuran(context: Context): List<Surah> = runCatching {
    val root = JSONObject(context.assets.open("quran.json").bufferedReader().use { it.readText() })
    val surahs = root.getJSONArray("surahs")
    List(surahs.length()) { index ->
        val surah = surahs.getJSONObject(index)
        val ayahs = surah.getJSONArray("ayahs")
        Surah(index + 1, surah.getString("name"), List(ayahs.length()) { ayahs.getString(it) })
    }
}.getOrDefault(emptyList())

@Composable
fun QuranScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("inshirah_quran", Context.MODE_PRIVATE) }
    val quran by produceState<List<Surah>?>(null) { value = withContext(Dispatchers.IO) { loadQuran(context) } }
    var open by rememberSaveable { mutableIntStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    BackHandler(enabled = open != 0) { open = 0 }

    val surahs = quran
    if (surahs == null || surahs.isEmpty()) {
        Column(modifier.padding(24.dp)) {
            Text(
                if (surahs == null) "جارٍ فتح المصحف…" else "نص القرآن غير مضمّن في هذه النسخة. شغّل scripts/fetch_quran.py قبل البناء.",
                color = BrandPalette.White
            )
        }
        return
    }

    val surah = surahs.getOrNull(open - 1)
    if (surah == null) {
        val wanted = SmartSearch.norm(query.trim())
        val lastSurah = prefs.getInt("surah", 0)
        val last = surahs.getOrNull(lastSurah - 1)
        LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            item {
                OutlinedTextField(
                    value = query, onValueChange = { query = it }, singleLine = true,
                    label = { Text("ابحث باسم السورة أو رقمها") }, modifier = Modifier.fillMaxWidth()
                )
            }
            if (last != null) item {
                TextButton(onClick = { open = last.number }) {
                    Text("تابع القراءة: ${last.name} • الآية ${prefs.getInt("ayah", 0) + 1}", color = BrandPalette.GradientEnd, fontSize = 16.sp)
                }
            }
            val shown = surahs.filter {
                wanted.isEmpty() || it.number.toString() == wanted || wanted in SmartSearch.norm(it.name.replace(Regex("\\p{M}"), "").replace('ٱ', 'ا'))
            }
            itemsIndexed(shown, key = { _, item -> item.number }) { _, item ->
                Text(
                    "${item.number}.  ${item.name}  (${item.ayahs.size})",
                    color = BrandPalette.White, fontSize = 20.sp, fontFamily = FontFamily.Serif,
                    modifier = Modifier.fillMaxWidth().clickable { open = item.number }.padding(vertical = 12.dp)
                )
            }
        }
    } else {
        val start = if (prefs.getInt("surah", 0) == surah.number) prefs.getInt("ayah", 0) else 0
        val state = rememberLazyListState(start)
        LaunchedEffect(surah.number) {
            snapshotFlow { state.firstVisibleItemIndex }.collect {
                prefs.edit().putInt("surah", surah.number).putInt("ayah", it.coerceAtMost(surah.ayahs.lastIndex)).apply()
            }
        }
        LazyColumn(modifier.fillMaxSize(), state = state, contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            itemsIndexed(surah.ayahs) { index, ayah ->
                Text(
                    "$ayah ﴿${index + 1}﴾",
                    color = BrandPalette.White, fontSize = 23.sp, lineHeight = 46.sp,
                    fontFamily = FontFamily.Serif, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                TextButton(onClick = { open = if (surah.number < 114) surah.number + 1 else 0 }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (surah.number < 114) "السورة التالية" else "العودة للفهرس", color = BrandPalette.GradientEnd)
                }
            }
        }
    }
}
