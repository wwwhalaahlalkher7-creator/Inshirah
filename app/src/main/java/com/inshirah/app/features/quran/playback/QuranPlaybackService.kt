package com.inshirah.app.features.quran.playback

import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

/** Keeps local Quran playback alive when the activity is removed from Recents. */
@UnstableApi
class QuranPlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val player = ExoPlayer.Builder(this).build().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                    .build(),
                true
            )
            setHandleAudioBecomingNoisy(true)
        }
        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                // A full stop or natural end must release the background service and its session.
                if (playbackState == Player.STATE_IDLE || playbackState == Player.STATE_ENDED) {
                    stopForeground(android.app.Service.STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
        })
        mediaSession = MediaSession.Builder(this, player).build().also { session ->
            session.setMediaButtonPreferences(
                listOf(
                    CommandButton.Builder(CommandButton.ICON_PREVIOUS)
                        .setPlayerCommand(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
                        .setDisplayName("السابق")
                        .build(),
                    CommandButton.Builder(CommandButton.ICON_PLAY)
                        .setPlayerCommand(Player.COMMAND_PLAY_PAUSE)
                        .setDisplayName("تشغيل أو إيقاف مؤقت")
                        .build(),
                    CommandButton.Builder(CommandButton.ICON_NEXT)
                        .setPlayerCommand(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                        .setDisplayName("التالي")
                        .build(),
                    CommandButton.Builder(CommandButton.ICON_STOP)
                        .setPlayerCommand(Player.COMMAND_STOP)
                        .setDisplayName("إيقاف التلاوة")
                        .build()
                )
            )
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: android.content.Intent?) {
        if (mediaSession?.player?.isPlaying != true) {
            stopForeground(android.app.Service.STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
        // When audio is actually playing, MediaSessionService keeps the foreground session alive.
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        mediaSession?.let { session ->
            session.player.release()
            session.release()
        }
        mediaSession = null
        super.onDestroy()
    }
}
