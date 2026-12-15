package com.thejawnpaul.gptinvestor.features.authentication.presentation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.thejawnpaul.gptinvestor.authentication.Res
import com.thejawnpaul.gptinvestor.authentication.auth_usp_carousel
import com.thejawnpaul.gptinvestor.authentication.auth_usp_explained
import com.thejawnpaul.gptinvestor.authentication.auth_usp_news
import com.thejawnpaul.gptinvestor.authentication.auth_usp_watch
import com.thejawnpaul.gptinvestor.theme.GiRadius
import com.thejawnpaul.gptinvestor.theme.GiSpace
import com.thejawnpaul.gptinvestor.theme.GiTheme
import com.thejawnpaul.gptinvestor.theme.components.GiText
import com.thejawnpaul.gptinvestor.theme.components.GiTextStyle
import com.thejawnpaul.gptinvestor.theme.isReducedMotionEnabled
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun UspCarousel(modifier: Modifier = Modifier) {
    val reducedMotion = isReducedMotionEnabled()
    var index by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(SLIDE_MS.toLong())
            index = (index + 1) % UspSlides.size
        }
    }
    val description = stringResource(Res.string.auth_usp_carousel)
    Column(
        modifier = modifier.semantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(GiSpace.x6)
    ) {
        AnimatedContent(
            targetState = index,
            transitionSpec = {
                fadeIn(tween(FADE_MS, delayMillis = FADE_MS, easing = LinearEasing)) togetherWith
                    fadeOut(tween(FADE_MS, easing = LinearEasing))
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 228.dp),
            label = "usp"
        ) { slide ->
            UspSlideView(slide = UspSlides[slide], animate = !reducedMotion)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            UspSlides.indices.forEach { i -> UspIndicator(active = i == index) }
        }
    }
}

@Composable
private fun UspIndicator(active: Boolean) {
    val colors = GiTheme.colors
    val width by animateDpAsState(if (active) 20.dp else 6.dp, tween(FADE_MS), label = "uspDotWidth")
    val color by animateColorAsState(if (active) colors.ink else colors.line, tween(FADE_MS), label = "uspDotColor")
    Box(modifier = Modifier.size(width = width, height = 6.dp).background(color, GiRadius.full))
}

@Composable
private fun UspSlideView(slide: UspSlide, animate: Boolean) {
    val colors = GiTheme.colors
    val ink = colors.ink
    val time = remember { Animatable(if (animate) 0f else slide.endMs) }
    LaunchedEffect(animate) {
        if (animate) {
            time.animateTo(
                slide.endMs,
                tween(slide.endMs.toInt(), delayMillis = FADE_MS, easing = LinearEasing)
            )
        }
    }
    val paths = remember(slide) { slide.lines.map { PathParser().parsePathString(it.d).toPath() } }
    val measures = remember(paths) { paths.map { path -> PathMeasure().apply { setPath(path, false) } } }
    val segments = remember(paths) { paths.map { Path() } }
    val stroke = remember { Stroke(width = 1.5f, cap = StrokeCap.Round, join = StrokeJoin.Round) }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(GiSpace.x5)
    ) {
        Canvas(modifier = Modifier.width(200.dp).height(160.dp)) {
            val t = time.value
            scale(size.width / ART_W, size.height / ART_H, pivot = Offset.Zero) {
                slide.lines.forEachIndexed { i, line ->
                    val progress = FastOutSlowInEasing.transform(((t - line.step * STEP_MS) / DRAW_MS).coerceIn(0f, 1f))
                    if (progress <= 0f) return@forEachIndexed
                    val segment = if (progress >= 1f) {
                        paths[i]
                    } else {
                        segments[i].apply {
                            rewind()
                            measures[i].getSegment(0f, measures[i].length * progress, this, true)
                        }
                    }
                    val color = if (line.accent) UspAccent else ink
                    if (line.ring) {
                        rotate(ringAngle(t), pivot = RingPivot) { drawPath(segment, color, style = stroke) }
                    } else {
                        drawPath(segment, color, style = stroke)
                    }
                }
                val dotAlpha = ((t - DOT_MS) / DOT_FADE_MS).coerceIn(0f, 1f)
                slide.dots.forEach { dot ->
                    drawCircle(UspAccent.copy(alpha = dotAlpha), radius = dot.r, center = Offset(dot.x, dot.y))
                }
            }
        }
        GiText(
            text = stringResource(slide.text),
            style = GiTextStyle.Input,
            color = ink,
            textAlign = TextAlign.Center
        )
    }
}

private fun ringAngle(t: Float): Float {
    val p = (t - RING_MS) / RING_STEP_MS
    return when {
        p <= 0f || p >= 4f -> 0f
        p < 1f -> 14f * p
        p < 2f -> 14f - 26f * (p - 1f)
        p < 3f -> -12f + 20f * (p - 2f)
        else -> 8f - 8f * (p - 3f)
    }
}

private class UspLine(val d: String, val step: Int, val accent: Boolean, val ring: Boolean = false)
private class UspDot(val x: Float, val y: Float, val r: Float)
private class UspSlide(val text: StringResource, val lines: List<UspLine>, val dots: List<UspDot>) {
    val endMs: Float = maxOf(
        lines.maxOf { it.step * STEP_MS + DRAW_MS },
        if (dots.isEmpty()) 0f else DOT_MS + DOT_FADE_MS,
        if (lines.any { it.ring }) RING_MS + 4 * RING_STEP_MS else 0f
    )
}

private val UspAccent = Color(0xFF9D8CFF)
private val RingPivot = Offset(168f, 12f)
private const val ART_W = 200f
private const val ART_H = 160f
private const val SLIDE_MS = 4000
private const val FADE_MS = 360
private const val STEP_MS = 250f
private const val DRAW_MS = 1200f
private const val DOT_MS = 1200f
private const val DOT_FADE_MS = 300f
private const val RING_MS = 1400f
private const val RING_STEP_MS = 80f

private val UspSlides = listOf(
    UspSlide(
        text = Res.string.auth_usp_explained,
        lines = listOf(
            UspLine(
                "M52 14h96a12 12 0 0 1 12 12v108a12 12 0 0 1 -12 12h-96a12 12 0 0 1 -12 -12v-108a12 12 0 0 1 12 -12Z",
                0,
                false
            ),
            UspLine("M52 36a8 8 0 1 0 16 0a8 8 0 1 0 -16 0", 1, false),
            UspLine("M76 36h48", 1, false),
            UspLine("M56 100l18-12 14 6 18-22 16 8 22-26", 2, true),
            UspLine("M56 118h88", 3, false),
            UspLine("M56 130h56", 3, false)
        ),
        dots = listOf(UspDot(144f, 54f, 3.5f))
    ),
    UspSlide(
        text = Res.string.auth_usp_news,
        lines = listOf(
            UspLine(
                "M20 14h70a10 10 0 0 1 10 10v50a10 10 0 0 1 -10 10h-70a10 10 0 0 1 -10 -10v-50a10 10 0 0 1 10 -10Z",
                0,
                false
            ),
            UspLine("M24 24h20a4 4 0 0 1 4 4v14a4 4 0 0 1 -4 4h-20a4 4 0 0 1 -4 -4v-14a4 4 0 0 1 4 -4Z", 1, false),
            UspLine("M56 32h34", 1, false),
            UspLine("M20 62h60", 1, false),
            UspLine("M100 49c22 0 26 52 26 37", 2, true),
            UspLine(
                "M114 86h68a10 10 0 0 1 10 10v42a10 10 0 0 1 -10 10h-68a10 10 0 0 1 -10 -10v-42a10 10 0 0 1 10 -10Z",
                2,
                false
            ),
            UspLine("M114 102a6 6 0 1 0 12 0a6 6 0 1 0 -12 0", 3, false),
            UspLine("M116 136l14-8 12 4 16-14 18-12", 3, true)
        ),
        dots = listOf(UspDot(100f, 49f, 3f), UspDot(176f, 106f, 3.5f))
    ),
    UspSlide(
        text = Res.string.auth_usp_watch,
        lines = listOf(
            UspLine(
                "M20 18h108a12 12 0 0 1 12 12v110a12 12 0 0 1 -12 12h-108a12 12 0 0 1 -12 -12v-110a12 12 0 0 1 12 -12Z",
                0,
                false
            ),
            UspLine("M20 46a8 8 0 1 0 16 0a8 8 0 1 0 -16 0", 1, false),
            UspLine("M44 46h44", 1, false),
            UspLine("M20 85a8 8 0 1 0 16 0a8 8 0 1 0 -16 0", 2, false),
            UspLine("M44 85h44", 2, false),
            UspLine("M96 92l10-3 10 4 12-16", 3, true),
            UspLine("M20 124a8 8 0 1 0 16 0a8 8 0 1 0 -16 0", 2, false),
            UspLine("M44 124h44", 2, false),
            UspLine("M156 38V24a12 12 0 0 1 24 0v14l6 7h-36l6-7Z", 4, true, ring = true),
            UspLine("M163 52a5 5 0 0 0 10 0", 4, true, ring = true)
        ),
        dots = listOf(UspDot(180f, 12f, 3.5f))
    )
)
