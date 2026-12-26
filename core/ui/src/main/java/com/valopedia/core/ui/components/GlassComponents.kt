package com.valopedia.core.ui.components

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun isDarkMode(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.2f

@Composable
fun statusLiveColor(): Color = if (isDarkMode()) Color(0xFFFF7582) else Color(0xFFD62839)

@Composable
fun statusSuccessColor(): Color = if (isDarkMode()) Color(0xFF4ADE80) else Color(0xFF15803D)

@Composable
fun statusWarningColor(): Color = if (isDarkMode()) Color(0xFFFCD34D) else Color(0xFFB45309)

@Composable
fun statusInfoColor(): Color = if (isDarkMode()) Color(0xFF7CB8FF) else Color(0xFF1D4ED8)

@Composable
fun glassFillBrush(emphasized: Boolean = false): Brush {
    val dark = isDarkMode()
    return if (dark) {
        val top = if (emphasized) Color(0xFF2E222A).copy(alpha = 0.94f) else Color(0xFF201E28).copy(alpha = 0.91f)
        val mid = if (emphasized) Color(0xFF1E1922).copy(alpha = 0.92f) else Color(0xFF16151E).copy(alpha = 0.89f)
        val bottom = if (emphasized) Color(0xFF141218).copy(alpha = 0.94f) else Color(0xFF111118).copy(alpha = 0.90f)
        Brush.linearGradient(listOf(top, mid, bottom))
    } else {
        val top = if (emphasized) Color.White.copy(alpha = 0.96f) else Color.White.copy(alpha = 0.92f)
        val mid = if (emphasized) Color(0xFFFAF6F7).copy(alpha = 0.93f) else Color(0xFFF8F8FC).copy(alpha = 0.89f)
        val bottom = if (emphasized) Color(0xFFF1EBF0).copy(alpha = 0.91f) else Color(0xFFEEEFF6).copy(alpha = 0.87f)
        Brush.linearGradient(listOf(top, mid, bottom))
    }
}

@Composable
fun glassFrostSheenBrush(): Brush {
    val dark = isDarkMode()
    return if (dark) {
        Brush.verticalGradient(
            0.0f to Color.White.copy(alpha = 0.14f),
            0.35f to Color(0xFFFF5C6A).copy(alpha = 0.05f),
            1.0f to Color.Transparent
        )
    } else {
        Brush.verticalGradient(
            0.0f to Color.White.copy(alpha = 0.72f),
            0.40f to Color.White.copy(alpha = 0.18f),
            1.0f to Color.Transparent
        )
    }
}

@Composable
fun glassBorderStroke(emphasized: Boolean = false, width: Dp = 1.dp): BorderStroke {
    val dark = isDarkMode()
    val brush = if (dark) {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = if (emphasized) 0.34f else 0.24f),
                Color(0xFFFF5C6A).copy(alpha = if (emphasized) 0.30f else 0.16f),
                Color(0xFF45475C).copy(alpha = 0.55f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 1.0f),
                Color(0xFFC8CEDC).copy(alpha = if (emphasized) 0.85f else 0.70f),
                Color(0xFFFBCFE8).copy(alpha = 0.72f)
            )
        )
    }
    return BorderStroke(width, brush)
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    emphasized: Boolean = false,
    elevation: Dp = if (emphasized) 10.dp else 3.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val dark = isDarkMode()
    val border = glassBorderStroke(emphasized = emphasized, width = if (emphasized) 1.2.dp else 1.dp)
    val fill = glassFillBrush(emphasized = emphasized)
    val sheen = glassFrostSheenBrush()
    val shadowColor = if (dark) Color(0xFFFF4655).copy(alpha = 0.20f) else Color(0xFF1F1221).copy(alpha = 0.13f)
    val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(if (emphasized) 22.dp else 16.dp)
    } else Modifier

    Box(
        modifier = modifier
            .then(
                if (elevation > 0.dp) {
                    Modifier.shadow(elevation, shape, ambientColor = shadowColor, spotColor = shadowColor, clip = false)
                } else Modifier
            )
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Box(modifier = Modifier.matchParentSize().then(blurModifier).background(fill))
        Box(modifier = Modifier.matchParentSize().background(sheen))
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            content()
        }
        Box(modifier = Modifier.matchParentSize().border(border, shape))
    }
}

@Composable
fun AmbientGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val dark = isDarkMode()
    val baseBg = MaterialTheme.colorScheme.background
    val topGlow = if (dark) Color(0xFFFF4655).copy(alpha = 0.18f) else Color(0xFFFF4655).copy(alpha = 0.11f)
    val sideGlow = if (dark) Color(0xFF0EA5E9).copy(alpha = 0.12f) else Color(0xFF06B6D4).copy(alpha = 0.08f)
    val bottomGlow = if (dark) Color(0xFF7C3AED).copy(alpha = 0.10f) else Color(0xFF6366F1).copy(alpha = 0.07f)

    Box(modifier = modifier.fillMaxSize().background(baseBg)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(48.dp) else Modifier)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(topGlow, Color.Transparent),
                            center = Offset(size.width * 0.14f, size.height * 0.06f),
                            radius = size.maxDimension * 0.60f
                        ),
                        center = Offset(size.width * 0.14f, size.height * 0.06f),
                        radius = size.maxDimension * 0.60f
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(sideGlow, Color.Transparent),
                            center = Offset(size.width * 0.90f, size.height * 0.42f),
                            radius = size.maxDimension * 0.48f
                        ),
                        center = Offset(size.width * 0.90f, size.height * 0.42f),
                        radius = size.maxDimension * 0.48f
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(bottomGlow, Color.Transparent),
                            center = Offset(size.width * 0.50f, size.height * 0.95f),
                            radius = size.maxDimension * 0.52f
                        ),
                        center = Offset(size.width * 0.50f, size.height * 0.95f),
                        radius = size.maxDimension * 0.52f
                    )
                }
        )
        content()
    }
}
