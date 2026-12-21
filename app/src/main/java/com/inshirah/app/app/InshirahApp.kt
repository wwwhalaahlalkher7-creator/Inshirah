package com.inshirah.app.app

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.sp
import com.inshirah.app.core.designsystem.BrandPalette
import com.inshirah.app.features.adhkar.AdhkarScreen
import com.inshirah.app.features.home.HomeScreen
import com.inshirah.app.features.personal.PersonalScreen
import com.inshirah.app.features.search.AssistantScreen

private data class AppDestination(val label: String, val icon: ImageVector)

private val destinations = listOf(
    AppDestination("الرئيسية", Icons.Filled.Home),
    AppDestination("الأذكار", Icons.Filled.Star),
    AppDestination("لكِ", Icons.Filled.Favorite),
    AppDestination("اسأل", Icons.Filled.Search)
)

@Composable
fun InshirahApp() {
    var selectedIndex by remember { mutableIntStateOf(0) }
    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* The app remains usable when notification permission is denied. */ }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Scaffold(
            containerColor = BrandPalette.Gray,
            topBar = { BrandTopBar(currentTitle = destinations[selectedIndex].label) },
            bottomBar = {
                NavigationBar(containerColor = BrandPalette.Black) {
                    destinations.forEachIndexed { index, destination ->
                        NavigationBarItem(
                            selected = selectedIndex == index,
                            onClick = { selectedIndex = index },
                            icon = {
                                Icon(
                                    destination.icon,
                                    contentDescription = destination.label
                                )
                            },
                            label = { Text(destination.label, fontSize = 11.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = BrandPalette.GradientEnd,
                                selectedTextColor = BrandPalette.GradientEnd,
                                indicatorColor = BrandPalette.SelectedSurface,
                                unselectedIconColor = BrandPalette.Muted,
                                unselectedTextColor = BrandPalette.Muted
                            )
                        )
                    }
                }
            }
        ) { innerPadding ->
            val modifier = Modifier.padding(innerPadding)
            when (selectedIndex) {
                0 -> HomeScreen(modifier)
                1 -> AdhkarScreen(modifier)
                2 -> PersonalScreen(modifier)
                else -> AssistantScreen(modifier)
            }
        }
}

@Composable
private fun BrandTopBar(currentTitle: String) {
    androidx.compose.material3.Surface(color = BrandPalette.Black) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("إنشراح", color = BrandPalette.White, fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                Text(currentTitle, color = BrandPalette.GradientEnd, fontSize = 12.sp)
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(BrandPalette.AccentGradient, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("إ", color = BrandPalette.Black, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            }
        }
    }
}
