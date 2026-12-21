package com.inshirah.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.inshirah.app.app.InshirahApp
import com.inshirah.app.core.designsystem.InshirahTheme
import com.inshirah.app.notifications.Alarms

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Alarms.scheduleNext(this)
        setContent {
            InshirahTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    InshirahApp()
                }
            }
        }
    }
}
