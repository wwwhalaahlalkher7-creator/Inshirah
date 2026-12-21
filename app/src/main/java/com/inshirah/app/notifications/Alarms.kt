package com.inshirah.app.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.inshirah.app.MainActivity
import com.inshirah.app.R
import com.inshirah.app.data.preferences.SettingsRepository
import com.inshirah.app.data.migration.LegacyStorageMigration
import com.inshirah.app.data.repository.PersonalRepository
import com.inshirah.app.domain.schedule.Kind
import com.inshirah.app.domain.schedule.Schedule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

object Alarms {
    const val ACTION = "com.inshirah.app.EVENT"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val schedulingMutex = Mutex()

    fun scheduleNext(context: Context) {
        val appContext = context.applicationContext
        scope.launch {
            schedulingMutex.withLock {
                runCatching {
                    val settings = SettingsRepository(appContext).settings.first()
                    val next = Schedule.next(settings)
                    val alarmManager = appContext.getSystemService(AlarmManager::class.java)
                    val pendingIntent = PendingIntent.getBroadcast(
                        appContext,
                        ALARM_REQUEST_CODE,
                        Intent(appContext, AlarmReceiver::class.java).setAction(ACTION),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    if (next == null) {
                        alarmManager.cancel(pendingIntent)
                        return@runCatching
                    }

                    val intent = Intent(appContext, AlarmReceiver::class.java)
                        .setAction(ACTION)
                        .putExtra("name", next.name)
                        .putExtra("kind", next.kind.name)
                    val eventPendingIntent = PendingIntent.getBroadcast(
                        appContext,
                        ALARM_REQUEST_CODE,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    if (Build.VERSION.SDK_INT >= 31 && !alarmManager.canScheduleExactAlarms()) {
                        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.millis, eventPendingIntent)
                    } else {
                        try {
                            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.millis, eventPendingIntent)
                        } catch (_: SecurityException) {
                            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.millis, eventPendingIntent)
                        }
                    }
                }.onFailure { Log.w(TAG, "Unable to schedule the next local reminder.", it) }
            }
        }
    }

    private const val ALARM_REQUEST_CODE = 1
    private const val TAG = "InshirahAlarms"
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                // A scheduled alarm can arrive while the process starts before Application migration finishes.
                SettingsRepository(appContext).settings.first()
                LegacyStorageMigration(appContext).run()
                if (intent.action == Alarms.ACTION) {
                    val name = intent.getStringExtra("name")
                    val kind = intent.getStringExtra("kind")
                    if (name != null) {
                        val prayerPaused = kind == Kind.PRAYER.name && runCatching {
                            PersonalRepository(appContext).isPeriodActive()
                        }.onFailure {
                            // Keep the normal prayer reminder when the private vault cannot be read.
                            Log.w("InshirahAlarms", "Unable to read cycle status; leaving prayer reminder enabled.", it)
                        }.getOrDefault(false)
                        if (kind != Kind.SUNRISE.name && !prayerPaused) {
                            notify(appContext, name, kind == Kind.ADHKAR.name)
                        }
                    }
                }
                // Also runs for BOOT_COMPLETED and MY_PACKAGE_REPLACED.
                Alarms.scheduleNext(appContext)
            } catch (error: Exception) {
                Log.w("InshirahAlarms", "Reminder receiver could not complete its work.", error)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun notify(context: Context, name: String, isAdhkar: Boolean) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel("events", "المواقيت والأذكار", NotificationManager.IMPORTANCE_HIGH)
        )
        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, "events")
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(if (isAdhkar) name else "حان الآن موعد صلاة $name")
            .setContentText(if (isAdhkar) "ألا بذكر الله تطمئن القلوب" else "أرحنا بها يا بلال")
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(name.hashCode(), notification)
        } catch (_: SecurityException) {
            // Notification permission may be denied; scheduling must continue regardless.
        }
    }
}
