package com.inshirah.app.features.quran.playback

import android.content.ComponentName
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken

@OptIn(UnstableApi::class)
@Composable
internal fun rememberQuranMediaController(): MediaController? {
    val context = LocalContext.current
    val future = remember(context) {
        MediaController.Builder(
            context,
            SessionToken(context, ComponentName(context, QuranPlaybackService::class.java))
        ).buildAsync()
    }
    var controller by remember(future) { mutableStateOf<MediaController?>(null) }

    DisposableEffect(future) {
        val listener = Runnable {
            controller = runCatching { future.get() }.getOrNull()
        }
        future.addListener(listener, ContextCompat.getMainExecutor(context))
        onDispose {
            controller = null
            MediaController.releaseFuture(future)
        }
    }
    return controller
}
