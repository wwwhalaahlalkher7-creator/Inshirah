package com.inshirah.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Alarms.scheduleNext(this)
        setContent {
            InshirahTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { InshirahApp() }
            }
        }
    }
}

@Composable
fun InshirahTheme(content: @Composable () -> Unit) {
    val scheme = if (isSystemInDarkTheme())
        darkColorScheme(primary = Color(0xFF4FD1B5), secondary = Color(0xFFF4C95D),
            background = Color(0xFF0B1F1B), surface = Color(0xFF12302A))
    else
        lightColorScheme(primary = Color(0xFF0E6B5C), secondary = Color(0xFFC9962B),
            background = Color(0xFFF4FAF7), surface = Color.White, primaryContainer = Color(0xFFD6F0E8))
    MaterialTheme(colorScheme = scheme, content = content)
}

@Composable
fun InshirahApp() {
    val tabs = listOf("الصلاة" to Icons.Filled.Home, "الأذكار" to Icons.Filled.Star,
        "لكِ" to Icons.Filled.Favorite, "اسأل" to Icons.Filled.Search)
    var tab by remember { mutableIntStateOf(0) }

    val notifPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33) notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { i, (label, icon) ->
                    NavigationBarItem(selected = tab == i, onClick = { tab = i },
                        icon = { Icon(icon, contentDescription = label) }, label = { Text(label) })
                }
            }
        }
    ) { pad ->
        val m = Modifier.padding(pad)
        when (tab) {
            0 -> HomeScreen(m)
            1 -> AdhkarScreen(m)
            2 -> WomenScreen(m)
            else -> AssistantScreen(m)
        }
    }
}
