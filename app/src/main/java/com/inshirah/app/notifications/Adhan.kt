package com.inshirah.app.notifications

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.inshirah.app.MainActivity
import com.inshirah.app.R
import java.io.File

/** Plays the user's full adhan file, with a stop button. */
class AdhanService : Service() {
    private var player: MediaPlayer? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val name = intent?.getStringExtra(NAME)
        if (name == null) { stopSelf(); return START_NOT_STICKY }
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel("inshirah_adhan_full", "الأذان الكامل", NotificationManager.IMPORTANCE_HIGH)
                .apply { setSound(null, null) })
        val stop = PendingIntent.getService(this, 41, Intent(this, AdhanService::class.java), PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(this, "inshirah_adhan_full")
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("حان الآن موعد صلاة $name")
            .addAction(0, "إيقاف الأذان", stop)
            .setDeleteIntent(stop)
            .setContentIntent(PendingIntent.getActivity(this, 42, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setFullScreenIntent(PendingIntent.getActivity(this, 43,
                Intent(this, AdhanAlarmActivity::class.java).putExtra(NAME, name),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE), true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setColor(0xFFD96BC4.toInt())
            .build()
        ServiceCompat.startForeground(this, 41, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        player?.release()
        player = runCatching {
            MediaPlayer().apply {
                setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())
                setWakeMode(this@AdhanService, PowerManager.PARTIAL_WAKE_LOCK)
                val fajr = name == "الفجر"
                val own = file(this@AdhanService, fajr)
                if (own.isFile) setDataSource(own.path)
                else assets.openFd(bundled(this@AdhanService, fajr)!!).use { setDataSource(it.fileDescriptor, it.startOffset, it.length) }
                setOnCompletionListener { stopSelf() }
                prepare()
                start()
            }
        }.getOrNull()
        if (player == null) stopSelf()
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        player?.release(); player = null
        sendBroadcast(Intent(ENDED).setPackage(packageName))
    }

    companion object {
        const val NAME = "name"
        const val ENDED = "com.inshirah.app.ADHAN_ENDED"

        fun slot(context: Context, fajr: Boolean) = File(context.filesDir, if (fajr) "adhan_fajr" else "adhan")

        /** Fajr falls back to the general adhan when it has no file of its own. */
        fun file(context: Context, fajr: Boolean) =
            slot(context, fajr).takeIf { it.isFile } ?: slot(context, false)

        private fun bundled(context: Context, fajr: Boolean): String? {
            val names = context.assets.list("").orEmpty()
            return listOfNotNull("adhan_fajr.ogg".takeIf { fajr }, "adhan.ogg").firstOrNull { it in names }
        }

        fun tryStart(context: Context, name: String): Boolean =
            name != "الشروق" && (file(context, name == "الفجر").isFile || bundled(context, name == "الفجر") != null) && runCatching {
                ContextCompat.startForegroundService(context, Intent(context, AdhanService::class.java).putExtra(NAME, name))
            }.isSuccess
    }
}
