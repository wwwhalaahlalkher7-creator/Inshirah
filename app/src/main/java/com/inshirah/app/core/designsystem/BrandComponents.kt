package com.inshirah.app.core.designsystem

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ScreenPage(
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BrandPalette.Gray)
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = content
    )
}

@Composable
fun ScreenHeading(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, color = BrandPalette.White, fontSize = 26.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
        Text(subtitle, color = BrandPalette.Muted, fontSize = 13.sp, lineHeight = 20.sp)
    }
}

@Composable
fun DarkCard(
    modifier: Modifier = Modifier,
    delayMs: Int = 0,
    brush: Brush? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    // Enter once per card: no replay when it scrolls back into view or the tab is revisited.
    var entered by rememberSaveable { mutableStateOf(false) }
    val enter = remember { Animatable(if (entered) 1f else 0f) }
    LaunchedEffect(Unit) {
        enter.animateTo(1f, tween(350, delayMs, FastOutSlowInEasing))
        entered = true
    }
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val press by animateFloatAsState(if (pressed) 0.975f else 1f, spring(dampingRatio = 0.6f), label = "cardPress")
    val shape = RoundedCornerShape(22.dp)
    Card(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
            .graphicsLayer { scaleX = press; scaleY = press; alpha = enter.value; translationY = (1f - enter.value) * 16.dp.toPx() }
            .clip(shape)
            .then(if (brush != null) Modifier.background(brush) else Modifier)
            .then(if (onClick != null) Modifier.clickable(interactionSource = source, indication = androidx.compose.foundation.LocalIndication.current, onClick = onClick) else Modifier),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = if (brush != null) Color.Transparent else BrandPalette.Black),
        content = content
    )
}

@Composable
fun GradientActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onGradient: Boolean = false
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.94f else 1f, spring(dampingRatio = 0.5f), label = "press")
    Box(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(16.dp))
            .background(if (onGradient) SolidColor(BrandPalette.Black) else if (enabled) BrandPalette.AccentGradient else SolidColor(BrandPalette.Divider))
            .clickable(interactionSource = source, indication = androidx.compose.foundation.LocalIndication.current, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = if (onGradient) BrandPalette.GradientEnd else BrandPalette.Black, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}

@Composable
fun AccentLabel(text: String) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(BrandPalette.Black)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(BrandPalette.AccentGradient))
        Text(text, color = BrandPalette.GradientEnd, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun SectionTitle(title: String, trailing: String? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, color = BrandPalette.White, fontSize = 18.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
        if (trailing != null) Text(trailing, color = BrandPalette.Muted, fontSize = 12.sp)
    }
}

@Composable
fun MutedNote(text: String) {
    Text(text, color = BrandPalette.Muted, fontSize = 12.sp, lineHeight = 19.sp)
}
