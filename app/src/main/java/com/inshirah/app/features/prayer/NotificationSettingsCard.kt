package com.inshirah.app.features.prayer

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.inshirah.app.core.designsystem.BrandPalette
import com.inshirah.app.core.designsystem.DarkCard
import com.inshirah.app.core.designsystem.MutedNote
import com.inshirah.app.core.designsystem.SectionTitle
import com.inshirah.app.data.preferences.PrayerSettings
import com.inshirah.app.data.preferences.SettingsRepository
import com.inshirah.app.notifications.Alarms
import kotlinx.coroutines.launch

@Composable
fun NotificationSettingsCard(
    settings: PrayerSettings,
    repository: SettingsRepository,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val hostActivity = remember(context) { context.findComponentActivity() }
    var notificationsAllowed by remember(context) {
        mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled())
    }
    var exactAlarmsAllowed by remember(context) {
        mutableStateOf(canScheduleExactAlarms(context))
    }
    var updateError by remember { mutableStateOf(false) }

    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsAllowed = granted || NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    DisposableEffect(hostActivity, context) {
        val lifecycle = hostActivity?.lifecycle
        if (lifecycle == null) {
            onDispose { }
        } else {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    notificationsAllowed = NotificationManagerCompat.from(context).areNotificationsEnabled()
                    exactAlarmsAllowed = canScheduleExactAlarms(context)
                    Alarms.scheduleNext(context)
                }
            }
            lifecycle.addObserver(observer)
            onDispose { lifecycle.removeObserver(observer) }
        }
    }

    fun save(change: suspend () -> Unit) {
        scope.launch {
            runCatching { change() }
                .onSuccess {
                    updateError = false
                    Alarms.scheduleNext(context)
                }
                .onFailure { updateError = true }
        }
    }

    DarkCard(modifier = modifier) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SectionTitle("التنبيهات والتذكيرات")
            MutedNote("تعمل التذكيرات محلياً دون إنترنت. يبقي إنشراح موعداً واحداً فقط مجدولاً، ثم يحدد الموعد التالي بعد وصول كل تنبيه.")

            ReminderSwitchRow("تنبيهات الصلاة", settings.prayerRemindersEnabled) {
                save { repository.updatePrayerRemindersEnabled(it) }
            }
            if (settings.prayerRemindersEnabled) {
                PrayerReminderSwitch("الفجر", settings.fajrReminderEnabled) { save { repository.updateFajrReminderEnabled(it) } }
                PrayerReminderSwitch("الظهر", settings.dhuhrReminderEnabled) { save { repository.updateDhuhrReminderEnabled(it) } }
                PrayerReminderSwitch("العصر", settings.asrReminderEnabled) { save { repository.updateAsrReminderEnabled(it) } }
                PrayerReminderSwitch("المغرب", settings.maghribReminderEnabled) { save { repository.updateMaghribReminderEnabled(it) } }
                PrayerReminderSwitch("العشاء", settings.ishaReminderEnabled) { save { repository.updateIshaReminderEnabled(it) } }
            }

            HorizontalDivider(color = BrandPalette.Divider.copy(alpha = 0.55f))
            ReminderSwitchRow("تنبيهات الأذكار", settings.adhkarRemindersEnabled) {
                save { repository.updateAdhkarRemindersEnabled(it) }
            }
            if (settings.adhkarRemindersEnabled) {
                PrayerReminderSwitch("أذكار الصباح", settings.morningAdhkarReminderEnabled) { save { repository.updateMorningAdhkarReminderEnabled(it) } }
                PrayerReminderSwitch("أذكار المساء", settings.eveningAdhkarReminderEnabled) { save { repository.updateEveningAdhkarReminderEnabled(it) } }
                PrayerReminderSwitch("أذكار النوم", settings.sleepAdhkarReminderEnabled) { save { repository.updateSleepAdhkarReminderEnabled(it) } }
            }

            HorizontalDivider(color = BrandPalette.Divider.copy(alpha = 0.55f))
            ReminderSwitchRow("صوت الإشعار", settings.notificationSoundEnabled) {
                save { repository.updateNotificationSoundEnabled(it) }
            }
            ReminderSwitchRow("الاهتزاز", settings.notificationVibrationEnabled) {
                save { repository.updateNotificationVibrationEnabled(it) }
            }
            MutedNote("يستخدم الصوت نغمة الإشعارات الافتراضية للهاتف. يمكنك اختيار نغمة مختلفة من إعدادات قنوات إنشراح في النظام.")
            MutedNote("مواعيد الأذكار الافتراضية: الصباح بعد الفجر بـ30 دقيقة، والمساء بعد العصر بـ30 دقيقة، والنوم بعد العشاء بساعة.")
            if (updateError) {
                MutedNote("تعذّر حفظ إعدادات التذكير. لم تُحذف بياناتك؛ حاول مجدداً.")
            }

            HorizontalDivider(color = BrandPalette.Divider.copy(alpha = 0.55f))
            if (Build.VERSION.SDK_INT >= 33 && !notificationsAllowed) {
                TextButton(onClick = { notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                    Text("السماح بإظهار الإشعارات", color = BrandPalette.GradientEnd)
                }
                MutedNote("لن تظهر التذكيرات حتى تسمح للتطبيق بإرسال الإشعارات.")
            } else if (!notificationsAllowed) {
                TextButton(onClick = { openAppNotificationSettings(context) }) {
                    Text("فتح إعدادات إشعارات التطبيق", color = BrandPalette.GradientEnd)
                }
            } else {
                MutedNote("الإشعارات مسموح بها على هذا الجهاز.")
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !exactAlarmsAllowed) {
                TextButton(onClick = { requestExactAlarmAccess(context) }) {
                    Text("السماح بالتنبيهات الدقيقة", color = BrandPalette.GradientEnd)
                }
                MutedNote("من دون هذا الإذن قد تتأخر بعض التنبيهات بسبب قيود البطارية والنظام. سيظل إنشراح يحاول جدولة تنبيه بديل.")
            } else {
                MutedNote("صلاحية جدولة المواعيد الدقيقة متاحة.")
            }

            TextButton(onClick = { openAppNotificationSettings(context) }) {
                Text("تخصيص نغمة وقنوات إنشراح من إعدادات الهاتف", color = BrandPalette.GradientEnd, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun PrayerReminderSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = BrandPalette.SoftWhite, fontSize = 13.sp)
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = BrandPalette.Black,
                checkedTrackColor = BrandPalette.GradientEnd,
                uncheckedThumbColor = BrandPalette.Muted,
                uncheckedTrackColor = BrandPalette.Divider
            )
        )
    }
}

@Composable
private fun ReminderSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = BrandPalette.White, fontSize = 14.sp)
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = BrandPalette.Black,
                checkedTrackColor = BrandPalette.GradientEnd,
                uncheckedThumbColor = BrandPalette.Muted,
                uncheckedTrackColor = BrandPalette.Divider
            )
        )
    }
}

private fun canScheduleExactAlarms(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

private fun requestExactAlarmAccess(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
        data = Uri.parse("package:${context.packageName}")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
        .onFailure { openAppNotificationSettings(context) }
}

private fun openAppNotificationSettings(context: Context) {
    val intent = (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            .setData(Uri.parse("package:${context.packageName}"))
    }).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

private tailrec fun Context.findComponentActivity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.findComponentActivity()
    else -> null
}
