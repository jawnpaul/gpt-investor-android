package com.thejawnpaul.gptinvestor.theme.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.thejawnpaul.gptinvestor.theme.GiEasing
import com.thejawnpaul.gptinvestor.theme.GiMotion
import com.thejawnpaul.gptinvestor.theme.isReducedMotionEnabled

@Composable
fun rememberSettleScale(active: Boolean, from: Float = 0.9f, overshoot: Float = 1f): () -> Float {
    val reducedMotion = isReducedMotionEnabled()
    val scale = remember { Animatable(1f) }
    var settledFor by remember { mutableStateOf(active) }
    LaunchedEffect(active) {
        val play = active && !settledFor && !reducedMotion
        settledFor = active
        if (!play) {
            scale.snapTo(1f)
            return@LaunchedEffect
        }
        scale.snapTo(from)
        if (overshoot > 1f) {
            scale.animateTo(
                1f,
                keyframes {
                    durationMillis = GiMotion.SLOW - 50
                    from at 0
                    overshoot at (durationMillis * 0.55f).toInt() using GiEasing.standard
                    1f at durationMillis using GiEasing.standard
                }
            )
        } else {
            scale.animateTo(1f, tween(GiMotion.BASE, easing = GiEasing.emphasised))
        }
    }
    return { if (active && !settledFor && !reducedMotion) from else scale.value }
}

@Composable
fun Modifier.giReject(active: Boolean): Modifier {
    val reducedMotion = isReducedMotionEnabled()
    val haptics = LocalHapticFeedback.current
    val offset = remember { Animatable(0f) }
    val distance = with(LocalDensity.current) { SHAKE_DISTANCE.toPx() }
    LaunchedEffect(active) {
        if (!active) return@LaunchedEffect
        haptics.performHapticFeedback(GiHaptics.Reject)
        if (reducedMotion) return@LaunchedEffect
        offset.animateTo(
            0f,
            keyframes {
                durationMillis = GiMotion.SLOW - 50
                0f at 0
                -distance at 50
                distance at 110
                -distance / 2 at 170
                0f at durationMillis
            }
        )
    }
    return graphicsLayer { translationX = offset.value }
}

private val SHAKE_DISTANCE = 6.dp
