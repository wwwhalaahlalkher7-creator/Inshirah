package com.inshirah.app.features.prayer

import android.Manifest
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
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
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
import com.inshirah.app.core.location.CurrentLocationProvider
import com.inshirah.app.data.preferences.PrayerSettings
import com.inshirah.app.data.preferences.SettingsRepository
import com.inshirah.app.domain.prayer.HighLatitudePolicy
import com.inshirah.app.domain.prayer.Madhab
import com.inshirah.app.domain.prayer.Method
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
    var showManualDialog by remember { mutableStateOf(false) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(60_000L)
        }
    }

    val locationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            scope.launch {
                locationBusy = true
                try {
                    val location = CurrentLocationProvider.getCurrent(context)
                    if (location != null) {
                        repository.updateLocation(location.latitude, location.longitude, "الموقع الحالي")
                        Alarms.scheduleNext(context)
                        locationMessage = "تم تحديث موقعك بقراءة جديدة من الجهاز."
                    } else {
                        locationMessage = "لم يتمكن الهاتف من الحصول على قراءة حديثة. تحقق من تشغيل خدمات الموقع أو أدخل الإحداثيات يدوياً."
                    }
                } catch (_: Exception) {
                    locationMessage = "تعذّر حفظ الموقع. يمكنك إدخاله يدوياً."
                } finally {
                    locationBusy = false
                }
            }
        } else {
            locationMessage = "لم تمنح إذن الموقع. يمكنك إدخال موقعك يدوياً دون إنترنت."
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

        DarkCard {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionTitle("موقعك", settings.locationName.ifBlank { if (settings.locationConfigured) "موقع محفوظ" else "لم يتم تحديد الموقع" })
                if (settings.locationConfigured) {
                    Text("${formatCoordinate(settings.latitude)}, ${formatCoordinate(settings.longitude)}", color = BrandPalette.SoftWhite, fontSize = 13.sp)
                } else {
                    MutedNote("لن يعرض إنشراح مواقيت افتراضية قد تكون خاطئة. حدّد موقعك لبدء الحساب.")
                }
                GradientActionButton(
                    text = if (locationBusy) "جارٍ تحديد الموقع…" else "استخدام موقعي الحالي",
                    onClick = {
                        locationPermission.launch(arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        ))
                    }
                )
                TextButton(onClick = { showManualDialog = true }) { Text("إدخال الموقع يدوياً", color = BrandPalette.GradientEnd) }
                if (settings.locationConfigured) {
                    TextButton(onClick = {
                        scope.launch {
                            repository.clearLocation()
                            Alarms.scheduleNext(context)
                            locationMessage = "تم حذف الموقع المحفوظ من الجهاز."
                        }
                    }) { Text("حذف الموقع المحفوظ", color = BrandPalette.Muted) }
                }
                if (locationMessage.isNotBlank()) MutedNote(locationMessage)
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

        DarkCard {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionTitle("إعدادات الحساب")
                SettingDropdown(
                    title = "طريقة حساب المواقيت",
                    selected = settings.method.label,
                    options = Method.values().map { it to it.label },
                    onSelected = { selected ->
                        scope.launch { repository.updateMethod(selected); Alarms.scheduleNext(context) }
                    }
                )
                Text("طريقة حساب العصر", color = BrandPalette.SoftWhite, fontSize = 13.sp)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Madhab.values().forEach { madhab ->
                        FilterChip(
                            selected = settings.madhab == madhab,
                            onClick = { scope.launch { repository.updateMadhab(madhab); Alarms.scheduleNext(context) } },
                            label = { Text(madhab.label) },
                            colors = chipColors()
                        )
                    }
                }
                Text("معالجة خطوط العرض المرتفعة", color = BrandPalette.SoftWhite, fontSize = 13.sp)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    HighLatitudePolicy.values().forEach { policy ->
                        FilterChip(
                            selected = settings.highLatitudePolicy == policy,
                            onClick = { scope.launch { repository.updateHighLatitudePolicy(policy); Alarms.scheduleNext(context) } },
                            label = { Text(policy.label) },
                            colors = chipColors()
                        )
                    }
                }
                MutedNote("يعرض إنشراح الأوقات حسب المنطقة الزمنية المضبوطة على الهاتف؛ اتركها تلقائية لتطابق موقعك. وقد تختلف النتائج دقائق عن التقويم المحلي، خصوصاً أم القرى في رمضان حيث قد تعتمد الجهات الرسمية تعديلاً إضافياً للعشاء.")
            }
        }

        NotificationSettingsCard(settings = settings, repository = repository)
    }

    if (showManualDialog) {
        ManualLocationDialog(
            initialName = settings.locationName,
            initialLatitude = if (settings.locationConfigured) settings.latitude.toString() else "",
            initialLongitude = if (settings.locationConfigured) settings.longitude.toString() else "",
            onDismiss = { showManualDialog = false },
            onSave = { name, latitude, longitude ->
                scope.launch {
                    repository.updateLocation(latitude, longitude, name)
                    Alarms.scheduleNext(context)
                    locationMessage = "تم حفظ الموقع محلياً."
                    showManualDialog = false
                }
            }
        )
    }
}

@Composable
private fun chipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = BrandPalette.SelectedSurface,
    selectedLabelColor = BrandPalette.GradientEnd,
    labelColor = BrandPalette.White
)

@Composable
private fun SettingDropdown(
    title: String,
    selected: String,
    options: List<Pair<Method, String>>,
    onSelected: (Method) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, color = BrandPalette.SoftWhite, fontSize = 13.sp)
        Box {
            TextButton(onClick = { expanded = true }) { Text(selected, color = BrandPalette.GradientEnd) }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { (value, label) ->
                    DropdownMenuItem(
                        text = { Text(label) },
                        onClick = { expanded = false; onSelected(value) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ManualLocationDialog(
    initialName: String,
    initialLatitude: String,
    initialLongitude: String,
    onDismiss: () -> Unit,
    onSave: (String, Double, Double) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var latitude by remember { mutableStateOf(initialLatitude) }
    var longitude by remember { mutableStateOf(initialLongitude) }
    var error by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إدخال الموقع يدوياً") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم المدينة أو الموقع") }, singleLine = true)
                OutlinedTextField(
                    value = latitude, onValueChange = { latitude = it },
                    label = { Text("خط العرض (Latitude)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                OutlinedTextField(
                    value = longitude, onValueChange = { longitude = it },
                    label = { Text("خط الطول (Longitude)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                if (error.isNotBlank()) Text(error, color = BrandPalette.GradientEnd, fontSize = 12.sp)
                Text("تبقى الإحداثيات على جهازك ولا تُرسل إلى خادم.", color = BrandPalette.Muted, fontSize = 12.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val lat = latitude.trim().replace(',', '.').toDoubleOrNull()
                val lon = longitude.trim().replace(',', '.').toDoubleOrNull()
                if (lat == null || lon == null || !lat.isFinite() || !lon.isFinite() || lat !in -90.0..90.0 || lon !in -180.0..180.0) {
                    error = "أدخل إحداثيات صحيحة: العرض من -90 إلى 90 والطول من -180 إلى 180."
                } else onSave(name.trim().ifBlank { "موقع مخصص" }, lat, lon)
            }) { Text("حفظ", color = BrandPalette.GradientEnd) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
private fun LiveQiblaCompass(bearing: Float, latitude: Double, longitude: Double) {
    val azimuth = rememberDeviceAzimuth(latitude, longitude)
    val relative = azimuth?.let { normalizeDegrees(bearing - it) }
    // Unwrap the angle so the needle takes the short way across 0°/360°.
    val heading = remember { floatArrayOf(0f) }
    relative?.let { heading[0] += ((it - heading[0]) % 360f + 540f) % 360f - 180f }
    val needle by animateFloatAsState(heading[0], spring(stiffness = Spring.StiffnessLow), label = "qibla")
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(230.dp)) {
            Canvas(Modifier.size(220.dp)) {
                drawCircle(BrandPalette.Black)
                drawCircle(BrandPalette.GradientStart, style = Stroke(width = 5.dp.toPx()))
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
                        tint = BrandPalette.GradientEnd,
                        modifier = Modifier.size(58.dp).graphicsLayer { rotationZ = needle }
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
private fun formatCoordinate(value: Double): String = String.format(Locale.US, "%.5f", value)
