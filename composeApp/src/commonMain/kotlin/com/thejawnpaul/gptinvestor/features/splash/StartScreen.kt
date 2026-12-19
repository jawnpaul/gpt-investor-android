package com.thejawnpaul.gptinvestor.features.splash

import androidx.compose.foundation.Image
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thejawnpaul.gptinvestor.Res
import com.thejawnpaul.gptinvestor.app_loading
import com.thejawnpaul.gptinvestor.loading_coins_poster_dark
import com.thejawnpaul.gptinvestor.loading_coins_poster_light
import com.thejawnpaul.gptinvestor.theme.GPTInvestorTheme
import com.thejawnpaul.gptinvestor.theme.GiAuthTheme
import com.thejawnpaul.gptinvestor.theme.GiIconSize
import com.thejawnpaul.gptinvestor.theme.GiSpace
import com.thejawnpaul.gptinvestor.theme.GiTheme
import com.thejawnpaul.gptinvestor.theme.Res as GiRes
import com.thejawnpaul.gptinvestor.theme.components.GiIcons
import com.thejawnpaul.gptinvestor.theme.components.GiText
import com.thejawnpaul.gptinvestor.theme.components.GiTextStyle
import com.thejawnpaul.gptinvestor.theme.gpt_investor
import com.thejawnpaul.gptinvestor.theme.isReducedMotionEnabled
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

// The coins are one 3.2 s looping clip per theme, rendered at 3x (396 x 168 px) for this 132 x 56 dp box.
private val CoinsWidth = 132.dp
private val CoinsHeight = 56.dp
private val LogoBottom = 88.dp
private const val COINS_LIGHT = "files/loading_coins_light.mp4"
private const val COINS_DARK = "files/loading_coins_dark.mp4"

// If the clip hasn't drawn by then, carry on with the still frame so the start screen never hangs.
private const val VIDEO_WAIT_MS = 1_000L

/** Shown while the sign-in state is read; matches Android's launch screen, light or dark. */
@Composable
fun BlankStartScreen(isDark: Boolean, modifier: Modifier = Modifier) {
    StartScreenFrame(isDark = isDark, modifier = modifier)
}

/** Light or dark to match the app; the dark one is the sign-in black, like Android's launch screen. */
@Composable
fun CoinStartScreen(isDark: Boolean, onCoinsAppear: () -> Unit, modifier: Modifier = Modifier) {
    StartScreenFrame(isDark = isDark, modifier = modifier) {
        LoadingCoins(isDark = isDark, onFirstFrame = onCoinsAppear, modifier = Modifier.align(Alignment.Center))
    }
}

@Composable
private fun StartScreenFrame(
    isDark: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit = {}
) {
    if (isDark) {
        GiAuthTheme { StartScreenContent(modifier = modifier, content = content) }
    } else {
        StartScreenContent(modifier = modifier, content = content)
    }
}

@Composable
private fun StartScreenContent(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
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

@Composable
private fun LoadingCoins(isDark: Boolean, onFirstFrame: () -> Unit, modifier: Modifier = Modifier) {
    val reducedMotion = isReducedMotionEnabled()
    val loadingLabel = stringResource(Res.string.app_loading)
    val firstFrame by rememberUpdatedState(onFirstFrame)
    Box(
        modifier = modifier
            .size(CoinsWidth, CoinsHeight)
            .semantics { contentDescription = loadingLabel }
    ) {
        // The clip's first frame, shown until the clip draws and kept as the still for reduced motion.
        Image(
            painter = painterResource(
                if (isDark) Res.drawable.loading_coins_poster_dark else Res.drawable.loading_coins_poster_light
            ),
            contentDescription = null,
            modifier = Modifier.fillMaxSize()
        )
        if (reducedMotion) {
            LaunchedEffect(Unit) { firstFrame() }
        } else {
            val uri = remember(isDark) { Res.getUri(if (isDark) COINS_DARK else COINS_LIGHT) }
            LoopingVideo(uri = uri, onFirstFrame = { firstFrame() }, modifier = Modifier.fillMaxSize())
            LaunchedEffect(Unit) {
                delay(VIDEO_WAIT_MS)
                firstFrame()
            }
        }
    }
}

@Preview
@Composable
private fun CoinStartScreenPreview() {
    GPTInvestorTheme {
        CoinStartScreen(isDark = true, onCoinsAppear = {})
    }
}

@Preview
@Composable
private fun BlankStartScreenPreview() {
    GPTInvestorTheme {
        BlankStartScreen(isDark = true)
    }
}
