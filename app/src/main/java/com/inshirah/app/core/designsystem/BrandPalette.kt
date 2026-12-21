package com.inshirah.app.core.designsystem

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** Inshirah's approved 60/30/10 brand palette. */
object BrandPalette {
    val Gray = Color(0xFF636363)       // 60%: primary canvas and large neutral areas
    val Black = Color(0xFF000000)      // 30%: navigation, cards, and strong surfaces
    val GradientStart = Color(0xFFA576AD)
    val GradientEnd = Color(0xFFFF7BE1)
    val AccentGradient = Brush.linearGradient(listOf(GradientStart, GradientEnd))

    val White = Color(0xFFFFFFFF)
    val SoftWhite = Color(0xFFF2F2F2)
    val Muted = Color(0xFFE5E5E5)
    val Divider = Color(0xFF777777)
    val SelectedSurface = Color(0xFF352C36)
}
