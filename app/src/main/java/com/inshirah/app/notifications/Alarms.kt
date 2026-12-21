package com.inshirah.app.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.inshirah.app.MainActivity
import com.inshirah.app.R
import com.inshirah.app.data.preferences.Prefs
import com.inshirah.app.domain.schedule.Kind
import com.inshirah.app.domain.schedule.Schedule

object Alarms {
    const val ACTION = "com.inshirah.app.EVENT"

    fun scheduleNext(context: Context) {
        val next = Schedule.next(Prefs(context)) ?: return
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val intent = Intent(context, AlarmReceiver::class.java)
            .setAction(ACTION)
            .putExtra("name", next.name)
            .putExtra("kind", next.kind.name)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            1,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (Build.VERSION.SDK_INT >= 31 && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.millis, pendingIntent)
        } else {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.millis, pendingIntent)
        }
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Alarms.ACTION) {
            val name = intent.getStringExtra("name") ?: return
            val kind = intent.getStringExtra("kind")
            val prayerPaused = kind == Kind.PRAYER.name && Prefs(context).periodActive
            if (kind != Kind.SUNRISE.name && !prayerPaused) {
                notify(context, name, kind == Kind.ADHKAR.name)
            }
        }
        Alarms.scheduleNext(context)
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
