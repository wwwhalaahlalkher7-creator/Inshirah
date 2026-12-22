package com.inshirah.app.notifications

import android.content.*
import android.os.Bundle
import android.view.Gravity
import android.view.WindowManager
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.core.content.ContextCompat

/** Alarm-style screen shown over the lock screen while the adhan plays. */
class AdhanAlarmActivity : ComponentActivity() {
    private val ended = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (android.os.Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else @Suppress("DEPRECATION") window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val title = TextView(this).apply {
            text = "حان الآن موعد صلاة ${intent.getStringExtra(AdhanService.NAME).orEmpty()}"
            textSize = 32f; gravity = Gravity.CENTER; setTextColor(-1)
        }
        val stop = Button(this).apply {
            text = "إيقاف الأذان"; textSize = 22f
            setOnClickListener { stopService(Intent(context, AdhanService::class.java)); finish() }
        }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            setPadding(64, 64, 64, 64); setBackgroundColor(0xFF1B1420.toInt())
            addView(title)
            addView(stop, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 160 })
        })
        ContextCompat.registerReceiver(this, ended, IntentFilter(AdhanService.ENDED), ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onDestroy() { unregisterReceiver(ended); super.onDestroy() }
}
