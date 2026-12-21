package com.inshirah.app.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val InshirahColors = darkColorScheme(
    primary = BrandPalette.GradientEnd,
    onPrimary = BrandPalette.Black,
    secondary = BrandPalette.GradientStart,
    onSecondary = BrandPalette.Black,
    tertiary = BrandPalette.GradientEnd,
    background = BrandPalette.Gray,
    onBackground = BrandPalette.White,
    surface = BrandPalette.Black,
    onSurface = BrandPalette.White,
    surfaceVariant = BrandPalette.SelectedSurface,
    onSurfaceVariant = BrandPalette.SoftWhite,
    primaryContainer = BrandPalette.SelectedSurface,
    onPrimaryContainer = BrandPalette.White,
    outline = BrandPalette.Muted
)

@Composable
fun InshirahTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = InshirahColors,
        content = content
    )
}
