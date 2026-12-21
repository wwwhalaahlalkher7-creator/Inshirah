package com.inshirah.app.app

import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.sp
import com.inshirah.app.core.designsystem.BrandIcons
import com.inshirah.app.core.designsystem.BrandPalette
import com.inshirah.app.features.adhkar.AdhkarScreen
import com.inshirah.app.features.home.HomeScreen
import com.inshirah.app.features.personal.PersonalScreen
import com.inshirah.app.features.prayer.PrayerScreen
import com.inshirah.app.features.search.AssistantScreen

private data class AppDestination(val label: String, val icon: ImageVector)

private val destinations = listOf(
    AppDestination("الرئيسية", Icons.Filled.Home),
    AppDestination("الصلاة", BrandIcons.QiblaArrow),
    AppDestination("الأذكار", Icons.Filled.Star),
    AppDestination("لكِ", Icons.Filled.Favorite),
    AppDestination("اسأل", Icons.Filled.Search)
)

@Composable
fun InshirahApp() {
    var selectedIndex by rememberSaveable { mutableIntStateOf(0) }
    val holder = rememberSaveableStateHolder()
    BackHandler(enabled = selectedIndex != 0) { selectedIndex = 0 }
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
                                val iconScale by animateFloatAsState(
                                    if (selectedIndex == index) 1.15f else 1f,
                                    spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow), label = "nav"
                                )
                                Icon(
                                    modifier = Modifier.graphicsLayer { scaleX = iconScale; scaleY = iconScale },
                                    imageVector = destination.icon,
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
            AnimatedContent(
                targetState = selectedIndex,
                transitionSpec = {
                    // RTL: a later tab enters from the left.
                    val direction = if (targetState > initialState) -1 else 1
                    val glide = spring(stiffness = Spring.StiffnessMediumLow, visibilityThreshold = IntOffset.VisibilityThreshold)
                    (slideInHorizontally(glide) { it / 6 * direction } + fadeIn(tween(220, 80))) togetherWith
                        (slideOutHorizontally(glide) { -it / 6 * direction } + fadeOut(tween(90)))
                },
                label = "screens"
            ) { page ->
                holder.SaveableStateProvider(page) { when (page) {
                    0 -> HomeScreen(modifier) { selectedIndex = 1 }
                    1 -> PrayerScreen(modifier)
                    2 -> AdhkarScreen(modifier)
                    3 -> PersonalScreen(modifier)
                    else -> AssistantScreen(modifier)
                } }
            }
        }
}

@Composable
private fun BrandTopBar(currentTitle: String) {
    // The logo turns once when the section changes, instead of pulsing forever.
    val turn = remember { Animatable(0f) }
    LaunchedEffect(currentTitle) {
        turn.snapTo(-90f)
        turn.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow))
    }
    androidx.compose.material3.Surface(color = BrandPalette.Black) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("إنشراح", color = BrandPalette.White, fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                AnimatedContent(
                    currentTitle,
                    transitionSpec = { (slideInVertically { it } + fadeIn()) togetherWith (slideOutVertically { -it } + fadeOut()) },
                    label = "title"
                ) { title ->
                    Text(title, color = BrandPalette.GradientEnd, fontSize = 12.sp)
                }
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .graphicsLayer { rotationZ = turn.value }
                    .background(BrandPalette.AccentGradient, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("إ", color = BrandPalette.Black, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            }
        }
    }
}
