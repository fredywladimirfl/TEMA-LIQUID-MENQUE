package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalLiquidPalette

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    borderColor: Color? = null,
    contentPadding: Dp = 18.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = LocalLiquidPalette.current
    val resolvedBorder = borderColor ?: palette.cardBorder

    val baseModifier = modifier
        .clip(shape)
        .background(palette.cardBrush)
        .border(width = palette.borderStrokeDp, color = resolvedBorder, shape = shape)
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }
        .padding(contentPadding)

    Box(modifier = baseModifier, content = content)
}

@Composable
fun GlassSoftBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    borderColor: Color? = null,
    tintColor: Color? = null,
    contentPadding: Dp = 12.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = LocalLiquidPalette.current
    val resolvedBorder = borderColor ?: palette.softBorder
    val bgBrush = remember(tintColor, palette) {
        if (tintColor == null) palette.softBrush
        else Brush.linearGradient(colors = listOf(tintColor, if (palette.isDark) Color(0x0AFFFFFF) else Color(0x70FFFFFF)))
    }
    val baseModifier = modifier
        .let { if (onClick != null) it.minimumInteractiveComponentSize() else it }
        .clip(shape)
        .background(bgBrush)
        .border(width = palette.borderStrokeDp, color = resolvedBorder, shape = shape)
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }
        .padding(contentPadding)

    Box(modifier = baseModifier, content = content)
}

@Composable
fun neonGradientBrush(): Brush = LocalLiquidPalette.current.accentGradient

val NeonButtonContentColor: Color
    @Composable get() = LocalLiquidPalette.current.onAccent
