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
