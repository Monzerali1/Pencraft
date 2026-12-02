package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Atmospheric gradient backdrop that makes translucent glassmorphic cards pop with depth and clarity.
 */
@Composable
fun GlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val isDark = colors.background.luminance() < 0.35f
    val gradient = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                colors.background,
                colors.primaryContainer.copy(alpha = 0.28f),
                colors.secondaryContainer.copy(alpha = 0.22f),
                colors.background
            ),
            start = Offset(0f, 0f),
            end = Offset(1200f, 2200f)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                colors.background,
                colors.primaryContainer.copy(alpha = 0.42f),
                colors.secondaryContainer.copy(alpha = 0.32f),
                colors.tertiaryContainer.copy(alpha = 0.25f)
            ),
            start = Offset(0f, 0f),
            end = Offset(1200f, 2200f)
        )
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(gradient),
        content = content
    )
}

/**
 * Translucent glassmorphic card with luminous specular border, high-contrast content support,
 * and optional click handling.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    tintColor: Color = MaterialTheme.colorScheme.surface,
    alpha: Float = 0.86f,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val isDark = colors.background.luminance() < 0.35f
    val borderBrush = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                colors.primary.copy(alpha = 0.38f),
                colors.outline.copy(alpha = 0.25f),
                colors.secondary.copy(alpha = 0.28f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.92f),
                colors.outline.copy(alpha = 0.45f),
                colors.primary.copy(alpha = 0.22f)
            )
        )
    }

    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = tintColor.copy(alpha = alpha),
        tonalElevation = 2.dp,
        shadowElevation = if (isDark) 4.dp else 6.dp,
        border = BorderStroke(1.2.dp, borderBrush)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

/**
 * Compact tinted glass surface for badges, alerts, and nested comparisons.
 */
@Composable
fun GlassTintedCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    alpha: Float = 0.58f,
    cornerRadius: Dp = 18.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = containerColor.copy(alpha = alpha),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            content = content
        )
    }
}
