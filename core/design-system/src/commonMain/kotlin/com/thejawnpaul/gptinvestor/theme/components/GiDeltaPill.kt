package com.thejawnpaul.gptinvestor.theme.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.thejawnpaul.gptinvestor.core.format.currentNumberStyle
import com.thejawnpaul.gptinvestor.theme.GiControlHeight
import com.thejawnpaul.gptinvestor.theme.GiEasing
import com.thejawnpaul.gptinvestor.theme.GiMotion
import com.thejawnpaul.gptinvestor.theme.GiRadius
import com.thejawnpaul.gptinvestor.theme.GiSpace
import com.thejawnpaul.gptinvestor.theme.GiTheme
import com.thejawnpaul.gptinvestor.theme.Res
import com.thejawnpaul.gptinvestor.theme.delta_down
import com.thejawnpaul.gptinvestor.theme.delta_unchanged
import com.thejawnpaul.gptinvestor.theme.delta_up
import com.thejawnpaul.gptinvestor.theme.isReducedMotionEnabled
import kotlin.math.abs
import kotlin.math.roundToLong
import org.jetbrains.compose.resources.stringResource

@Composable
fun GiDeltaPill(percent: Double, modifier: Modifier = Modifier, suffix: String? = null) {
    val colors = GiTheme.colors
    val reducedMotion = isReducedMotionEnabled()
    val flash = remember { Animatable(0f) }
    val hundredths = toHundredths(percent) * if (percent < 0) -1 else 1
    var shownHundredths by remember { mutableLongStateOf(hundredths) }
    LaunchedEffect(hundredths) {
        if (hundredths == shownHundredths) return@LaunchedEffect
        shownHundredths = hundredths
        if (!reducedMotion) {
            flash.snapTo(0f)
            flash.animateTo(1f, tween(FLASH_IN_MS, easing = GiEasing.emphasised))
            flash.animateTo(0f, tween(FLASH_OUT_MS, easing = GiEasing.emphasised))
        }
    }
    val isUnchanged = toHundredths(percent) == 0L
    val isLoss = percent < 0 && !isUnchanged
    val content = when {
        isUnchanged -> colors.muted
        isLoss -> colors.loss
        else -> colors.gain
    }
    val container = when {
        isUnchanged -> colors.tile
        isLoss -> colors.lossSoft
        else -> colors.gainSoft
    }
    val sign = when {
        isUnchanged -> ""
        isLoss -> "−"
        else -> "+"
    }
    val description = deltaDescription(percent, suffix)
    val style = currentNumberStyle()
    val label = style.signed(sign, style.percent(formatAbsolutePercent(percent))) + suffix?.let { " $it" }.orEmpty()
    Layout(
        content = {
            if (!isUnchanged) GiDeltaTriangle(up = !isLoss, color = content)
            if (reducedMotion) {
                GiText(text = label, style = GiTextStyle.Delta, color = content, maxLines = 1)
            } else {
                Crossfade(
                    targetState = label,
                    animationSpec = tween(GiMotion.FAST, easing = GiEasing.emphasised),
                    label = "deltaValue"
                ) { shownLabel ->
                    GiText(text = shownLabel, style = GiTextStyle.Delta, color = content, maxLines = 1)
                }
            }
        },
        modifier = modifier
            .heightIn(min = GiControlHeight.pill)
            .clip(GiRadius.xs)
            .background(container)
            .drawBehind { drawRect(content.copy(alpha = FLASH_ALPHA * flash.value)) }
            .padding(horizontal = GiSpace.x2)
            .clearAndSetSemantics { contentDescription = description }
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val text = measurables.last().measure(loose)
        val triangle = if (measurables.size > 1) measurables.first().measure(loose) else null
        val gap = GiSpace.x1.roundToPx()
        val shown = triangle?.takeIf { it.width + gap + text.width <= constraints.maxWidth }
        val width = (shown?.let { it.width + gap } ?: 0) + text.width
        val height = maxOf(text.height, shown?.height ?: 0, constraints.minHeight)
        layout(width.coerceAtLeast(constraints.minWidth), height) {
            shown?.placeRelative(0, (height - shown.height) / 2)
            text.placeRelative(width - text.width, (height - text.height) / 2)
        }
    }
}

private const val FLASH_IN_MS = 100
private const val FLASH_OUT_MS = 500
private const val FLASH_ALPHA = 0.16f

@Composable
internal fun GiDeltaTriangle(up: Boolean, color: Color, modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier.size(8.dp).drawWithCache {
            val unit = size.width / 8f
            val path = Path().apply {
                if (up) {
                    moveTo(4f * unit, 1f * unit)
                    lineTo(7.5f * unit, 6.5f * unit)
                    lineTo(0.5f * unit, 6.5f * unit)
                } else {
                    moveTo(4f * unit, 7f * unit)
                    lineTo(7.5f * unit, 1.5f * unit)
                    lineTo(0.5f * unit, 1.5f * unit)
                }
                close()
            }
            onDrawBehind { drawPath(path = path, color = color) }
        }
    )
}

@Composable
internal fun deltaDescription(percent: Double, suffix: String? = null): String {
    val amount = formatAbsolutePercent(percent)
    val change = when {
        toHundredths(percent) == 0L -> stringResource(Res.string.delta_unchanged)
        percent < 0 -> stringResource(Res.string.delta_down, amount)
        else -> stringResource(Res.string.delta_up, amount)
    }
    return change + suffix?.let { " $it" }.orEmpty()
}

private fun toHundredths(percent: Double): Long = (abs(percent) * 100).roundToLong()

private fun formatAbsolutePercent(percent: Double): String = currentNumberStyle().minor(toHundredths(percent), 2)

@PreviewLightDark
@Preview(name = "200%", fontScale = 2f)
@Composable
private fun GiDeltaPillPreview() {
    GiPreviewSurface {
        Column(verticalArrangement = Arrangement.spacedBy(GiSpace.x2)) {
            GiDeltaPill(percent = 1.24)
            GiDeltaPill(percent = -0.82)
            GiDeltaPill(percent = -0.95, suffix = "today")
            GiDeltaPill(percent = 0.0)
            GiDeltaPill(percent = -0.004)
        }
    }
}
