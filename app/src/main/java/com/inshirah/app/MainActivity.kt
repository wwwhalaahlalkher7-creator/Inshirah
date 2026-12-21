package com.inshirah.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inshirah.app.app.InshirahApp
import com.inshirah.app.core.designsystem.BrandPalette
import com.inshirah.app.core.designsystem.InshirahTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as InshirahApplication
        setContent {
            InshirahTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    val startup by app.storageStartupState.collectAsState()
                    when {
                        startup.isReady -> InshirahApp()
                        startup.hasError -> StorageStartupMessage(
                            "تعذّر تجهيز بياناتك القديمة. لم يتم حذفها. أغلق التطبيق وأعد المحاولة؛ لا تحذف بيانات التطبيق."
                        )
                        else -> StorageStartupMessage("جارٍ تجهيز بيانات إنشراح بأمان…", loading = true)
                    }
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun StorageStartupMessage(message: String, loading: Boolean = false) {
    Box(
        modifier = Modifier.fillMaxSize().background(BrandPalette.Gray).padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (loading) CircularProgressIndicator(color = BrandPalette.GradientEnd)
            Text(
                message,
                color = BrandPalette.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 25.sp
            )
        }
    }
}
