package com.inshirah.app.features.quran

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inshirah.app.core.designsystem.BrandPalette
import com.inshirah.app.core.designsystem.MutedNote
import com.inshirah.app.data.quran.audio.QuranAudioRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun QuranAudioLibrary(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val repository = remember(context) { QuranAudioRepository(context) }
    val scope = rememberCoroutineScope()
    fun stored() = repository.downloadedReciters().firstOrNull()?.surahs?.size ?: 0
    var count by remember { mutableIntStateOf(stored()) }
    var importing by remember { mutableStateOf(false) }
    var imported by remember { mutableIntStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            importing = true; imported = 0; error = null
            try {
                repository.importPack(uri) { imported = it }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                error = "تعذّر الاستيراد. تأكد من الملف ومن توفر مساحة كافية."
            }
            count = stored()
            importing = false
        }
    }

    Column(
        modifier.fillMaxWidth().background(BrandPalette.Black, RoundedCornerShape(22.dp)).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("ختمة الشيخ الزين محمد أحمد", color = BrandPalette.White, fontSize = 18.sp)
        MutedNote(when {
            importing -> "جارٍ الاستيراد: $imported من 114. ابقَ في هذه الشاشة."
            count == 114 -> "الختمة كاملة وتبقى محفوظة مع التحديثات. يمكنك حذف ملف ZIP من التنزيلات."
            count > 0 -> "متوفر $count من 114 سورة."
            else -> "نزّل ملف khatma-alzain.zip مرة واحدة ثم اختره هنا."
        })
        if (importing) {
            LinearProgressIndicator(progress = { imported / 114f }, modifier = Modifier.fillMaxWidth(),
                color = BrandPalette.GradientEnd, trackColor = BrandPalette.Divider)
        } else if (count < 114) {
            Button(
                onClick = { picker.launch(arrayOf("application/zip", "application/octet-stream")) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BrandPalette.SelectedSurface, contentColor = BrandPalette.GradientEnd)
            ) { Text("استيراد الختمة") }
        }
        error?.let { Text(it, color = BrandPalette.GradientEnd, fontSize = 13.sp) }
    }
}
