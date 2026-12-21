package com.inshirah.app.notifications

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.inshirah.app.MainActivity
import com.inshirah.app.R
import com.inshirah.app.data.preferences.PrayerSettings
import com.inshirah.app.data.preferences.SettingsRepository
import com.inshirah.app.domain.schedule.Kind
import com.inshirah.app.domain.schedule.Schedule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** One-shot local reminders. Only the next enabled event is kept in AlarmManager. */
object Alarms {
    const val ACTION = "com.inshirah.app.EVENT"
    private const val ALARM_REQUEST_CODE = 1
    private const val TAG = "InshirahAlarms"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val schedulingMutex = Mutex()

    fun scheduleNext(context: Context) {
        val appContext = context.applicationContext
        scope.launch { scheduleNextAndAwait(appContext) }
    }

    /** Suspending variant lets BroadcastReceiver finish goAsync only after the next alarm is set. */
    @SuppressLint("ScheduleExactAlarm", "MissingPermission")
    suspend fun scheduleNextAndAwait(context: Context) {
        val appContext = context.applicationContext
        schedulingMutex.withLock {
            try {
                val settings = SettingsRepository(appContext).settings.first()
                val next = Schedule.nextReminder(settings)
                val alarmManager = appContext.getSystemService(AlarmManager::class.java)

                if (next == null) {
                    cancelExisting(alarmManager, appContext)
                    return
                }

                val alarmIntent = Intent(appContext, AlarmReceiver::class.java)
                    .setAction(ACTION)
                    .putExtra(EXTRA_NAME, next.name)
                    .putExtra(EXTRA_KIND, next.kind.name)
                val pendingIntent = PendingIntent.getBroadcast(
                    appContext,
                    ALARM_REQUEST_CODE,
                    alarmIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                    // Keep reminders available even before the user grants exact-alarm special access.
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.millis, pendingIntent)
                } else {
                    try {
                        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.millis, pendingIntent)
                    } catch (error: SecurityException) {
                        Log.i(TAG, "Exact alarms are unavailable; using an inexact idle-compatible alarm.", error)
                        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.millis, pendingIntent)
                    }
                }
            } catch (error: Exception) {
                Log.w(TAG, "Unable to schedule the next local reminder.", error)
            }
        }
    }

    private fun cancelExisting(alarmManager: AlarmManager, context: Context) {
        val existing = PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            Intent(context, AlarmReceiver::class.java).setAction(ACTION),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        alarmManager.cancel(existing)
        existing.cancel()
    }

    /** Creates all channel variants early so users can tune each category in Android settings. */
    fun ensureNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val appContext = context.applicationContext
        val manager = appContext.getSystemService(NotificationManager::class.java)
        // Remove the 0.7.0 channels that used the default ringtone.
        listOf("prayer", "adhkar").forEach { c ->
            listOf("vibrate", "still").forEach { v -> manager.deleteNotificationChannel("inshirah_${c}_sound_$v") }
        }
        listOf(Kind.PRAYER, Kind.ADHKAR).forEach { kind ->
            listOf(false, true).forEach { sound ->
                listOf(false, true).forEach { vibration ->
                    ensureChannel(
                        appContext,
                        manager,
                        kind,
                        PrayerSettings(
                            notificationSoundEnabled = sound,
                            notificationVibrationEnabled = vibration
                        )
                    )
                }
            }
        }
    }

    internal fun ensureChannel(
        context: Context,
        manager: NotificationManager,
        kind: Kind,
        settings: PrayerSettings
    ): String {
        val sound = settings.notificationSoundEnabled
        val vibration = settings.notificationVibrationEnabled
        val category = if (kind == Kind.PRAYER) "prayer" else "adhkar"
        val soundPart = if (sound) "chime" else "silent"
        val vibrationPart = if (vibration) "vibrate" else "still"
        val channelId = "inshirah_${category}_${soundPart}_${vibrationPart}"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.getNotificationChannel(channelId) == null) {
            val title = if (kind == Kind.PRAYER) "تنبيهات الصلاة" else "تنبيهات الأذكار"
            val channel = NotificationChannel(channelId, "$title • ${channelDescription(sound, vibration)}", NotificationManager.IMPORTANCE_HIGH).apply {
                description = if (kind == Kind.PRAYER) "تذكيرات مواقيت الصلوات حسب إعداداتك." else "تذكيرات الأذكار اليومية حسب إعداداتك."
                lockscreenVisibility = Notification.VISIBILITY_PRIVATE
                enableVibration(vibration)
                if (vibration) vibrationPattern = longArrayOf(0L, 220L, 100L, 220L)
                val audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val soundUri = if (sound) Uri.parse("android.resource://${context.packageName}/${R.raw.inshirah_chime}") else null
                setSound(soundUri, audioAttributes)
            }
            manager.createNotificationChannel(channel)
        }
        return channelId
    }

    private fun channelDescription(sound: Boolean, vibration: Boolean): String = when {
        sound && vibration -> "صوت واهتزاز"
        sound -> "صوت فقط"
        vibration -> "اهتزاز فقط"
        else -> "صامت"
    }

    internal const val EXTRA_NAME = "name"
    internal const val EXTRA_KIND = "kind"
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val settings = SettingsRepository(appContext).settings.first()
                if (intent.action == Alarms.ACTION) {
                    val name = intent.getStringExtra(Alarms.EXTRA_NAME)
                    val kind = runCatching {
                        Kind.valueOf(intent.getStringExtra(Alarms.EXTRA_KIND).orEmpty())
                    }.getOrNull()
                    if (name != null && kind != null && Schedule.isReminderEnabled(kind, name, settings)) {
                        postNotification(appContext, name, kind, settings)
                    }
                }
                // For an alarm, boot, package replacement, time/date change, timezone change,
                // or exact-alarm permission grant: compute again from the current local clock.
                if (intent.action == Intent.ACTION_TIMEZONE_CHANGED && settings.locationConfigured &&
                    settings.locationZone != java.util.TimeZone.getDefault().id
                ) {
                    postTravelNotice(appContext, settings)
                }
                Alarms.scheduleNextAndAwait(appContext)
            } catch (error: Exception) {
                Log.w("InshirahAlarms", "Reminder receiver could not complete its work.", error)
            } finally {
                pendingResult.finish()
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun postTravelNotice(context: Context, settings: PrayerSettings) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        val channel = Alarms.ensureChannel(context, context.getSystemService(NotificationManager::class.java), Kind.PRAYER, settings)
        val open = PendingIntent.getActivity(
            context, OPEN_APP_REQUEST_CODE, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("يبدو أنك انتقلت إلى مكان جديد")
            .setContentText("افتح إنشراح لتحديث المواقيت والقبلة.")
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        runCatching { manager.notify(7001, notification) }
    }

    @SuppressLint("MissingPermission")
    private fun postNotification(context: Context, name: String, kind: Kind, settings: PrayerSettings) {
        val managerCompat = NotificationManagerCompat.from(context)
        if (!managerCompat.areNotificationsEnabled()) return

        val notificationManager = context.getSystemService(NotificationManager::class.java)
        val channelId = Alarms.ensureChannel(context, notificationManager, kind, settings)
        val openApp = PendingIntent.getActivity(
            context,
            OPEN_APP_REQUEST_CODE,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val isPrayer = kind == Kind.PRAYER
        val title = if (isPrayer) "حان الآن موعد صلاة $name" else name
        val message = if (isPrayer) "حان وقت الصلاة؛ نسأل الله لك القبول." else "حان وقت وردك اليومي من الذكر."
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setColor(0xFFD96BC4.toInt())
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        try {
            managerCompat.notify(notificationId(kind, name), notification)
        } catch (error: SecurityException) {
            // Notification permission may be denied; alarm scheduling must continue regardless.
            Log.i("InshirahAlarms", "Notification permission is unavailable.", error)
        }
    }

    private fun notificationId(kind: Kind, name: String): Int = 31 * kind.ordinal + name.hashCode()

    private companion object {
        const val OPEN_APP_REQUEST_CODE = 30
    }
}
