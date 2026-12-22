package com.inshirah.app.core.designsystem

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** Approved Inshirah 60/30/10 identity: graphite, black, and violet-to-pink accent. */
object BrandPalette {
    val Gray = Color(0xFF1F1A24)          // 60%: main canvas and large neutral areas
    val Black = Color(0xFF000000)         // 30%: navigation and strong surfaces
    val GradientStart = Color(0xFFA576AD) // 10%: accent gradient start
    val GradientEnd = Color(0xFFFF7BE1)   // 10%: accent gradient end
    val AccentGradient = Brush.linearGradient(listOf(Color(0xFF4B3270), Color(0xFF9B3D84)))

    val White = Color(0xFFFFFFFF)
    val SoftWhite = Color(0xFFF2F2F2)
    val Muted = Color(0xFFD5CCDC)
    val Divider = Color(0xFF6F6279)
    val SelectedSurface = Color(0xFF2D2634)
}
