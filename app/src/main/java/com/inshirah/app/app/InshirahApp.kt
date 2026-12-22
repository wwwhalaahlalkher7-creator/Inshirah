package com.inshirah.app.app

import androidx.compose.foundation.layout.statusBarsPadding
import android.Manifest
import android.app.AlarmManager
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.rememberDrawerState
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.util.UnstableApi
import com.inshirah.app.core.location.LocationSync
import com.inshirah.app.notifications.Alarms
import com.inshirah.app.features.quran.QuranScreen
import com.inshirah.app.features.settings.SettingsScreen
import kotlinx.coroutines.launch
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.material3.TextButton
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
import com.inshirah.app.features.prayer.PrayerScreen
import com.inshirah.app.features.search.AssistantScreen

private data class AppDestination(val label: String, val icon: ImageVector)

private const val SETTINGS = 5
private const val FAVORITES = 6
private const val QURAN_BOOKMARKS = 7

private val destinations = listOf(
    AppDestination("الرئيسية", Icons.Filled.Home),
    AppDestination("الصلاة", BrandIcons.QiblaArrow),
    AppDestination("الأذكار", Icons.Filled.Star),
    AppDestination("القرآن", Icons.Filled.List),
    AppDestination("اسأل", Icons.Filled.Search)
)

// Add future side-menu pages here.
private val drawerEntries = listOf(
    SETTINGS to AppDestination("الإعدادات", Icons.Filled.Settings),
    FAVORITES to AppDestination("مفضلة الأذكار", Icons.Filled.Star),
    QURAN_BOOKMARKS to AppDestination("الآيات المحفوظة", Icons.Filled.Favorite)
)

@UnstableApi
@Composable
fun InshirahApp() {
    var selectedIndex by rememberSaveable { mutableIntStateOf(0) }
    val holder = rememberSaveableStateHolder()
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    BackHandler(enabled = selectedIndex != 0) { selectedIndex = 0 }
    AutoLocation()
    ModalNavigationDrawer(
        drawerState = drawer,
        gesturesEnabled = drawer.isOpen,
        drawerContent = {
            ModalDrawerSheet(drawerContainerColor = BrandPalette.Black) {
                Text("إنشراح", color = BrandPalette.GradientEnd, fontSize = 24.sp, modifier = Modifier.padding(24.dp))
                drawerEntries.forEach { (index, entry) ->
                    NavigationDrawerItem(
                        label = { Text(entry.label) },
                        icon = { Icon(entry.icon, contentDescription = null) },
                        selected = selectedIndex == index,
                        onClick = { selectedIndex = index; scope.launch { drawer.close() } },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }
        }
    ) {
    // Declared inside the drawer so Back closes an open drawer first.
    BackHandler(enabled = drawer.isOpen) { scope.launch { drawer.close() } }
    Scaffold(
            containerColor = BrandPalette.Gray,
            topBar = {
                val title = destinations.getOrNull(selectedIndex)?.label ?: drawerEntries.first { it.first == selectedIndex }.second.label
                BrandTopBar(currentTitle = title) { scope.launch { drawer.open() } }
            },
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
                    (slideInHorizontally(glide) { it / 6 * direction } + fadeIn(tween(260, 80)) + scaleIn(tween(260, 80), initialScale = 0.96f)) togetherWith
                        (slideOutHorizontally(glide) { -it / 6 * direction } + fadeOut(tween(90)))
                },
                label = "screens"
            ) { page ->
                holder.SaveableStateProvider(page) { when (page) {
                    0 -> HomeScreen(
                        modifier,
                        onOpenPrayer = { selectedIndex = 1 },
                        onOpenAdhkar = { selectedIndex = 2 },
                        onOpenQuran = { selectedIndex = 3 }
                    )
                    1 -> PrayerScreen(modifier)
                    2 -> AdhkarScreen(modifier)
                    3 -> QuranScreen(modifier)
                    SETTINGS -> SettingsScreen(modifier)
                    FAVORITES -> AdhkarScreen(modifier, favoritesOnly = true)
                    QURAN_BOOKMARKS -> QuranScreen(modifier, bookmarksOnly = true, onOpenQuranIndex = { selectedIndex = 3 })
                    else -> AssistantScreen(modifier)
                } }
            }
        }
    }
}

/** Asks for approximate location once at first launch, then refreshes quietly on each resume. */
@Composable
private fun AutoLocation() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val day = 24 * 60 * 60 * 1000L
    var showExactAlarmPrompt by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        scope.launch {
            LocationSync.refresh(context, day)
            Alarms.scheduleNext(context)
            maybePromptForExactAlarms(context, showPrompt = { showExactAlarmPrompt = it })
        }
    }
    val firstRunPrefs = remember(context) { context.getSharedPreferences("inshirah_first_run", android.content.Context.MODE_PRIVATE) }

    LaunchedEffect(Unit) {
        // Android 14+ may require the user to allow the full-screen adhan.
        if (Build.VERSION.SDK_INT >= 34 && !firstRunPrefs.getBoolean("full_screen_asked", false) &&
            !context.getSystemService(android.app.NotificationManager::class.java).canUseFullScreenIntent()
        ) {
            firstRunPrefs.edit().putBoolean("full_screen_asked", true).apply()
            runCatching {
                context.startActivity(android.content.Intent(android.provider.Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                    android.net.Uri.parse("package:${context.packageName}")))
            }
        }
        if (!firstRunPrefs.getBoolean("startup_permissions_requested", false)) {
            val requested = buildList {
                if (!LocationSync.hasPermission(context)) add(Manifest.permission.ACCESS_COARSE_LOCATION)
                if (Build.VERSION.SDK_INT >= 33 && !NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                    add(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            firstRunPrefs.edit().putBoolean("startup_permissions_requested", true).apply()
            if (requested.isNotEmpty()) {
                launcher.launch(requested.toTypedArray())
            } else {
                scope.launch {
                    LocationSync.refresh(context, day)
                    Alarms.scheduleNext(context)
                    maybePromptForExactAlarms(context) { showExactAlarmPrompt = it }
                }
            }
        } else {
            scope.launch {
                LocationSync.refresh(context, day)
                Alarms.scheduleNext(context)
                maybePromptForExactAlarms(context) { showExactAlarmPrompt = it }
            }
        }
    }

    val lifecycle = (context as? ComponentActivity)?.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scope.launch {
                    LocationSync.refresh(context, day)
                    // Recompute after returning from Android's Alarms & reminders settings.
                    Alarms.scheduleNext(context)
                }
            }
        }
        lifecycle?.addObserver(observer)
        onDispose { lifecycle?.removeObserver(observer) }
    }

    if (showExactAlarmPrompt) {
        AlertDialog(
            onDismissRequest = { showExactAlarmPrompt = false },
            title = { Text("حتى يصلك الأذان في وقته") },
            text = {
                Text(
                    "يحتاج إنشراح إلى السماح بالتنبيهات الدقيقة من Android حتى يوقظ الهاتف عند موعد الصلاة. بدون هذا الإذن قد يؤخر النظام الأذان، خاصة عندما يكون الهاتف خاملاً."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showExactAlarmPrompt = false
                    openExactAlarmAccess(context)
                }) { Text("تفعيل التنبيهات الدقيقة") }
            },
            dismissButton = {
                TextButton(onClick = { showExactAlarmPrompt = false }) { Text("لاحقاً") }
            }
        )
    }
}

private fun maybePromptForExactAlarms(context: android.content.Context, showPrompt: (Boolean) -> Unit) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val prefs = context.getSharedPreferences("inshirah_first_run", android.content.Context.MODE_PRIVATE)
    if (prefs.getBoolean("exact_alarm_prompt_checked", false)) return
    prefs.edit().putBoolean("exact_alarm_prompt_checked", true).apply()
    val manager = context.getSystemService(AlarmManager::class.java)
    if (!manager.canScheduleExactAlarms()) showPrompt(true)
}

private fun openExactAlarmAccess(context: android.content.Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
        data = Uri.parse("package:${context.packageName}")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}

@Composable
private fun BrandTopBar(currentTitle: String, onMenu: () -> Unit) {
    // The logo turns once when the section changes, instead of pulsing forever.
    val turn = remember { Animatable(0f) }
    LaunchedEffect(currentTitle) {
        turn.snapTo(-90f)
        turn.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow))
    }
    androidx.compose.material3.Surface(color = BrandPalette.Black) {
        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 18.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onMenu) {
                Icon(Icons.Filled.Menu, contentDescription = "القائمة", tint = BrandPalette.White)
            }
            Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                Text("إنشراح", color = BrandPalette.White, fontSize = 22.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Serif, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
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
                Text("إ", color = BrandPalette.White, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            }
        }
    }
}
