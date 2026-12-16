package com.thejawnpaul.gptinvestor.features.splash

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.thejawnpaul.gptinvestor.Res
import com.thejawnpaul.gptinvestor.app_loading
import com.thejawnpaul.gptinvestor.loading_coin_apple
import com.thejawnpaul.gptinvestor.loading_coin_gptinvestor
import com.thejawnpaul.gptinvestor.loading_coin_gtco
import com.thejawnpaul.gptinvestor.loading_coin_microsoft
import com.thejawnpaul.gptinvestor.loading_coin_mtn
import com.thejawnpaul.gptinvestor.loading_coin_nvidia
import com.thejawnpaul.gptinvestor.loading_coin_tesla
import com.thejawnpaul.gptinvestor.loading_coin_zenith
import com.thejawnpaul.gptinvestor.theme.GPTInvestorTheme
import com.thejawnpaul.gptinvestor.theme.GiAuthTheme
import com.thejawnpaul.gptinvestor.theme.GiEasing
import com.thejawnpaul.gptinvestor.theme.GiIconSize
import com.thejawnpaul.gptinvestor.theme.GiMotion
import com.thejawnpaul.gptinvestor.theme.GiSpace
import com.thejawnpaul.gptinvestor.theme.GiTheme
import com.thejawnpaul.gptinvestor.theme.Res as GiRes
import com.thejawnpaul.gptinvestor.theme.components.GiIcons
import com.thejawnpaul.gptinvestor.theme.components.GiText
import com.thejawnpaul.gptinvestor.theme.components.GiTextStyle
import com.thejawnpaul.gptinvestor.theme.gpt_investor
import com.thejawnpaul.gptinvestor.theme.isReducedMotionEnabled
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.compose.resources.getDrawableResourceBytes
import org.jetbrains.compose.resources.getSystemResourceEnvironment
import org.jetbrains.compose.resources.stringResource

private const val HALF_TURN_SECONDS = 0.8f
private const val SPEED_SWING = 0.4f
private const val SPRITE_POSES = 36
private const val SPRITE_COLUMNS = 6
private const val FLIPS_PER_LOOP = 4
private const val COIN_PLACES = 3

private const val DP_PER_UNIT = 132f / 7.4f
private val RowWidth = 132.dp
private val RowHeight = 48.dp
private val SpriteSize = (2.4f * DP_PER_UNIT).dp
private val CoinPitch = (2.35f * DP_PER_UNIT).dp
private val LogoBottom = 88.dp

private val CoinOrder: List<List<DrawableResource>> = listOf(
    listOf(
        Res.drawable.loading_coin_gptinvestor,
        Res.drawable.loading_coin_mtn,
        Res.drawable.loading_coin_apple,
        Res.drawable.loading_coin_zenith
    ),
    listOf(
        Res.drawable.loading_coin_apple,
        Res.drawable.loading_coin_gptinvestor,
        Res.drawable.loading_coin_mtn,
        Res.drawable.loading_coin_tesla
    ),
    listOf(
        Res.drawable.loading_coin_gtco,
        Res.drawable.loading_coin_nvidia,
        Res.drawable.loading_coin_gptinvestor,
        Res.drawable.loading_coin_microsoft
    )
)

@Composable
fun BlankStartScreen(modifier: Modifier = Modifier) {
    StartScreenFrame(modifier = modifier)
}

@Composable
fun CoinStartScreen(onCoinsAppear: () -> Unit, modifier: Modifier = Modifier, contentModifier: Modifier = Modifier) {
    StartScreenFrame(modifier = modifier, contentModifier = contentModifier) {
        LoadingCoins(
            onFirstFrame = onCoinsAppear,
            modifier = Modifier.align(Alignment.Center).then(contentModifier)
        )
    }
}

@Composable
private fun StartScreenFrame(
    modifier: Modifier = Modifier,
    contentModifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit = {}
) {
    GiAuthTheme {
        val colors = GiTheme.colors
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(colors.bg)
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) awaitPointerEvent().changes.forEach { it.consume() }
                    }
                }
        ) {
            content()
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .then(contentModifier)
                    .padding(bottom = LogoBottom),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(GiSpace.x2)
            ) {
                Icon(
                    imageVector = GiIcons.mark,
                    contentDescription = null,
                    modifier = Modifier.size(GiIconSize.lg),
                    tint = colors.ink
                )
                GiText(
                    text = stringResource(GiRes.string.gpt_investor),
                    style = GiTextStyle.Label,
                    color = colors.ink
                )
            }
        }
    }
}

@Composable
private fun LoadingCoins(onFirstFrame: () -> Unit, modifier: Modifier = Modifier) {
    val sheets = produceState<Map<DrawableResource, ImageBitmap>?>(null) {
        value = try {
            withContext(Dispatchers.Default) {
                val environment = getSystemResourceEnvironment()
                CoinOrder.flatten().distinct().map { coin ->
                    async { coin to getDrawableResourceBytes(environment, coin).decodeToImageBitmap() }
                }.awaitAll().toMap()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            emptyMap()
        }
    }.value
    val seconds = remember { mutableFloatStateOf(0f) }
    val reducedMotion = isReducedMotionEnabled()
    val loadingLabel = stringResource(Res.string.app_loading)
    val alpha by animateFloatAsState(
        targetValue = if (sheets == null) 0f else 1f,
        animationSpec = if (reducedMotion) snap() else tween(GiMotion.FAST, easing = GiEasing.emphasised),
        label = "coinsAlpha"
    )

    val firstFrame by rememberUpdatedState(onFirstFrame)
    LaunchedEffect(sheets, reducedMotion) {
        if (sheets == null) return@LaunchedEffect
        val start = withFrameNanos { it }
        firstFrame()
        if (reducedMotion || sheets.isEmpty()) return@LaunchedEffect
        while (true) {
            withFrameNanos { now -> seconds.floatValue = (now - start) / 1_000_000_000f }
        }
    }

    Canvas(
        modifier = modifier
            .size(RowWidth, RowHeight)
            .graphicsLayer { this.alpha = alpha }
            .semantics { contentDescription = loadingLabel }
    ) {
        if (sheets.isNullOrEmpty()) return@Canvas
        val t = seconds.floatValue
        val sprite = SpriteSize.toPx()
        val pitch = CoinPitch.toPx()
        for (place in 0 until COIN_PLACES) {
            val u = t / HALF_TURN_SECONDS - place.toFloat() / COIN_PLACES
            val turned = u - SPEED_SWING / (2f * PI.toFloat()) * sin(2f * PI.toFloat() * u)
            val pose = ((turned - floor(turned)) * SPRITE_POSES).roundToInt() % SPRITE_POSES
            val flips = floor(u + 0.5f).toInt().mod(FLIPS_PER_LOOP)
            val sheet = sheets.getValue(CoinOrder[place][flips])
            val frame = sheet.width / SPRITE_COLUMNS
            val centreX = size.width / 2f + (place - 1) * pitch
            drawImage(
                image = sheet,
                srcOffset = IntOffset((pose % SPRITE_COLUMNS) * frame, (pose / SPRITE_COLUMNS) * frame),
                srcSize = IntSize(frame, frame),
                dstOffset = IntOffset((centreX - sprite / 2f).roundToInt(), ((size.height - sprite) / 2f).roundToInt()),
                dstSize = IntSize(sprite.roundToInt(), sprite.roundToInt()),
                filterQuality = FilterQuality.Medium
            )
        }
    }
}

@Preview
@Composable
private fun CoinStartScreenPreview() {
    GPTInvestorTheme {
        CoinStartScreen(onCoinsAppear = {})
    }
}

@Preview
@Composable
private fun BlankStartScreenPreview() {
    GPTInvestorTheme {
        BlankStartScreen()
    }
}
