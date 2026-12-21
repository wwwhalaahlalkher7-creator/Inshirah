package com.inshirah.app.core.designsystem

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import com.inshirah.app.R

/** Short in-app feedback sounds; silent whenever the phone is on silent or vibrate. */
class AppSounds(context: Context) {
    private val audio = context.getSystemService(AudioManager::class.java)
    private val pool = SoundPool.Builder().setMaxStreams(2).setAudioAttributes(
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
    ).build()
    private val tick = pool.load(context, R.raw.tap_tick, 1)
    private val done = pool.load(context, R.raw.tap_done, 1)

    fun tick() = play(tick)
    fun done() = play(done)
    fun release() = pool.release()

    private fun play(id: Int) {
        if (audio.ringerMode == AudioManager.RINGER_MODE_NORMAL) pool.play(id, 0.6f, 0.6f, 1, 0, 1f)
    }
}
