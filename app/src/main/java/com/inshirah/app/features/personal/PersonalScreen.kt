package com.inshirah.app.features.personal

import android.app.DatePickerDialog
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.inshirah.app.core.designsystem.AccentLabel
import com.inshirah.app.core.designsystem.BrandPalette
import com.inshirah.app.core.designsystem.DarkCard
import com.inshirah.app.core.designsystem.GradientActionButton
import com.inshirah.app.core.designsystem.MutedNote
import com.inshirah.app.core.designsystem.ScreenHeading
import com.inshirah.app.core.designsystem.ScreenPage
import com.inshirah.app.core.designsystem.SectionTitle
import com.inshirah.app.data.repository.PersonalRepository
import com.inshirah.app.data.repository.PersonalVaultState
import com.inshirah.app.data.security.PersonalLockRepository
import com.inshirah.app.data.security.PersonalLockSettings
import com.inshirah.app.data.security.PinVerificationResult
import com.inshirah.app.domain.personal.PeriodRecord
import com.inshirah.app.domain.personal.PersonalPinRules
import com.inshirah.app.domain.personal.PersonalRecords
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

private val arabicDateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale("ar"))
private fun formatDay(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).format(arabicDateFormatter)

private enum class PinDialogMode { ENABLE, CHANGE, DISABLE }

private tailrec fun Context.findComponentActivity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.findComponentActivity()
    else -> null
}

@Composable
fun PersonalScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycle = remember(context) { context.findComponentActivity()?.lifecycle }
    val repository = remember(context) { PersonalRepository(context) }
    val lockRepository = remember(context) { PersonalLockRepository(context) }
    val lockSettings by lockRepository.settings.collectAsState(initial = PersonalLockSettings())
    var unlocked by remember { mutableStateOf(false) }
    var storageError by remember { mutableStateOf<String?>(null) }
    var pinDialogMode by remember { mutableStateOf<PinDialogMode?>(null) }
    var pinDialogError by remember { mutableStateOf<String?>(null) }
    var pinDialogBusy by remember { mutableStateOf(false) }
    var periodToDelete by remember { mutableStateOf<Long?>(null) }
    val canReadPersonalRecords = !lockSettings.isLoading && !lockSettings.hasStorageError &&
        (!lockSettings.enabled || unlocked)
    val personalStateFlow = remember(repository, canReadPersonalRecords) {
        if (canReadPersonalRecords) repository.state else flowOf(PersonalVaultState())
    }
    val state by personalStateFlow.collectAsState(initial = PersonalVaultState())
    val scope = rememberCoroutineScope()

    // Leaving the private tab or sending the app to the background locks the personal area again.
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                unlocked = false
                pinDialogMode = null
                pinDialogError = null
                pinDialogBusy = false
                periodToDelete = null
                storageError = null
            }
        }
        lifecycle?.addObserver(observer)
        onDispose {
            lifecycle?.removeObserver(observer)
            unlocked = false
            pinDialogMode = null
            pinDialogError = null
            pinDialogBusy = false
            periodToDelete = null
        }
    }

    ScreenPage(modifier.verticalScroll(rememberScrollState())) {
        ScreenHeading("مساحتك الشخصية", "متابعة خاصة تُحفظ مشفّرة على هذا الجهاز")

        when {
            lockSettings.isLoading -> MutedNote("جارٍ التحقق من إعدادات قفل الخصوصية…")
            lockSettings.hasStorageError -> MutedNote("تعذّر قراءة إعدادات قفل الخصوصية. تم إيقاف عرض القسم حتى لا تُتجاوز الحماية.")
            lockSettings.enabled && !unlocked -> PersonalUnlockPanel(
                lockSettings = lockSettings,
                onVerify = { pin ->
                    storageError = null
                    scope.launch {
                        when (val result = runCatching { lockRepository.verifyPin(pin) }.getOrElse {
                            storageError = "تعذّر التحقق من الرمز باستخدام Android Keystore. لم يتم تغيير بياناتك."
                            PinVerificationResult.Unavailable
                        }) {
                            PinVerificationResult.Unlocked, PinVerificationResult.NotConfigured -> {
                                unlocked = true
                                storageError = null
                            }
                            is PinVerificationResult.Invalid -> storageError = if (result.remainingLockMillis > 0) {
                                "محاولات كثيرة. انتظري ${((result.remainingLockMillis + 999) / 1000)} ثانية قبل المحاولة مجدداً."
                            } else "الرمز غير صحيح."
                            is PinVerificationResult.Locked -> storageError = "القفل المؤقت نشط. انتظري ${((result.remainingLockMillis + 999) / 1000)} ثانية."
                            PinVerificationResult.Unavailable -> storageError = "تعذّر الوصول إلى مفتاح PIN في Android Keystore. لم يتم تجاوز الحماية أو تعديل السجل."
                        }
                    }
                },
                externalError = storageError
            )
            else -> {
                PersonalPrivacyCard(
                    enabled = lockSettings.enabled,
                    onEnable = { pinDialogError = null; pinDialogMode = PinDialogMode.ENABLE },
                    onChange = { pinDialogError = null; pinDialogMode = PinDialogMode.CHANGE },
                    onDisable = { pinDialogError = null; pinDialogMode = PinDialogMode.DISABLE }
                )

                when {
                    state.isLoading -> MutedNote("جارٍ تحميل بياناتك الشخصية…")
                    state.hasError || state.records == null -> {
                        MutedNote("تعذّر فك تشفير بيانات المتابعة. لم نحذف السجل أو نعيد تهيئته؛ لا تحذف بيانات التطبيق قبل استعادة الوصول إلى مفتاح الجهاز.")
                    }
                    else -> PersonalDashboard(
                        records = state.records!!,
                        repository = repository,
                        onError = { storageError = it },
                        onDeletePeriod = { periodToDelete = it }
                    )
                }

                storageError?.let { message ->
                    MutedNote(message)
                    TextButton(onClick = { storageError = null }) { Text("إخفاء الرسالة", color = BrandPalette.GradientEnd) }
                }
                MutedNote("سجل الدورة وأيام قضاء الصيام مشفّران باستخدام AES-256-GCM ومفتاح محفوظ في Android Keystore. لا تُرسل هذه البيانات إلى خادم.")
                MutedNote("رمز PIN يحجب الوصول إلى هذا القسم داخل التطبيق، بينما يستمر تشفير السجلات مستقلاً. لا يُعد بديلاً عن قفل الجهاز أو حماية نظام تشغيل مخترق.")
                MutedNote("التوقعات تقريبية ولا تُعد تشخيصاً طبياً أو حكماً شرعياً. أدخلي أيام القضاء يدوياً؛ لا يستنتج التطبيق وجوب القضاء من مدة الدورة.")
            }
        }
    }

    if (!lockSettings.isLoading && !lockSettings.hasStorageError && (!lockSettings.enabled || unlocked)) {
        pinDialogMode?.let { mode ->
        PinSettingsDialog(
            mode = mode,
            error = pinDialogError,
            busy = pinDialogBusy,
            onDismiss = {
                if (!pinDialogBusy) {
                    pinDialogMode = null
                    pinDialogError = null
                }
            },
            onSubmit = { currentPin, newPin, confirmation ->
                pinDialogError = null
                if (mode != PinDialogMode.DISABLE && newPin != confirmation) {
                    pinDialogError = "تأكيد الرمز غير مطابق."
                } else {
                    val normalized = if (mode == PinDialogMode.DISABLE) null else runCatching {
                        PersonalPinRules.normalize(newPin)
                    }.getOrElse {
                        pinDialogError = "أدخلي ستة أرقام للرمز الجديد."
                        null
                    }
                    if (mode == PinDialogMode.DISABLE || normalized != null) {
                        scope.launch {
                            pinDialogBusy = true
                            val outcome = runCatching {
                                when (mode) {
                                    PinDialogMode.ENABLE -> {
                                        lockRepository.setupPin(normalized!!)
                                        true
                                    }
                                    PinDialogMode.CHANGE -> lockRepository.changePin(currentPin, normalized!!)
                                    PinDialogMode.DISABLE -> lockRepository.disablePin(currentPin)
                                }
                            }
                            pinDialogBusy = false
                            outcome.onSuccess { success ->
                                if (success) {
                                    pinDialogMode = null
                                    pinDialogError = null
                                    unlocked = true
                                } else {
                                    pinDialogError = "الرمز الحالي غير صحيح أو أن القفل المؤقت ما زال نشطاً."
                                }
                            }.onFailure {
                                pinDialogError = it.message ?: "تعذّر حفظ إعدادات الحماية."
                            }
                        }
                    }
                }
            }
        )
        }
    }

    periodToDelete?.let { startEpochDay ->
        AlertDialog(
            onDismissRequest = { periodToDelete = null },
            title = { Text("حذف سجل الدورة؟") },
            text = { Text("سيُحذف السجل المحدد من هذا الجهاز. لا يمكن التراجع عن هذه العملية.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        runCatching { repository.deletePeriod(startEpochDay) }
                            .onFailure { storageError = it.message ?: "تعذّر حذف السجل." }
                        periodToDelete = null
                    }
                }) { Text("حذف", color = BrandPalette.GradientEnd) }
            },
            dismissButton = { TextButton(onClick = { periodToDelete = null }) { Text("إلغاء") } }
        )
    }
}

@Composable
private fun PersonalPrivacyCard(
    enabled: Boolean,
    onEnable: () -> Unit,
    onChange: () -> Unit,
    onDisable: () -> Unit
) {
    DarkCard {
        Column(Modifier.fillMaxWidth().padding(17.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionTitle("قفل الخصوصية")
            if (enabled) {
                AccentLabel("قفل PIN مفعّل")
                Text("سيُطلب الرمز عند فتح هذا القسم وبعد مغادرة التطبيق أو الانتقال إلى قسم آخر.", color = BrandPalette.White, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onChange) { Text("تغيير الرمز") }
                    TextButton(onClick = onDisable) { Text("تعطيل القفل", color = BrandPalette.GradientEnd) }
                }
            } else {
                Text("يمكنك إضافة رمز من ستة أرقام لمنع فتح المتابعة الشخصية دون إذنك.", color = BrandPalette.White, fontSize = 13.sp)
                GradientActionButton("تفعيل قفل PIN", onClick = onEnable)
            }
        }
    }
}

@Composable
private fun PersonalUnlockPanel(
    lockSettings: PersonalLockSettings,
    onVerify: (String) -> Unit,
    externalError: String?
) {
    var pin by remember { mutableStateOf("") }
    var secondsRemaining by remember { mutableStateOf(0L) }
    LaunchedEffect(lockSettings.lockedUntilEpochMillis) {
        while (true) {
            secondsRemaining = ((lockSettings.lockedUntilEpochMillis - System.currentTimeMillis()).coerceAtLeast(0L) + 999) / 1000
            if (secondsRemaining <= 0L) break
            delay(1_000)
        }
    }
    DarkCard {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            SectionTitle("القسم محمي")
            Text("أدخلي رمز PIN المكوّن من ستة أرقام لعرض سجلاتك الشخصية.", color = BrandPalette.White)
            OutlinedTextField(
                value = pin,
                onValueChange = { value -> pin = value.filter(Char::isDigit).take(PersonalPinRules.PIN_LENGTH) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                label = { Text("رمز PIN") }
            )
            if (lockSettings.failedAttempts > 0) MutedNote("محاولات غير صحيحة: ${lockSettings.failedAttempts}")
            externalError?.let { MutedNote(it) }
            if (secondsRemaining > 0) MutedNote("يمكنك المحاولة بعد $secondsRemaining ثانية.")
            GradientActionButton(
                "فتح المتابعة الشخصية",
                onClick = { onVerify(pin) },
                enabled = pin.length == PersonalPinRules.PIN_LENGTH && secondsRemaining == 0L
            )
            MutedNote("إذا فقدت الرمز فلن يستطيع التطبيق تجاوزه من دون معرفة الرمز الحالي؛ احتفظي به في مكان آمن.")
        }
    }
}

@Composable
private fun PinSettingsDialog(
    mode: PinDialogMode,
    error: String?,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (currentPin: String, newPin: String, confirmation: String) -> Unit
) {
    var currentPin by remember(mode) { mutableStateOf("") }
    var newPin by remember(mode) { mutableStateOf("") }
    var confirmation by remember(mode) { mutableStateOf("") }
    val title = when (mode) {
        PinDialogMode.ENABLE -> "إنشاء رمز PIN"
        PinDialogMode.CHANGE -> "تغيير رمز PIN"
        PinDialogMode.DISABLE -> "تعطيل قفل PIN"
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (mode != PinDialogMode.ENABLE) {
                    OutlinedTextField(
                        value = currentPin,
                        onValueChange = { currentPin = it.filter(Char::isDigit).take(PersonalPinRules.PIN_LENGTH) },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        label = { Text("الرمز الحالي") }
                    )
                }
                if (mode != PinDialogMode.DISABLE) {
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { newPin = it.filter(Char::isDigit).take(PersonalPinRules.PIN_LENGTH) },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        label = { Text("الرمز الجديد — 6 أرقام") }
                    )
                    OutlinedTextField(
                        value = confirmation,
                        onValueChange = { confirmation = it.filter(Char::isDigit).take(PersonalPinRules.PIN_LENGTH) },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        label = { Text("تأكيد الرمز") }
                    )
                }
                error?.let { Text(it, color = BrandPalette.GradientEnd, fontSize = 12.sp) }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !busy && (mode == PinDialogMode.ENABLE || currentPin.length == PersonalPinRules.PIN_LENGTH) &&
                    (mode == PinDialogMode.DISABLE || (newPin.length == PersonalPinRules.PIN_LENGTH && confirmation.length == PersonalPinRules.PIN_LENGTH)),
                onClick = { onSubmit(currentPin, newPin, confirmation) }
            ) { Text(if (busy) "جارٍ الحفظ…" else "تأكيد", color = BrandPalette.GradientEnd) }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text("إلغاء") } }
    )
}

@Composable
private fun PersonalDashboard(
    records: PersonalRecords,
    repository: PersonalRepository,
    onError: (String) -> Unit,
    onDeletePeriod: (Long) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var currentMonth by remember { mutableStateOf(YearMonth.now()) }
    val today = LocalDate.now()

    DarkCard {
        Column(Modifier.fillMaxWidth().padding(17.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionTitle("متابعة الدورة")
            if (records.isPeriodActive) {
                val activePeriod = records.periods.lastOrNull { it.endEpochDay == null }
                activePeriod?.let { active ->
                    AccentLabel("تسجيل نشط")
                    Text(
                        "الدورة مسجلة منذ ${(today.toEpochDay() - active.startEpochDay + 1).coerceAtLeast(1)} يوم",
                        color = BrandPalette.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                    MutedNote("تذكيرات الصلاة تتبع حالة التسجيل الحالية. يمكنك إنهاء التسجيل بتاريخ تختارينه.")
                    GradientActionButton("تسجيل انتهاء الدورة", onClick = {
                        showDatePicker(context, today, minDate = LocalDate.ofEpochDay(active.startEpochDay)) { selected ->
                            scope.launch {
                                runCatching { repository.endPeriod(selected) }
                                    .onFailure { onError(it.message ?: "تعذّر إنهاء السجل.") }
                            }
                        }
                    })
                }
            } else {
                Text("لا يوجد تسجيل دورة نشط حالياً.", color = BrandPalette.White)
                GradientActionButton("تسجيل بداية اليوم", onClick = {
                    scope.launch {
                        runCatching { repository.startPeriod(today) }
                            .onFailure { onError(it.message ?: "تعذّر بدء التسجيل.") }
                    }
                })
            }
            TextButton(onClick = {
                showDatePicker(context, today) { start ->
                    showDatePicker(context, today, minDate = start) { end ->
                        scope.launch {
                            runCatching { repository.addCompletedPeriod(start, end) }
                                .onFailure { onError(it.message ?: "تعذّر إضافة السجل السابق. تحققي من عدم تداخله مع سجل آخر.") }
                        }
                    }
                }
            }) { Text("إضافة سجل سابق بالتواريخ", color = BrandPalette.GradientEnd) }
        }
    }

    CycleCalendarCard(records, currentMonth, onPrevious = { currentMonth = currentMonth.minusMonths(1) }, onNext = { currentMonth = currentMonth.plusMonths(1) })

    DarkCard {
        Column(Modifier.fillMaxWidth().padding(17.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionTitle("السجلات السابقة", trailing = "${records.periods.size} سجل")
            if (records.periods.isEmpty()) {
                MutedNote("ستظهر هنا السجلات التي تسجلينها.")
            } else {
                records.periods.sortedByDescending { it.startEpochDay }.forEach { period ->
                    PeriodHistoryRow(
                        period = period,
                        onEditStart = {
                            val maxDate = period.endEpochDay?.let(LocalDate::ofEpochDay) ?: today
                            showDatePicker(context, LocalDate.ofEpochDay(period.startEpochDay), maxDate = maxDate) { selected ->
                                scope.launch {
                                    runCatching {
                                        repository.updatePeriod(
                                            period.startEpochDay,
                                            PeriodRecord(selected.toEpochDay(), period.endEpochDay)
                                        )
                                    }.onFailure { onError(it.message ?: "تعذّر تعديل تاريخ البداية.") }
                                }
                            }
                        },
                        onEditEnd = if (period.endEpochDay == null) null else ({
                            showDatePicker(
                                context,
                                LocalDate.ofEpochDay(period.endEpochDay),
                                minDate = LocalDate.ofEpochDay(period.startEpochDay)
                            ) { selected ->
                                scope.launch {
                                    runCatching {
                                        repository.updatePeriod(
                                            period.startEpochDay,
                                            PeriodRecord(period.startEpochDay, selected.toEpochDay())
                                        )
                                    }.onFailure { onError(it.message ?: "تعذّر تعديل تاريخ النهاية.") }
                                }
                            }
                        }),
                        onDelete = { onDeletePeriod(period.startEpochDay) }
                    )
                }
            }
        }
    }

    DarkCard {
        Column(Modifier.fillMaxWidth().padding(17.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionTitle("قضاء الصيام")
            AnimatedContent(records.qadaDays, label = "qada") { days ->
                Text("$days يوم متبقٍ", color = BrandPalette.GradientEnd, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    scope.launch { runCatching { repository.adjustQada(1) }.onFailure { onError(it.message ?: "تعذّر تحديث الرصيد.") } }
                }) { Text("+ يوم مستحق") }
                OutlinedButton(
                    enabled = records.qadaDays > 0,
                    onClick = {
                        scope.launch { runCatching { repository.adjustQada(-1) }.onFailure { onError(it.message ?: "تعذّر تحديث الرصيد.") } }
                    }
                ) { Text("قضاء يوم") }
            }
            SectionTitle("سجل التعديلات", trailing = "${records.qadaHistory.size}")
            if (records.qadaHistory.isEmpty()) {
                MutedNote("يبدأ سجل الحركات من هذا الإصدار. الرصيد القديم محفوظ، لكنه لا يملك تفاصيل تاريخية سابقة.")
            } else {
                records.qadaHistory.asReversed().take(6).forEach { entry ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(if (entry.delta > 0) "إضافة أيام مستحقة" else "تسجيل أيام مقضية", color = BrandPalette.White, fontSize = 13.sp)
                        Text("${if (entry.delta > 0) "+" else ""}${entry.delta} • ${formatDay(entry.dateEpochDay)}", color = BrandPalette.GradientEnd, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun CycleCalendarCard(
    records: PersonalRecords,
    month: YearMonth,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    val today = LocalDate.now()
    val todayEpoch = today.toEpochDay()
    val estimate = records.cycleEstimate()
    val offset = (month.atDay(1).dayOfWeek.value + 1) % 7 // Saturday is the first column.
    val totalCells = ((offset + month.lengthOfMonth() + 6) / 7) * 7
    val days = (0 until totalCells).map { index ->
        val dayNumber = index - offset + 1
        if (dayNumber in 1..month.lengthOfMonth()) month.atDay(dayNumber) else null
    }
    val weekdayLabels = listOf("س", "ح", "ن", "ث", "ر", "خ", "ج")

    DarkCard {
        Column(Modifier.fillMaxWidth().padding(17.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionTitle("تقويم الدورة")
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = onPrevious) { Text("‹ السابق", color = BrandPalette.GradientEnd) }
                Text(month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale("ar"))), color = BrandPalette.White, fontWeight = FontWeight.Bold)
                TextButton(onClick = onNext) { Text("التالي ›", color = BrandPalette.GradientEnd) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                weekdayLabels.forEach { label ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(label, color = BrandPalette.Muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            days.chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    week.forEach { date ->
                        if (date == null) {
                            Spacer(Modifier.weight(1f).aspectRatio(1f))
                        } else {
                            val epoch = date.toEpochDay()
                            val isPeriodDay = records.periods.any { period ->
                                epoch >= period.startEpochDay && epoch <= (period.endEpochDay ?: todayEpoch)
                            }
                            val isPredicted = !isPeriodDay && estimate != null &&
                                epoch in estimate.windowStartEpochDay..estimate.windowEndEpochDay
                            val fill = when {
                                isPeriodDay -> BrandPalette.GradientEnd
                                isPredicted -> BrandPalette.SelectedSurface
                                else -> Color.Transparent
                            }
                            Box(
                                Modifier.weight(1f).aspectRatio(1f).padding(1.dp)
                                    .clip(CircleShape)
                                    .background(fill)
                                    .then(if (date == today) Modifier.border(1.dp, BrandPalette.GradientStart, CircleShape) else Modifier),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    date.dayOfMonth.toString(),
                                    color = if (isPeriodDay) BrandPalette.Black else BrandPalette.White,
                                    fontSize = 12.sp,
                                    fontWeight = if (date == today || isPeriodDay || isPredicted) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                CalendarLegend(BrandPalette.GradientEnd, "مسجل")
                CalendarLegend(BrandPalette.SelectedSurface, "توقع تقريبي")
                CalendarLegend(BrandPalette.GradientStart, "اليوم", outlined = true)
            }
            if (estimate != null) {
                Text("متوسط الفاصل المسجل: ${estimate.averageDays} يوماً • نافذة تقريبية ±${estimate.spreadDays} يوم", color = BrandPalette.White, fontSize = 12.sp)
                MutedNote("التوقع مستند إلى ${estimate.sampleCount} فواصل مسجلة، وقد يختلف عن الموعد الفعلي.")
            } else {
                MutedNote("أضيفي ثلاثة تواريخ بداية على الأقل حتى يعرض التطبيق تقديراً مبنياً على سجلّك، بدلاً من افتراض دورة ثابتة.")
            }
        }
    }
}

@Composable
private fun CalendarLegend(color: Color, label: String, outlined: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            Modifier.size(9.dp).clip(CircleShape)
                .background(if (outlined) Color.Transparent else color)
                .then(if (outlined) Modifier.border(1.dp, color, CircleShape) else Modifier)
        )
        Text(label, color = BrandPalette.Muted, fontSize = 10.sp)
    }
}

@Composable
private fun PeriodHistoryRow(
    period: PeriodRecord,
    onEditStart: () -> Unit,
    onEditEnd: (() -> Unit)?,
    onDelete: () -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            "${formatDay(period.startEpochDay)}  —  ${period.endEpochDay?.let(::formatDay) ?: "مستمرة"}",
            color = BrandPalette.White,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp
        )
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            TextButton(onClick = onEditStart) { Text("تعديل البداية", color = BrandPalette.GradientEnd, fontSize = 11.sp) }
            if (onEditEnd != null) TextButton(onClick = onEditEnd) { Text("تعديل النهاية", color = BrandPalette.GradientEnd, fontSize = 11.sp) }
            TextButton(onClick = onDelete) { Text("حذف", color = BrandPalette.Muted, fontSize = 11.sp) }
        }
    }
}

private fun showDatePicker(
    context: Context,
    initialDate: LocalDate,
    minDate: LocalDate? = null,
    maxDate: LocalDate = LocalDate.now(),
    onDateSelected: (LocalDate) -> Unit
) {
    val safeInitial = initialDate.coerceIn(minDate ?: LocalDate.of(1900, 1, 1), maxDate)
    val dialog = DatePickerDialog(
        context,
        { _, year, month, day -> onDateSelected(LocalDate.of(year, month + 1, day)) },
        safeInitial.year,
        safeInitial.monthValue - 1,
        safeInitial.dayOfMonth
    )
    dialog.datePicker.maxDate = maxDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    minDate?.let { dialog.datePicker.minDate = it.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() }
    dialog.show()
}
