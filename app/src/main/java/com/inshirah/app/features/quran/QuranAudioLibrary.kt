package com.inshirah.app.features.quran

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inshirah.app.core.designsystem.BrandPalette
import com.inshirah.app.core.designsystem.MutedNote
import com.inshirah.app.data.quran.audio.QuranAudioRepository

@Composable
internal fun QuranAudioLibrary(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val repository = remember(context) { QuranAudioRepository(context) }
    val count = remember { repository.downloadedReciters().firstOrNull()?.surahs?.size ?: 0 }

    Column(
        modifier.fillMaxWidth().background(BrandPalette.Black, RoundedCornerShape(22.dp)).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("ختمة الشيخ الزين محمد أحمد", color = BrandPalette.White, fontSize = 18.sp)
        MutedNote(if (count == 114) "الختمة كاملة داخل التطبيق، تعمل بدون إنترنت." else "الصوتيات غير مضمنة في هذه النسخة.")
    }
}
