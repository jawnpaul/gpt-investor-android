package com.thejawnpaul.gptinvestor.core.ui

import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

fun Modifier.giMetal(base: Color, shape: Shape): Modifier {
    val light = lerp(base, Color.White, 0.38f)
    val dark = lerp(base, Color.Black, 0.10f)
    val edgeLight = lerp(base, Color.White, 0.20f)
    val stroke = lerp(base, Color.Black, 0.12f)
    return this
        .clip(shape)
        .drawWithCache {
            val angle = (115.0 - 90.0) * PI / 180.0
            val dx = cos(angle).toFloat()
            val dy = sin(angle).toFloat()
            val half = (abs(size.width * dx) + abs(size.height * dy)) / 2f
            val c = Offset(size.width / 2f, size.height / 2f)
            val sheen = Brush.linearGradient(
                0f to base,
                0.32f to light,
                0.56f to base,
                0.82f to dark,
                1f to edgeLight,
                start = c - Offset(dx, dy) * half,
                end = c + Offset(dx, dy) * half
            )
            val highlight = size.copy(height = 1.dp.toPx())
            onDrawBehind {
                drawRect(sheen)
                drawRect(Color.White.copy(alpha = 0.45f), size = highlight)
            }
        }
        .border(1.dp, stroke, shape)
}
