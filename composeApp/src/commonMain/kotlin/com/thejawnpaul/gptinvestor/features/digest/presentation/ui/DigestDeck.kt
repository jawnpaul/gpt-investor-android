package com.thejawnpaul.gptinvestor.features.digest.presentation.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.thejawnpaul.gptinvestor.Res
import com.thejawnpaul.gptinvestor.digest_deck_card
import com.thejawnpaul.gptinvestor.digest_deck_locked_title
import com.thejawnpaul.gptinvestor.digest_deck_next
import com.thejawnpaul.gptinvestor.digest_deck_open
import com.thejawnpaul.gptinvestor.digest_deck_previous
import com.thejawnpaul.gptinvestor.digest_deck_strip
import com.thejawnpaul.gptinvestor.digest_deck_unlock
import com.thejawnpaul.gptinvestor.features.digest.presentation.formatPriceChange
import com.thejawnpaul.gptinvestor.theme.GiEasing
import com.thejawnpaul.gptinvestor.theme.GiEdge
import com.thejawnpaul.gptinvestor.theme.GiElevation
import com.thejawnpaul.gptinvestor.theme.GiMotion
import com.thejawnpaul.gptinvestor.theme.GiRadius
import com.thejawnpaul.gptinvestor.theme.GiSpace
import com.thejawnpaul.gptinvestor.theme.GiTheme
import com.thejawnpaul.gptinvestor.theme.components.GiButton
import com.thejawnpaul.gptinvestor.theme.components.GiButtonSize
import com.thejawnpaul.gptinvestor.theme.components.GiIconButton
import com.thejawnpaul.gptinvestor.theme.components.GiIcons
import com.thejawnpaul.gptinvestor.theme.components.GiLogoTile
import com.thejawnpaul.gptinvestor.theme.components.GiText
import com.thejawnpaul.gptinvestor.theme.components.GiTextStyle
import com.thejawnpaul.gptinvestor.theme.isReducedMotionEnabled
import kotlin.math.abs
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private const val FLY_ROTATION = 12f
private const val CARD_MAX_HEIGHT = 480
private const val LOCKED_SCRIM_ALPHA = 0.6f
private const val FLING_VELOCITY_DP = 800
private const val EDGE_RESISTANCE = 0.25f

@Composable
internal fun DigestDeck(
    cards: List<DigestDeckCard>,
    onOpen: (String) -> Unit,
    onCardChange: (String, DigestDeckMove) -> Unit,
    onUnlockPremium: () -> Unit,
    modifier: Modifier = Modifier
) {
    var currentTicker by rememberSaveable { mutableStateOf<String?>(null) }
    val current = cards.indexOfFirst { it.ticker == currentTicker }.coerceAtLeast(0)
    val reduced = isReducedMotionEnabled()
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    val fade = remember { Animatable(1f) }
    val showingPrevious by remember { derivedStateOf { offset.value > 0f } }
    var busy by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val density = LocalDensity.current
        val out = with(density) { maxWidth.toPx() } * 1.1f
        val threshold = out * 0.25f
        val lift = with(density) { 40.dp.toPx() }
        val flingVelocity = with(density) { FLING_VELOCITY_DP.dp.toPx() }
        val dir = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
        LaunchedEffect(out) { offset.updateBounds(lowerBound = -out, upperBound = out) }
        val cardHeight = (maxHeight - 196.dp).coerceIn(280.dp, CARD_MAX_HEIGHT.dp)

        fun moveTo(target: Int, exitOffset: Float, move: DigestDeckMove, velocity: Float) {
            if (busy || target !in cards.indices || target == current) return
            busy = true
            scope.launch {
                try {
                    if (reduced) {
                        fade.animateTo(0f, tween(GiMotion.FAST, easing = GiEasing.standard))
                    } else {
                        offset.animateTo(exitOffset, GiMotion.snappy(), initialVelocity = velocity)
                    }
                    currentTicker = cards[target].ticker
                    onCardChange(cards[target].ticker, move)
                    offset.snapTo(0f)
                    if (reduced) fade.animateTo(1f, tween(GiMotion.FAST, easing = GiEasing.standard))
                } finally {
                    busy = false
                }
            }
        }

        fun next(move: DigestDeckMove, velocity: Float = 0f) = moveTo(current + 1, -out, move, velocity)

        fun previous(move: DigestDeckMove, velocity: Float = 0f) = moveTo(current - 1, out, move, velocity)

        Column(modifier = Modifier.fillMaxSize()) {
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .height(cardHeight)
                    .fillMaxWidth()
                    .padding(horizontal = GiSpace.x8)
                    .pointerInput(current, cards, out, dir, reduced) {
                        val tracker = VelocityTracker()
                        var drag = 0f
                        try {
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    tracker.resetTracking()
                                    drag = offset.value
                                },
                                onDragEnd = {
                                    if (busy) return@detectHorizontalDragGestures
                                    val velocity = tracker.calculateVelocity().x * dir
                                    val v = drag
                                    val forward = v <= 0f && (v < -threshold || velocity < -flingVelocity)
                                    val back = v >= 0f && (v > threshold || velocity > flingVelocity)
                                    when {
                                        forward && current < cards.lastIndex -> next(DigestDeckMove.Swipe, velocity)
                                        back && current > 0 -> previous(DigestDeckMove.Swipe, velocity)
                                        else -> scope.launch {
                                            offset.animateTo(0f, GiMotion.snappy(), initialVelocity = velocity)
                                        }
                                    }
                                },
                                onDragCancel = {
                                    if (!busy) scope.launch { offset.animateTo(0f, GiMotion.snappy()) }
                                }
                            ) { change, amount ->
                                tracker.addPosition(change.uptimeMillis, change.position)
                                change.consume()
                                if (busy) return@detectHorizontalDragGestures
                                val delta = amount * dir
                                val atEnd = (drag + delta < 0 && current >= cards.lastIndex) ||
                                    (drag + delta > 0 && current <= 0)
                                drag += if (atEnd) delta * EDGE_RESISTANCE else delta
                                val target = drag
                                scope.launch { offset.snapTo(target) }
                            }
                        } finally {
                            if (!busy && offset.value != 0f) {
                                scope.launch { offset.animateTo(0f, GiMotion.snappy()) }
                            }
                        }
                    },
                contentAlignment = Alignment.TopCenter
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (current + 3 <= cards.lastIndex) {
                        BehindCard(
                            fill = GiTheme.colors.chip,
                            modifier = Modifier.graphicsLayer {
                                alpha = (-offset.value / out).coerceIn(0f, 1f)
                                translationX = -10.dp.toPx() * dir
                                translationY = 6.dp.toPx()
                                rotationZ = -3f * dir
                            }
                        )
                    }
                    if (current + 2 <= cards.lastIndex) {
                        BehindCard(
                            fill = GiTheme.colors.chip,
                            modifier = Modifier.graphicsLayer {
                                val leaving = (-offset.value / out).coerceIn(0f, 1f)
                                translationX = lerp(-10.dp.toPx(), 10.dp.toPx(), leaving) * dir
                                translationY = lerp(6.dp.toPx(), 2.dp.toPx(), leaving)
                                rotationZ = lerp(-3f, 2.5f, leaving) * dir
                            }
                        )
                    }
                    if (current + 1 <= cards.lastIndex) {
                        BehindCard(
                            fill = GiTheme.colors.tile,
                            modifier = Modifier.graphicsLayer {
                                val settle = 1 - (-offset.value / out).coerceIn(0f, 1f)
                                translationX = 10.dp.toPx() * settle * dir
                                translationY = 2.dp.toPx() * settle
                                rotationZ = 2.5f * settle * dir
                            }
                        )
                    }
                    key(cards[current].ticker) {
                        CardFace(
                            card = cards[current],
                            onOpen = onOpen,
                            onUnlockPremium = onUnlockPremium,
                            modifier = Modifier.graphicsLayer {
                                val x = offset.value.coerceAtMost(0f)
                                alpha = fade.value
                                translationX = x * dir
                                translationY = abs(x) / out * lift
                                rotationZ = x / out * FLY_ROTATION * dir
                            }
                        )
                    }
                    if (showingPrevious && current > 0) {
                        key(cards[current - 1].ticker) {
                            CardFace(
                                card = cards[current - 1],
                                onOpen = onOpen,
                                onUnlockPremium = onUnlockPremium,
                                modifier = Modifier.graphicsLayer {
                                    val back = offset.value - out
                                    alpha = fade.value
                                    translationX = back * dir
                                    translationY = abs(back) / out * lift
                                    rotationZ = back / out * FLY_ROTATION * dir
                                }
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(GiSpace.x10))
            LogoStrip(
                cards = cards,
                current = current,
                reduced = reduced,
                onSelect = {
                    if (!busy && it != current && offset.value == 0f) {
                        currentTicker = cards[it].ticker
                        onCardChange(cards[it].ticker, DigestDeckMove.Strip)
                    }
                }
            )
            Spacer(Modifier.weight(1f).heightIn(min = GiSpace.x7))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(GiSpace.x4, Alignment.CenterHorizontally)
            ) {
                GiIconButton(
                    icon = GiIcons.arrowLeft,
                    contentDescription = stringResource(Res.string.digest_deck_previous),
                    onClick = { previous(DigestDeckMove.Arrow) },
                    enabled = current > 0
                )
                GiIconButton(
                    icon = GiIcons.arrowRight,
                    contentDescription = stringResource(Res.string.digest_deck_next),
                    onClick = { next(DigestDeckMove.Arrow) },
                    enabled = current < cards.lastIndex
                )
            }
            Spacer(Modifier.height(GiSpace.x10))
        }
    }
}

@Composable
private fun BehindCard(fill: Color, modifier: Modifier = Modifier) {
    val colors = GiTheme.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .dropShadow(GiRadius.lg, GiElevation.lift(colors.isDark))
            .clip(GiRadius.lg)
            .background(fill)
            .border(GiEdge.width, colors.line, GiRadius.lg)
            .clearAndSetSemantics { }
    )
}

@Composable
private fun CardFace(
    card: DigestDeckCard,
    onOpen: (String) -> Unit,
    onUnlockPremium: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = GiTheme.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .dropShadow(GiRadius.lg, GiElevation.overlay(colors.isDark))
            .clip(GiRadius.lg)
            .background(colors.raised)
            .border(GiEdge.width, colors.line, GiRadius.lg)
    ) {
        when (card) {
            is DigestDeckCard.Open -> CardContent(
                card = card,
                exchange = card.exchange,
                title = card.headline,
                body = card.body,
                onOpen = { onOpen(card.ticker) },
                modifier = Modifier.clickable { onOpen(card.ticker) }
            )
            is DigestDeckCard.Locked -> {
                val title = stringResource(Res.string.digest_deck_locked_title, card.name)
                CardContent(
                    card = card,
                    exchange = null,
                    title = title,
                    body = null,
                    onOpen = onUnlockPremium,
                    modifier = Modifier
                        .blur(8.dp)
                        .clearAndSetSemantics { contentDescription = title }
                )
                Box(
                    Modifier
                        .matchParentSize()
                        .background(colors.raised.copy(alpha = LOCKED_SCRIM_ALPHA))
                )
                GiButton(
                    text = stringResource(Res.string.digest_deck_unlock),
                    onClick = onUnlockPremium,
                    size = GiButtonSize.Medium,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
    }
}

@Composable
private fun CardContent(
    card: DigestDeckCard,
    exchange: String?,
    title: String,
    body: String?,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = GiTheme.colors
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(start = GiSpace.x5, end = GiSpace.x5, top = GiSpace.x5, bottom = GiSpace.x6),
        verticalArrangement = Arrangement.spacedBy(GiSpace.x4)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(GiSpace.x3)) {
            GiLogoTile(initials = card.initials, imageUrl = card.logoUrl)
            Column(modifier = Modifier.weight(1f)) {
                GiText(text = card.displayTicker, style = GiTextStyle.Label, maxLines = 1)
                exchange?.let {
                    GiText(text = it, style = GiTextStyle.Meta, color = colors.muted, maxLines = 1)
                }
            }
            GiIconButton(
                icon = GiIcons.arrowUpRight,
                contentDescription = stringResource(Res.string.digest_deck_open, card.name),
                onClick = onOpen
            )
        }
        GiText(text = title, style = GiTextStyle.ScreenTitle, maxLines = 4, overflow = TextOverflow.Ellipsis)
        if (body != null) {
            GiText(
                text = body,
                style = GiTextStyle.Body,
                color = colors.body,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        } else {
            Spacer(Modifier.weight(1f))
        }
        Box(Modifier.fillMaxWidth().height(GiEdge.width).background(colors.line))
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(GiSpace.x4)) {
            GiText(
                text = card.name,
                style = GiTextStyle.StatNumber,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            val priceChange = card.priceChange
            if (priceChange != null) {
                GiText(
                    text = formatPriceChange(priceChange),
                    style = GiTextStyle.ScreenTitle,
                    color = when {
                        priceChange > 0 -> colors.gain
                        priceChange < 0 -> colors.loss
                        else -> colors.muted
                    },
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun LogoStrip(cards: List<DigestDeckCard>, current: Int, reduced: Boolean, onSelect: (Int) -> Unit) {
    val colors = GiTheme.colors
    val scroll = rememberScrollState()
    val density = LocalDensity.current
    val slotCenters = remember { mutableStateMapOf<Int, Float>() }
    val ringX = remember { Animatable(Float.NaN) }
    LaunchedEffect(current) {
        val viewport = snapshotFlow { scroll.viewportSize }.first { it > 0 }
        val target = snapshotFlow { slotCenters[current] }.filterNotNull().first()
        launch {
            if (ringX.value.isNaN() || reduced) ringX.snapTo(target) else ringX.animateTo(target, GiMotion.snappy())
        }
        val start = with(density) { GiSpace.x4.toPx() }
        scroll.animateScrollTo((start + target - viewport / 2f).toInt().coerceAtLeast(0))
    }
    val stripLabel = stringResource(Res.string.digest_deck_strip)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = stripLabel }
            .horizontalScroll(scroll)
            .padding(horizontal = GiSpace.x4)
            .drawWithContent {
                drawContent()
                val x = ringX.value
                if (!x.isNaN()) {
                    val stroke = RING_STROKE.toPx()
                    val side = (LOGO_SIZE + (RING_GAP + RING_STROKE) * 2).toPx() - stroke
                    drawRoundRect(
                        color = colors.ink,
                        topLeft = Offset(x - side / 2, (size.height - side) / 2),
                        size = Size(side, side),
                        cornerRadius = CornerRadius((LOGO_RADIUS + RING_GAP + RING_STROKE / 2).toPx()),
                        style = Stroke(stroke)
                    )
                }
            },
        horizontalArrangement = Arrangement.spacedBy(GiSpace.x1, Alignment.CenterHorizontally)
    ) {
        cards.forEachIndexed { i, card ->
            val on = i == current
            val alpha by animateFloatAsState(
                targetValue = if (on) 1f else DIMMED_ALPHA,
                animationSpec = if (reduced) snap() else tween(GiMotion.FAST, easing = GiEasing.standard)
            )
            val position = stringResource(Res.string.digest_deck_card, i + 1, cards.size)
            Box(
                modifier = Modifier
                    .size(GiSpace.touchTarget)
                    .onPlaced { slotCenters[i] = it.positionInParent().x + it.size.width / 2f }
                    .clip(GiRadius.sm)
                    .clickable { onSelect(i) }
                    .semantics {
                        contentDescription = card.name
                        stateDescription = position
                        selected = on
                    },
                contentAlignment = Alignment.Center
            ) {
                GiLogoTile(
                    initials = card.initials,
                    imageUrl = card.logoUrl,
                    size = LOGO_SIZE,
                    modifier = Modifier.graphicsLayer { this.alpha = alpha }
                )
            }
        }
    }
}

private val LOGO_SIZE = 28.dp
private val LOGO_RADIUS = 8.dp
private val RING_GAP = 2.dp
private val RING_STROKE = 2.dp
private const val DIMMED_ALPHA = 0.45f
