package com.thejawnpaul.gptinvestor.features.authentication.presentation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thejawnpaul.gptinvestor.authentication.Res
import com.thejawnpaul.gptinvestor.authentication.auth_have_account_lead
import com.thejawnpaul.gptinvestor.authentication.auth_landing_headline
import com.thejawnpaul.gptinvestor.authentication.splash_coins_poster
import com.thejawnpaul.gptinvestor.theme.GPTInvestorTheme
import com.thejawnpaul.gptinvestor.theme.GiAuthTheme
import com.thejawnpaul.gptinvestor.theme.GiIconSize
import com.thejawnpaul.gptinvestor.theme.GiSpace
import com.thejawnpaul.gptinvestor.theme.GiTheme
import com.thejawnpaul.gptinvestor.theme.Res as GiRes
import com.thejawnpaul.gptinvestor.theme.components.GiButton
import com.thejawnpaul.gptinvestor.theme.components.GiFillScrollColumn
import com.thejawnpaul.gptinvestor.theme.components.GiIcons
import com.thejawnpaul.gptinvestor.theme.components.GiText
import com.thejawnpaul.gptinvestor.theme.components.GiTextStyle
import com.thejawnpaul.gptinvestor.theme.continue_
import com.thejawnpaul.gptinvestor.theme.gpt_investor
import com.thejawnpaul.gptinvestor.theme.isReducedMotionEnabled
import com.thejawnpaul.gptinvestor.theme.login
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun DefaultAuthenticationScreen(onEvent: (DefaultAuthenticationEvent) -> Unit, modifier: Modifier = Modifier) {
    GiAuthTheme {
        val colors = GiTheme.colors
        GiFillScrollColumn(
            modifier = modifier
                .fillMaxSize()
                .background(colors.bg)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(top = GiSpace.x2, bottom = GiSpace.x4)
        ) {
            CoinLoop(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .heightIn(min = CoinLoopMinHeight)
            )
            Spacer(modifier = Modifier.height(CoinLoopGap))
            Column(modifier = Modifier.padding(horizontal = GiSpace.gutter)) {
                Row(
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
                Text(
                    text = stringResource(Res.string.auth_landing_headline),
                    modifier = Modifier
                        .padding(top = GiSpace.x4)
                        .semantics { heading() },
                    style = GiTheme.type.display.copy(lineHeight = 40.sp, lineBreak = LineBreak.Heading),
                    color = colors.ink
                )
                GiButton(
                    text = stringResource(GiRes.string.continue_),
                    onClick = { onEvent(DefaultAuthenticationEvent.SignUp) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = GiSpace.x8)
                )
                AuthFooterLink(
                    prefix = stringResource(Res.string.auth_have_account_lead),
                    action = stringResource(GiRes.string.login),
                    onClick = { onEvent(DefaultAuthenticationEvent.LogIn) },
                    modifier = Modifier.padding(top = GiSpace.x1, bottom = GiSpace.x6)
                )
            }
        }
    }
}

@OptIn(ExperimentalResourceApi::class)
@Composable
private fun CoinLoop(modifier: Modifier = Modifier) {
    val bg = GiTheme.colors.bg
    val reducedMotion = isReducedMotionEnabled()
    val videoUri = produceState<String?>(null) { value = Res.getUri("files/splash_coins_loop.mp4") }.value
    var videoShowing by remember { mutableStateOf(false) }
    BoxWithConstraints(
        modifier = modifier.clipToBounds().clearAndSetSemantics {
        },
        contentAlignment = Alignment.Center
    ) {
        val scale = maxOf(maxWidth / SOURCE_WIDTH, maxHeight / SOURCE_HEIGHT)
        val media = Modifier.requiredSize(width = scale * VIDEO_WIDTH, height = scale * VIDEO_HEIGHT)
        if (!videoShowing) {
            Image(
                painter = painterResource(Res.drawable.splash_coins_poster),
                contentDescription = null,
                modifier = media,
                contentScale = ContentScale.FillBounds
            )
        }
        if (!reducedMotion && videoUri != null) {
            CoinLoopVideo(uri = videoUri, onFirstFrame = { videoShowing = true }, modifier = media)
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to bg,
                        0.16f to Color.Transparent,
                        0.78f to Color.Transparent,
                        1f to bg
                    )
                )
        )
    }
}

private val CoinLoopMinHeight = 240.dp
private val CoinLoopGap = 64.dp
private const val SOURCE_WIDTH = 1080f
private const val SOURCE_HEIGHT = 1496f
private const val VIDEO_WIDTH = 640f
private const val VIDEO_HEIGHT = 1488f

@Preview
@Composable
private fun DefaultAuthenticationScreenPreview() {
    GPTInvestorTheme {
        DefaultAuthenticationScreen(onEvent = {})
    }
}
