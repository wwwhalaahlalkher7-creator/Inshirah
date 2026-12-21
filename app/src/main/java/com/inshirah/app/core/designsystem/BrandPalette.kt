package com.inshirah.app.core.designsystem

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** Approved Inshirah 60/30/10 identity: graphite, black, and violet-to-pink accent. */
object BrandPalette {
    val Gray = Color(0xFF4A484C)          // 60%: main canvas and large neutral areas
    val Black = Color(0xFF000000)         // 30%: navigation and strong surfaces
    val GradientStart = Color(0xFFA576AD) // 10%: accent gradient start
    val GradientEnd = Color(0xFFFF7BE1)   // 10%: accent gradient end
    val AccentGradient = Brush.linearGradient(listOf(GradientStart, GradientEnd))

    val White = Color(0xFFFFFFFF)
    val SoftWhite = Color(0xFFF2F2F2)
    val Muted = Color(0xFFD8D6DA)
    val Divider = Color(0xFF747178)
    val SelectedSurface = Color(0xFF292929)
}
