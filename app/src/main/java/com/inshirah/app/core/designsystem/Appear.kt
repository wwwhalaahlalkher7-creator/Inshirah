package com.inshirah.app.core.designsystem

import androidx.compose.animation.core.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer

/** Soft fade-and-rise when a screen enters. */
fun Modifier.appear(): Modifier = composed {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(380, easing = FastOutSlowInEasing)) }
    graphicsLayer { alpha = progress.value; translationY = (1f - progress.value) * 40f }
}
