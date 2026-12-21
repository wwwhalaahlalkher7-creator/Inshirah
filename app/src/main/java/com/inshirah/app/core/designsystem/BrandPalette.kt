package com.inshirah.app.core.designsystem

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** Inshirah's approved 60/30/10 brand palette. */
object BrandPalette {
    val Gray = Color(0xFF17121B)       // 60%: primary canvas and large neutral areas
    val Black = Color(0xFF251D2B)      // 30%: navigation, cards, and strong surfaces
    val GradientStart = Color(0xFFB48CE0)
    val GradientEnd = Color(0xFFFF8FCF)
    val AccentGradient = Brush.linearGradient(listOf(GradientStart, GradientEnd))

    val White = Color(0xFFFFFFFF)
    val SoftWhite = Color(0xFFF2F2F2)
    val Muted = Color(0xFFC9BFD0)
    val Divider = Color(0xFF4A3F52)
    val SelectedSurface = Color(0xFF3D2F47)
}
