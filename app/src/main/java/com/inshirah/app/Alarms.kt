package com.inshirah.app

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

object Alarms {
    const val ACTION = "com.inshirah.app.EVENT"

    fun scheduleNext(ctx: Context) {
        val next = Schedule.next(Prefs(ctx)) ?: return
        val am = ctx.getSystemService(AlarmManager::class.java)
        val i = Intent(ctx, AlarmReceiver::class.java).setAction(ACTION)
            .putExtra("name", next.name).putExtra("kind", next.kind.name)
        val pi = PendingIntent.getBroadcast(ctx, 1, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms())
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.millis, pi)
        else
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.millis, pi)
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action == Alarms.ACTION) {
            val name = intent.getStringExtra("name") ?: return
            val kind = intent.getStringExtra("kind")
            val paused = kind == Kind.PRAYER.name && Prefs(ctx).periodActive // women's mode: pause prayers, keep adhkar
            if (kind != Kind.SUNRISE.name && !paused) notify(ctx, name, kind == Kind.ADHKAR.name)
        }
        Alarms.scheduleNext(ctx) // chain the next one (also after boot / app update)
    }

    private fun notify(ctx: Context, name: String, adhkar: Boolean) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("events", "المواقيت والأذكار", NotificationManager.IMPORTANCE_HIGH))
        val open = PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(ctx, "events")
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(if (adhkar) name else "حان الآن موعد صلاة $name")
            .setContentText(if (adhkar) "ألا بذكر الله تطمئن القلوب" else "أرحنا بها يا بلال")
            .setContentIntent(open).setAutoCancel(true).build()
        try { NotificationManagerCompat.from(ctx).notify(name.hashCode(), n) } catch (_: SecurityException) {}
    }
}
