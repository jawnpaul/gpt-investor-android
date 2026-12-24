package com.thejawnpaul.gptinvestor.theme.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.EaseOutQuart
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import com.thejawnpaul.gptinvestor.theme.GiIconSize
import com.thejawnpaul.gptinvestor.theme.GiMotion
import com.thejawnpaul.gptinvestor.theme.GiRadius
import com.thejawnpaul.gptinvestor.theme.GiSpace
import com.thejawnpaul.gptinvestor.theme.GiTheme
import com.thejawnpaul.gptinvestor.theme.isReducedMotionEnabled
import kotlin.math.min

@Composable
fun GiUserMessage(text: String, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        Box(modifier = Modifier.fillMaxWidth(USER_BUBBLE_MAX_WIDTH), contentAlignment = Alignment.CenterEnd) {
            GiText(
                text = text,
                modifier = Modifier
                    .clip(USER_BUBBLE_SHAPE)
                    .background(GiTheme.colors.violetSoft)
                    .padding(horizontal = GiSpace.x4, vertical = GiSpace.x3),
                style = GiTextStyle.Body
            )
        }
    }
}

@Composable
fun GiAssistantMessage(
    name: String,
    text: String,
    modifier: Modifier = Modifier,
    streaming: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {}
) {
    GiAssistantMessage(name = name, modifier = modifier, streaming = streaming, actions = actions) {
        if (streaming) {
            GiStreamingText(text = text)
        } else {
            GiText(text = text, style = GiTextStyle.Body)
        }
    }
}

@Composable
fun GiAssistantMessage(
    name: String,
    modifier: Modifier = Modifier,
    streaming: Boolean = false,
    disclaimer: String? = null,
    collapsed: Boolean = false,
    collapsedHeight: Dp = Dp.Unspecified,
    animateCollapse: Boolean = true,
    onToggleCollapse: (() -> Unit)? = null,
    showMoreText: String = "",
    showLessText: String = "",
    attachment: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable () -> Unit
) {
    val colors = GiTheme.colors
    val clamped = collapsed && !streaming
    val metrics = remember { CollapseMetrics() }
    val reducedMotion = isReducedMotionEnabled()
    val actionsRisePx = with(LocalDensity.current) { ACTIONS_RISE.roundToPx() }
    val gap = if (clamped) GiSpace.x2 else GiSpace.x3
    val bodyLineHeight = with(LocalDensity.current) { GiTheme.type.body.lineHeight.toDp() }
    val clampHeight = if (collapsedHeight.isSpecified) collapsedHeight else bodyLineHeight * COLLAPSED_LINES
    Layout(
        modifier = modifier.fillMaxWidth(),
        content = {
            GiAssistantHeader(name = name, modifier = Modifier.layoutId(AssistantSlot.Header))
            Box(
                modifier = Modifier
                    .layoutId(AssistantSlot.Body)
                    .semantics { if (!streaming) liveRegion = LiveRegionMode.Polite }
                    .then(
                        if (streaming || !animateCollapse) {
                            Modifier
                        } else {
                            Modifier.animateContentSize(if (reducedMotion) snap() else GiMotion.smooth())
                        }
                    )
                    .clipToBounds()
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints.copy(maxHeight = Constraints.Infinity))
                        val limit = clampHeight.roundToPx()
                        metrics.overflows = placeable.height > limit
                        val height = if (clamped) min(placeable.height, limit) else placeable.height
                        layout(placeable.width, height) { placeable.place(0, 0) }
                    }
                    .drawWithCache {
                        val fadeHeight = FADE_HEIGHT.toPx()
                        val fade = Brush.verticalGradient(
                            listOf(colors.bg.copy(alpha = 0f), colors.bg),
                            startY = size.height - fadeHeight,
                            endY = size.height
                        )
                        onDrawWithContent {
                            drawContent()
                            if (clamped && metrics.overflows) {
                                drawRect(
                                    brush = fade,
                                    topLeft = Offset(0f, size.height - fadeHeight),
                                    size = Size(size.width, fadeHeight)
                                )
                            }
                        }
                    }
            ) {
                content()
            }
            AnimatedVisibility(
                visible = attachment != null && !streaming,
                modifier = Modifier.layoutId(AssistantSlot.Attachment),
                enter = foldIn(reducedMotion),
                exit = foldOut(reducedMotion)
            ) {
                attachment?.invoke()
            }
            AnimatedVisibility(
                visible = disclaimer != null && !clamped && !streaming,
                modifier = Modifier.layoutId(AssistantSlot.Disclaimer),
                enter = foldIn(reducedMotion),
                exit = foldOut(reducedMotion)
            ) {
                GiText(text = disclaimer.orEmpty(), style = GiTextStyle.Meta, color = colors.muted)
            }
            AnimatedVisibility(
                visible = onToggleCollapse != null && !streaming,
                modifier = Modifier.layoutId(AssistantSlot.Toggle),
                enter = foldIn(reducedMotion),
                exit = foldOut(reducedMotion)
            ) {
                GiCollapseToggle(
                    text = if (collapsed) showMoreText else showLessText,
                    onClick = { onToggleCollapse?.invoke() }
                )
            }
            AnimatedVisibility(
                visible = !streaming,
                modifier = Modifier.layoutId(AssistantSlot.Actions),
                enter = actionsIn(reducedMotion, actionsRisePx),
                exit = foldOut(reducedMotion)
            ) {
                Row(modifier = Modifier.offset(x = -ACTIONS_INSET), content = actions)
            }
        }
    ) { measurables, constraints ->
        val childConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        val gapPx = gap.roundToPx()
        val placeables = ArrayList<Placeable>(AssistantSlot.entries.size)
        val slots = if (attachment == null) AssistantSlot.entries else slotsWithAttachment
        slots.forEach { slot ->
            val measurable = measurables.firstOrNull { it.layoutId == slot } ?: return@forEach
            val placeable = measurable.measure(childConstraints)
            if (placeable.height > 0 && (slot != AssistantSlot.Toggle || metrics.overflows)) {
                placeables += placeable
            }
        }
        val height = placeables.sumOf { it.height } + gapPx * (placeables.size - 1).coerceAtLeast(0)
        layout(constraints.maxWidth, height) {
            var y = 0
            placeables.forEach { placeable ->
                placeable.place(0, y)
                y += placeable.height + gapPx
            }
        }
    }
}

@Composable
private fun GiCollapseToggle(text: String, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale = animateFloatAsState(
        targetValue = if (isPressed) GiMotion.PRESSED_SCALE else 1f,
        animationSpec = GiMotion.snappy()
    )
    Box(
        modifier = Modifier
            .heightIn(min = GiSpace.touchTarget)
            .clickable(interactionSource = interactionSource, indication = null, role = Role.Button, onClick = onClick)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                transformOrigin = TransformOrigin(0f, 0.5f)
            },
        contentAlignment = Alignment.CenterStart
    ) {
        GiText(text = text, style = GiTextStyle.Link, color = GiTheme.colors.violet)
    }
}

private class CollapseMetrics {
    var overflows = false
}

private enum class AssistantSlot { Header, Body, Disclaimer, Toggle, Attachment, Actions }

private val slotsWithAttachment = listOf(
    AssistantSlot.Header,
    AssistantSlot.Body,
    AssistantSlot.Toggle,
    AssistantSlot.Attachment,
    AssistantSlot.Disclaimer,
    AssistantSlot.Actions
)

private fun foldIn(reducedMotion: Boolean): EnterTransition = if (reducedMotion) {
    EnterTransition.None
} else {
    fadeIn(tween(GiMotion.BASE, easing = EaseOutQuart)) + expandVertically(GiMotion.smooth())
}

private fun foldOut(reducedMotion: Boolean): ExitTransition = if (reducedMotion) {
    ExitTransition.None
} else {
    fadeOut(tween(GiMotion.FAST, easing = EaseOutQuart)) + shrinkVertically(GiMotion.smooth())
}

private fun actionsIn(reducedMotion: Boolean, risePx: Int): EnterTransition = if (reducedMotion) {
    EnterTransition.None
} else {
    val timing = tween<Float>(GiMotion.BASE, delayMillis = GiMotion.INSTANT, easing = EaseOutQuart)
    fadeIn(timing) +
        slideInVertically(tween(GiMotion.BASE, delayMillis = GiMotion.INSTANT, easing = EaseOutQuart)) { risePx } +
        expandVertically(GiMotion.smooth())
}

private val ACTIONS_RISE = 4.dp

@Composable
internal fun GiAssistantHeader(name: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.semantics(mergeDescendants = true) { heading() },
        horizontalArrangement = Arrangement.spacedBy(GiSpace.x2),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = GiIcons.mark,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = GiTheme.colors.violet
        )
        GiText(text = name, style = GiTextStyle.Link, color = GiTheme.colors.muted)
    }
}

@Composable
private fun GiStreamingText(text: String) {
    val cursorColor = GiTheme.colors.violet
    val content = remember(text) {
        buildAnnotatedString {
            append(text)
            appendInlineContent(CURSOR_ID, "")
        }
    }
    val inlineContent = remember(cursorColor) {
        mapOf(
            CURSOR_ID to InlineTextContent(Placeholder(10.sp, 16.sp, PlaceholderVerticalAlign.TextCenter)) {
                Box(
                    modifier = Modifier
                        .padding(start = 2.dp)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(2.dp))
                        .background(cursorColor)
                )
            }
        )
    }
    Text(
        text = content,
        inlineContent = inlineContent,
        style = GiTextStyle.Body.textStyle(),
        color = GiTheme.colors.body
    )
}

@Composable
fun GiThinkingIndicator(status: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(GiSpace.x3),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GiGlowingMark()
        GiText(text = status, style = GiTextStyle.MetaRelaxed, color = GiTheme.colors.muted)
    }
}

@Composable
private fun GiGlowingMark() {
    val violet = GiTheme.colors.violet
    val reducedMotion = isReducedMotionEnabled()
    val transition = rememberInfiniteTransition()
    val breath by transition.animateFloat(
        initialValue = 0f,
        targetValue = if (reducedMotion) 0f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = GLOW_PERIOD_MS / 2, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        )
    )
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = if (reducedMotion) 0f else FULL_TURN,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = ROTATION_PERIOD_MS, easing = FastOutSlowInEasing)
        )
    )
    Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .graphicsLayer {
                    val scale = 1f + GLOW_SCALE_DELTA * breath
                    scaleX = scale
                    scaleY = scale
                    alpha = GLOW_MIN_ALPHA + (1f - GLOW_MIN_ALPHA) * breath
                }
                .background(Brush.radialGradient(listOf(violet.copy(alpha = GLOW_ALPHA), Color.Transparent)))
        )
        Icon(
            imageVector = GiIcons.mark,
            contentDescription = null,
            modifier = Modifier
                .size(GiIconSize.lg)
                .graphicsLayer { rotationZ = rotation },
            tint = violet
        )
    }
}

@Composable
fun GiAnswerError(
    message: String,
    retryText: String,
    onRetry: (() -> Unit)?,
    modifier: Modifier = Modifier,
    title: String? = null
) {
    val colors = GiTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(GiRadius.md)
            .background(colors.errorSoft)
            .padding(horizontal = GiSpace.x4, vertical = GiSpace.x3)
            .semantics { liveRegion = LiveRegionMode.Assertive },
        verticalArrangement = Arrangement.spacedBy(GiSpace.x3)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(GiSpace.x2), verticalAlignment = Alignment.Top) {
            Icon(
                imageVector = GiIcons.warningCircle,
                contentDescription = null,
                modifier = Modifier
                    .padding(top = GiSpace.x0_5)
                    .size(GiIconSize.sm),
                tint = colors.error
            )
            val text = remember(title, message) {
                buildAnnotatedString {
                    if (title != null) {
                        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(title) }
                        append(" ")
                    }
                    append(message)
                }
            }
            Text(text = text, style = GiTextStyle.BodySmall.textStyle(), color = colors.ink)
        }
        if (onRetry != null) {
            GiButton(
                text = retryText,
                onClick = onRetry,
                size = GiButtonSize.Small,
                variant = GiButtonVariant.Secondary,
                leadingIcon = GiIcons.arrowClockwise
            )
        }
    }
}

private const val USER_BUBBLE_MAX_WIDTH = 0.8f
private val USER_BUBBLE_SHAPE =
    RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomEnd = 4.dp, bottomStart = 12.dp)
private val ACTIONS_INSET = 12.dp
private const val CURSOR_ID = "cursor"
private const val GLOW_PERIOD_MS = 3_200
private const val GLOW_ALPHA = 0.28f
private const val GLOW_MIN_ALPHA = 0.85f
private const val GLOW_SCALE_DELTA = 0.08f
private const val ROTATION_PERIOD_MS = 2_400
private const val FULL_TURN = 360f
private const val COLLAPSED_LINES = 5
private val FADE_HEIGHT = 48.dp

@PreviewLightDark
@Preview(name = "200%", fontScale = 2f)
@Composable
private fun GiChatMessagePreview() {
    GiPreviewSurface {
        var helpful by remember { mutableStateOf(true) }
        Column(verticalArrangement = Arrangement.spacedBy(GiSpace.x4)) {
            GiUserMessage(text = "Is Apple a buy?")
            GiThinkingIndicator(status = "Reading the news…")
            GiAssistantMessage(name = "GPT Investor", text = "Apple looks steady", streaming = true)
            GiAssistantMessage(
                name = "GPT Investor",
                text = "Apple looks steady. Services keep growing and phones sold well. Not financial advice."
            ) {
                GiIconButton(
                    icon = GiIcons.copy,
                    contentDescription = "Copy answer",
                    onClick = {},
                    variant = GiIconButtonVariant.Ghost
                )
                GiIconToggleButton(
                    checked = helpful,
                    onCheckedChange = { helpful = it },
                    icon = GiIcons.thumbsUp,
                    checkedIcon = GiIcons.thumbsUpFill,
                    contentDescription = "Helpful",
                    variant = GiIconButtonVariant.Ghost
                )
                GiIconToggleButton(
                    checked = false,
                    onCheckedChange = {},
                    icon = GiIcons.thumbsDown,
                    checkedIcon = GiIcons.thumbsDownFill,
                    contentDescription = "Not helpful",
                    variant = GiIconButtonVariant.Ghost
                )
            }
            GiAnswerError(message = "Couldn't finish this answer.", retryText = "Try again", onRetry = {})
            GiAnswerError(
                title = "Couldn't generate an answer.",
                message = "You're offline. Check your connection and try again.",
                retryText = "Try again",
                onRetry = {}
            )
        }
    }
}

@PreviewLightDark
@Preview(name = "200%", fontScale = 2f)
@Composable
private fun GiAssistantMessageCollapsePreview() {
    GiPreviewSurface {
        var collapsed by remember { mutableStateOf(true) }
        val answer = "Johnson & Johnson has raised its dividend for more than 60 years in a row. Its healthcare " +
            "business throws off steady cash, which has supported the payout through several downturns. " +
            "Medical device sales recently missed forecasts, so watch the next few quarters."
        Column(verticalArrangement = Arrangement.spacedBy(GiSpace.x4)) {
            GiAssistantMessage(
                name = "GPT Investor",
                disclaimer = "Not financial advice.",
                collapsed = collapsed,
                onToggleCollapse = { collapsed = !collapsed },
                showMoreText = "Show more",
                showLessText = "Show less"
            ) {
                GiText(text = answer, style = GiTextStyle.Body)
            }
            GiAssistantMessage(
                name = "GPT Investor",
                disclaimer = "Not financial advice.",
                collapsed = true,
                onToggleCollapse = {},
                showMoreText = "Show more",
                showLessText = "Show less"
            ) {
                GiText(text = "Short answers never show the toggle.", style = GiTextStyle.Body)
            }
        }
    }
}
