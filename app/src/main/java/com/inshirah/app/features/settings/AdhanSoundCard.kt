package com.inshirah.app.features.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inshirah.app.core.designsystem.BrandPalette
import com.inshirah.app.core.designsystem.MutedNote
import com.inshirah.app.notifications.AdhanService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun AdhanSoundCard() {
    Column(
        Modifier.fillMaxWidth().background(BrandPalette.Black, RoundedCornerShape(22.dp)).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("صوت الأذان", color = BrandPalette.White, fontSize = 18.sp)
        MutedNote("اختر ملف أذان كامل من جهازك. بدونه يُستخدم الأذان المضمّن إن وُجد، وإلا فنغمة إنشراح.")
        AdhanRow("كل الصلوات", false)
        AdhanRow("الفجر (اختياري)", true)
    }
}

@Composable
private fun AdhanRow(label: String, fajr: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val target = remember { AdhanService.slot(context, fajr) }
    var chosen by remember { mutableStateOf(target.isFile) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            chosen = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)!!.use { input ->
                        target.outputStream().use { input.copyTo(it) }
                    }
                }.onFailure { target.delete() }
                target.isFile
            }
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        TextButton(onClick = { picker.launch(arrayOf("audio/*")) }) {
            Text("$label: ${if (chosen) "تغيير" else "اختيار"}", color = BrandPalette.GradientEnd)
        }
        if (chosen) TextButton(onClick = { target.delete(); chosen = false }) { Text("إزالة", color = BrandPalette.Muted) }
    }
}
