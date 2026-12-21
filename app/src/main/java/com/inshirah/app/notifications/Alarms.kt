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

    /** Creates fixed local reminder channels. Sound choices are no longer exposed in-app. */
    fun ensureNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val appContext = context.applicationContext
        val manager = appContext.getSystemService(NotificationManager::class.java)

        // Remove the legacy preference-combination channels created by older releases.
        listOf("prayer", "adhkar").forEach { category ->
            listOf("chime", "silent").forEach { sound ->
                listOf("vibrate", "still").forEach { vibration ->
                    manager.deleteNotificationChannel("inshirah_${category}_${sound}_${vibration}")
                }
            }
        }
        ensureChannel(appContext, manager, Kind.PRAYER)
        ensureChannel(appContext, manager, Kind.ADHKAR)
    }

    internal fun ensureChannel(
        context: Context,
        manager: NotificationManager,
        kind: Kind
    ): String {
        val isPrayer = kind == Kind.PRAYER
        val category = if (isPrayer) "prayer_adhan" else "adhkar_notice"
        val channelId = "inshirah_${category}_v1"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.getNotificationChannel(channelId) == null) {
            val title = if (isPrayer) "مواقيت الصلاة" else "تذكيرات الأذكار"
            val channel = NotificationChannel(channelId, title, NotificationManager.IMPORTANCE_HIGH).apply {
                description = if (isPrayer) {
                    // Replace the bundled fallback with a rights-cleared Haram Adhan asset when available.
                    "تنبيهات مواقيت الصلاة بصوت إنشراح الافتراضي."
                } else {
                    "تنبيهات الأذكار اليومية بصوت تنبيه هادئ."
                }
                lockscreenVisibility = Notification.VISIBILITY_PRIVATE
                enableVibration(true)
                vibrationPattern = if (isPrayer) longArrayOf(0L, 320L, 120L, 320L) else longArrayOf(0L, 140L)
                val audioAttributes = AudioAttributes.Builder()
                    .setUsage(if (isPrayer) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val sound = if (isPrayer) R.raw.inshirah_chime else R.raw.tap_done
                setSound(Uri.parse("android.resource://${context.packageName}/$sound"), audioAttributes)
            }
            manager.createNotificationChannel(channel)
        }
        return channelId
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
                        postNotification(appContext, name, kind)
                    }
                }
                // For an alarm, boot, package replacement, time/date change, timezone change,
                // or exact-alarm permission grant: compute again from the current local clock.
                if (intent.action == Intent.ACTION_TIMEZONE_CHANGED && settings.locationConfigured &&
                    settings.locationZone != java.util.TimeZone.getDefault().id
                ) {
                    postTravelNotice(appContext)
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
    private fun postTravelNotice(context: Context) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        val channel = Alarms.ensureChannel(context, context.getSystemService(NotificationManager::class.java), Kind.PRAYER)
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
    private fun postNotification(context: Context, name: String, kind: Kind) {
        val managerCompat = NotificationManagerCompat.from(context)
        if (!managerCompat.areNotificationsEnabled()) return

        val notificationManager = context.getSystemService(NotificationManager::class.java)
        val channelId = Alarms.ensureChannel(context, notificationManager, kind)
        val openApp = PendingIntent.getActivity(
            context,
            OPEN_APP_REQUEST_CODE,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val isPrayer = kind == Kind.PRAYER
        if (isPrayer && AdhanService.tryStart(context, name)) return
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
