package com.inshirah.app.features.prayer

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.inshirah.app.core.location.LocationSync
import android.app.Activity
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.GeomagneticField
import android.view.Surface
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import com.inshirah.app.core.designsystem.BrandIcons
import com.inshirah.app.core.designsystem.BrandPalette
import com.inshirah.app.core.designsystem.DarkCard
import com.inshirah.app.core.designsystem.GradientActionButton
import com.inshirah.app.core.designsystem.MutedNote
import com.inshirah.app.core.designsystem.ScreenHeading
import com.inshirah.app.core.designsystem.ScreenPage
import com.inshirah.app.core.designsystem.SectionTitle
import com.inshirah.app.data.preferences.PrayerSettings
import com.inshirah.app.data.preferences.SettingsRepository
import com.inshirah.app.domain.prayer.PrayerCalc
import com.inshirah.app.domain.schedule.Kind
import com.inshirah.app.domain.schedule.Schedule
import com.inshirah.app.notifications.Alarms
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private fun clock(millis: Long) = SimpleDateFormat("hh:mm a", Locale("ar")).format(Date(millis))

@Composable
fun PrayerScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val repository = remember(context) { SettingsRepository(context) }
    val settings by repository.settings.collectAsState(initial = PrayerSettings())
    val scope = rememberCoroutineScope()
    var locationBusy by remember { mutableStateOf(false) }
    var locationMessage by remember { mutableStateOf("") }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(60_000L)
        }
    }

    var granted by remember { mutableStateOf(LocationSync.hasPermission(context)) }
    val locationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted = LocationSync.hasPermission(context) }

    // Opening this screen (compass) asks for a fresh fix if the saved one is over an hour old.
    LaunchedEffect(granted) {
        if (granted) {
            locationBusy = true
            LocationSync.refresh(context, 60 * 60 * 1000L)
            locationBusy = false
        }
    }

    val todayEvents = remember(settings, now / 60_000L) {
        Schedule.eventsFor(0, settings, now).filter { it.kind != Kind.ADHKAR }
    }
    val qiblaBearing = remember(settings) {
        if (settings.locationConfigured) PrayerCalc.qibla(settings.latitude, settings.longitude).roundToInt() else null
    }

    ScreenPage(modifier.verticalScroll(rememberScrollState())) {
        ScreenHeading("الصلاة والقبلة", "مواقيت محلية دقيقة وبوصلة تعمل دون اتصال")

        if (!granted || !settings.locationConfigured) {
            DarkCard {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle("موقعك")
                    MutedNote(
                        if (locationBusy) "جارٍ تحديد موقعك…"
                        else "نحتاج موقعك التقريبي لحساب المواقيت والقبلة. يبقى على جهازك. تأكد من تشغيل خدمة الموقع."
                    )
                    GradientActionButton(text = "تحديد موقعي", onClick = {
                        if (LocationSync.hasPermission(context)) {
                            scope.launch { LocationSync.refresh(context, 0L, force = true) }
                        } else {
                            locationPermission.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION))
                        }
                    })
                    if (!granted) TextButton(onClick = {
                        context.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                        )
                    }) { Text("فتح إذن الموقع من إعدادات الهاتف", color = BrandPalette.GradientEnd) }
                }
            }
        }

        DarkCard {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionTitle("مواقيت اليوم", "${todayEvents.size.coerceAtMost(6)} مواقيت محسوبة")
                if (!settings.locationConfigured) {
                    MutedNote("حدد الموقع أولاً لعرض المواقيت الصحيحة لمدينتك.")
                } else if (todayEvents.isEmpty()) {
                    MutedNote("تعذّر حساب الشروق أو الغروب لهذا الموقع في هذا التاريخ. قواعد خطوط العرض تضبط الفجر والعشاء عند توفر الشروق والغروب؛ راجع الإحداثيات أو تقويماً محلياً معتمداً.")
                } else {
                    todayEvents.forEach { event ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                .background(BrandPalette.Black).padding(horizontal = 12.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(event.name, color = BrandPalette.White, fontWeight = FontWeight.Medium)
                            Text(clock(event.millis), color = BrandPalette.GradientEnd, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        DarkCard {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionTitle("اتجاه القبلة", "من الشمال الحقيقي")
                if (qiblaBearing == null) {
                    MutedNote("حدد موقعك لاحتساب اتجاه القبلة.")
                } else {
                    LiveQiblaCompass(bearing = qiblaBearing.toFloat(), latitude = settings.latitude, longitude = settings.longitude)
                }
            }
        }

    }
}

@Composable
private fun LiveQiblaCompass(bearing: Float, latitude: Double, longitude: Double) {
    val azimuth = rememberDeviceAzimuth(latitude, longitude)
    val relative = azimuth?.let { normalizeDegrees(bearing - it) }
    // Unwrap the angle so the needle takes the short way across 0°/360°.
    val heading = remember { floatArrayOf(0f) }
    relative?.let { heading[0] += ((it - heading[0]) % 360f + 540f) % 360f - 180f }
    val needle by animateFloatAsState(heading[0], spring(stiffness = Spring.StiffnessLow), label = "qibla")
    // Hysteresis (enter at 4°, leave at 7°) stops the effect flickering at the edge.
    val offset = relative?.let { if (it > 180f) 360f - it else it }
    var aligned by remember { mutableStateOf(false) }
    LaunchedEffect(offset) {
        aligned = offset != null && offset <= if (aligned) 7f else 4f
    }
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(aligned) { if (aligned) haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
    val accent by animateColorAsState(if (aligned) Color(0xFF5EE6A8) else BrandPalette.GradientEnd, tween(450), label = "qibla-color")
    val wave = rememberInfiniteTransition(label = "qibla-pulse")
    val phase by wave.animateFloat(0f, 1f, infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing)), label = "phase")
    val strength by animateFloatAsState(if (aligned) 1f else 0f, tween(450), label = "pulse-strength")
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(230.dp)) {
            Canvas(Modifier.size(220.dp)) {
                if (strength > 0f) {
                    drawCircle(accent.copy(alpha = (1f - phase) * 0.45f * strength), radius = size.minDimension / 2f * (1f + 0.2f * phase))
                }
                drawCircle(BrandPalette.Black)
                drawCircle(accent, style = Stroke(width = (5f + 3f * strength).dp.toPx()))
                drawCircle(BrandPalette.SoftWhite.copy(alpha = 0.35f), radius = size.minDimension * 0.39f, style = Stroke(width = 1.dp.toPx()))
                val center = this.center
                for (index in 0 until 36) {
                    val angle = Math.toRadians(index * 10.0)
                    val outer = size.minDimension * 0.43f
                    val inner = if (index % 3 == 0) size.minDimension * 0.37f else size.minDimension * 0.40f
                    val x1 = center.x + kotlin.math.sin(angle).toFloat() * inner
                    val y1 = center.y - kotlin.math.cos(angle).toFloat() * inner
                    val x2 = center.x + kotlin.math.sin(angle).toFloat() * outer
                    val y2 = center.y - kotlin.math.cos(angle).toFloat() * outer
                    drawLine(
                        color = if (index % 3 == 0) BrandPalette.GradientEnd else BrandPalette.Muted,
                        start = androidx.compose.ui.geometry.Offset(x1, y1),
                        end = androidx.compose.ui.geometry.Offset(x2, y2),
                        strokeWidth = if (index % 3 == 0) 2.dp.toPx() else 1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("اتجاه القبلة", color = BrandPalette.SoftWhite, fontSize = 11.sp)
                if (relative != null) {
                    androidx.compose.material3.Icon(
                        imageVector = BrandIcons.QiblaArrow,
                        contentDescription = "اتجاه القبلة",
                        tint = accent,
                        modifier = Modifier.size(58.dp).graphicsLayer {
                            rotationZ = needle
                            val beat = 1f + 0.12f * strength * kotlin.math.sin(phase * Math.PI).toFloat()
                            scaleX = beat
                            scaleY = beat
                        }
                    )
                    Text("${bearing.roundToInt()}°", color = BrandPalette.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                } else {
                    Text("—", color = BrandPalette.GradientEnd, fontWeight = FontWeight.Bold, fontSize = 42.sp)
                    Text("${bearing.roundToInt()}°", color = BrandPalette.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
                Text("القبلة", color = BrandPalette.GradientEnd, fontSize = 11.sp)
            }
        }
        if (azimuth == null) {
            MutedNote("لا يتوفر مستشعر اتجاه مناسب في هذا الجهاز. استخدم الدرجة الرقمية للقبلة.")
        } else {
            Text("اتجاه الجهاز من الشمال الحقيقي: ${azimuth.roundToInt()}°", color = BrandPalette.SoftWhite, fontSize = 13.sp)
            if (aligned) Text("أنت الآن باتجاه القبلة ✓", color = accent, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text("حرّك الهاتف حتى يشير السهم نحو القبلة. قد تحتاج إلى معايرة البوصلة بتحريك الهاتف على شكل رقم 8.", color = BrandPalette.Muted, fontSize = 12.sp)
        }
        Text("زاوية القبلة من الشمال الحقيقي: ${bearing.roundToInt()}°", color = BrandPalette.GradientEnd, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun rememberDeviceAzimuth(latitude: Double, longitude: Double): Float? {
    val context = LocalContext.current
    val sensorManager = remember(context) {
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    }
    val lifecycle = (context as? ComponentActivity)?.lifecycle
    var azimuth by remember { mutableStateOf<Float?>(null) }

    DisposableEffect(sensorManager, lifecycle, latitude, longitude) {
        val rotationVector = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnetic = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        val gravityValues = FloatArray(3)
        val magneticValues = FloatArray(3)
        var hasGravity = false
        var hasMagnetic = false
        var listening = false
        azimuth = null

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val rotationMatrix = FloatArray(9)
                val valid = when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        true
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        event.values.copyInto(gravityValues)
                        hasGravity = true
                        hasGravity && hasMagnetic && SensorManager.getRotationMatrix(
                            rotationMatrix, null, gravityValues, magneticValues
                        )
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        event.values.copyInto(magneticValues)
                        hasMagnetic = true
                        hasGravity && hasMagnetic && SensorManager.getRotationMatrix(
                            rotationMatrix, null, gravityValues, magneticValues
                        )
                    }
                    else -> false
                }
                if (!valid) return

                val activity = context as? Activity
                val displayRotation = activity?.windowManager?.defaultDisplay?.rotation ?: Surface.ROTATION_0
                val axes = when (displayRotation) {
                    Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
                    Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
                    Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
                    else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
                }
                val remapped = FloatArray(9)
                if (SensorManager.remapCoordinateSystem(rotationMatrix, axes.first, axes.second, remapped)) {
                    val orientation = FloatArray(3)
                    SensorManager.getOrientation(remapped, orientation)
                    val magneticAzimuth = Math.toDegrees(orientation[0].toDouble()).toFloat()
                    val declination = GeomagneticField(
                        latitude.toFloat(), longitude.toFloat(), 0f, System.currentTimeMillis()
                    ).declination
                    azimuth = normalizeDegrees(magneticAzimuth + declination)
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        fun startListening() {
            if (listening) return
            val rotationRegistered = rotationVector?.let {
                sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI)
            } ?: false
            listening = rotationRegistered
            if (!rotationRegistered && accelerometer != null && magnetic != null) {
                val gravityRegistered = sensorManager.registerListener(
                    listener, accelerometer, SensorManager.SENSOR_DELAY_UI
                )
                val magneticRegistered = sensorManager.registerListener(
                    listener, magnetic, SensorManager.SENSOR_DELAY_UI
                )
                listening = gravityRegistered && magneticRegistered
                if (!listening) sensorManager.unregisterListener(listener)
            }
        }

        fun stopListening() {
            if (!listening) return
            sensorManager.unregisterListener(listener)
            listening = false
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> startListening()
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> stopListening()
                else -> Unit
            }
        }
        lifecycle?.addObserver(observer)
        if (lifecycle == null || lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            startListening()
        }

        onDispose {
            stopListening()
            lifecycle?.removeObserver(observer)
        }
    }
    return azimuth
}

private fun normalizeDegrees(value: Float): Float = ((value % 360f) + 360f) % 360f
