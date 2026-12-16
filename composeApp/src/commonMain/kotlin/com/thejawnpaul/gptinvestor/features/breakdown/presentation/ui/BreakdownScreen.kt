package com.thejawnpaul.gptinvestor.features.breakdown.presentation.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.thejawnpaul.gptinvestor.Res
import com.thejawnpaul.gptinvestor.breakdown_back_to_discover
import com.thejawnpaul.gptinvestor.breakdown_closing
import com.thejawnpaul.gptinvestor.breakdown_coming_soon
import com.thejawnpaul.gptinvestor.breakdown_headline
import com.thejawnpaul.gptinvestor.breakdown_join_failed
import com.thejawnpaul.gptinvestor.breakdown_joined_body
import com.thejawnpaul.gptinvestor.breakdown_joined_body_no_email
import com.thejawnpaul.gptinvestor.breakdown_joined_title
import com.thejawnpaul.gptinvestor.breakdown_question_buy
import com.thejawnpaul.gptinvestor.breakdown_question_price
import com.thejawnpaul.gptinvestor.breakdown_question_safe
import com.thejawnpaul.gptinvestor.breakdown_questions_label
import com.thejawnpaul.gptinvestor.breakdown_sign_in_to_join
import com.thejawnpaul.gptinvestor.core.ui.Brand3dIcon
import com.thejawnpaul.gptinvestor.core.ui.Brand3dImage
import com.thejawnpaul.gptinvestor.discover_breakdown_title
import com.thejawnpaul.gptinvestor.features.breakdown.presentation.state.BreakdownUiState
import com.thejawnpaul.gptinvestor.features.breakdown.presentation.viewmodel.BreakdownEvent
import com.thejawnpaul.gptinvestor.join_the_waitlist
import com.thejawnpaul.gptinvestor.theme.GPTInvestorTheme
import com.thejawnpaul.gptinvestor.theme.GiEasing
import com.thejawnpaul.gptinvestor.theme.GiMotion
import com.thejawnpaul.gptinvestor.theme.GiRadius
import com.thejawnpaul.gptinvestor.theme.GiSpace
import com.thejawnpaul.gptinvestor.theme.GiTheme
import com.thejawnpaul.gptinvestor.theme.Res as GiRes
import com.thejawnpaul.gptinvestor.theme.back
import com.thejawnpaul.gptinvestor.theme.components.GiButton
import com.thejawnpaul.gptinvestor.theme.components.GiDivider
import com.thejawnpaul.gptinvestor.theme.components.GiEyebrow
import com.thejawnpaul.gptinvestor.theme.components.GiText
import com.thejawnpaul.gptinvestor.theme.components.GiTextStyle
import com.thejawnpaul.gptinvestor.theme.components.GiTopBar
import com.thejawnpaul.gptinvestor.theme.isReducedMotionEnabled
import org.jetbrains.compose.resources.stringResource

private val HeroIconSize = 176.dp
private val JoinedIconSize = 160.dp
private val BubbleStart = RoundedCornerShape(12.dp, 12.dp, 12.dp, 4.dp)
private val BubbleEnd = RoundedCornerShape(12.dp, 12.dp, 4.dp, 12.dp)

@Composable
fun BreakdownScreen(state: BreakdownUiState, onEvent: (BreakdownEvent) -> Unit, modifier: Modifier = Modifier) {
    val reducedMotion = isReducedMotionEnabled()
    Scaffold(
        modifier = modifier,
        containerColor = GiTheme.colors.bg,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            GiTopBar(
                title = stringResource(Res.string.discover_breakdown_title),
                onBack = { onEvent(BreakdownEvent.GoBack) },
                backContentDescription = stringResource(GiRes.string.back)
            )
        },
        bottomBar = {
            AnimatedVisibility(
                visible = !state.joined,
                enter = EnterTransition.None,
                exit = if (reducedMotion) {
                    fadeOut(tween(GiMotion.FAST))
                } else {
                    fadeOut(tween(GiMotion.FAST)) + slideOutVertically(GiMotion.smooth()) { it }
                }
            ) {
                JoinBar(state = state, onJoin = { onEvent(BreakdownEvent.Join) })
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            AnimatedContent(
                targetState = state.joined,
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(tween(GiMotion.FAST)) togetherWith fadeOut(tween(GiMotion.FAST))
                    } else {
                        fadeIn(tween(GiMotion.BASE, easing = GiEasing.emphasised)) +
                            scaleIn(GiMotion.smooth(), initialScale = GiMotion.ENTER_SCALE) togetherWith
                            fadeOut(tween(GiMotion.FAST, easing = GiEasing.emphasised))
                    }
                },
                label = "breakdownJoined"
            ) { joined ->
                if (joined) {
                    Joined(email = state.email, onBack = { onEvent(BreakdownEvent.GoBack) })
                } else {
                    ComingSoon()
                }
            }
        }
    }
}

@Composable
private fun ComingSoon() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = GiSpace.gutter, end = GiSpace.gutter, top = GiSpace.x3, bottom = GiSpace.sectionGap),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(GiSpace.sectionGap)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(GiRadius.lg)
                .background(GiTheme.colors.violetSoft)
                .padding(start = GiSpace.x5, end = GiSpace.x5, top = GiSpace.x3, bottom = GiSpace.x6),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(GiSpace.x2)
        ) {
            Brand3dImage(
                icon = Brand3dIcon.Report,
                modifier = Modifier.size(HeroIconSize).padding(bottom = GiSpace.x2)
            )
            GlassChip(text = stringResource(Res.string.breakdown_coming_soon))
            GiText(
                text = stringResource(Res.string.breakdown_headline),
                modifier = Modifier.semantics { heading() },
                style = GiTextStyle.PageTitle,
                textAlign = TextAlign.Center
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(GiSpace.x2)
        ) {
            GiEyebrow(text = stringResource(Res.string.breakdown_questions_label))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(GiSpace.x2, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(GiSpace.x2)
            ) {
                QuestionBubble(text = stringResource(Res.string.breakdown_question_buy), shape = BubbleStart)
                QuestionBubble(text = stringResource(Res.string.breakdown_question_safe), shape = BubbleEnd)
                QuestionBubble(text = stringResource(Res.string.breakdown_question_price), shape = BubbleStart)
            }
        }
        GiText(
            text = stringResource(Res.string.breakdown_closing),
            style = GiTextStyle.Body,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun JoinBar(state: BreakdownUiState, onJoin: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().background(GiTheme.colors.bg)) {
        GiDivider()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = GiSpace.gutter, vertical = GiSpace.x4),
            verticalArrangement = Arrangement.spacedBy(GiSpace.x3)
        ) {
            if (state.joinFailed) {
                GiText(
                    text = stringResource(Res.string.breakdown_join_failed),
                    modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
                    style = GiTextStyle.Caption,
                    color = GiTheme.colors.error,
                    textAlign = TextAlign.Center
                )
            }
            GiButton(
                text = stringResource(
                    if (!state.canJoinWaitlist) Res.string.breakdown_sign_in_to_join else Res.string.join_the_waitlist
                ),
                onClick = onJoin,
                modifier = Modifier.fillMaxWidth(),
                enabled = state.isReady,
                loading = state.isJoinBusy
            )
        }
    }
}

@Composable
private fun Joined(email: String?, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = GiSpace.gutter)
            .padding(top = GiSpace.x10),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(GiSpace.x4)
    ) {
        Brand3dImage(icon = Brand3dIcon.Bell, modifier = Modifier.size(JoinedIconSize))
        GiText(
            text = stringResource(Res.string.breakdown_joined_title),
            modifier = Modifier.semantics {
                heading()
                liveRegion = LiveRegionMode.Polite
            },
            style = GiTextStyle.PageTitle,
            textAlign = TextAlign.Center
        )
        GiText(
            text = email?.let { stringResource(Res.string.breakdown_joined_body, it) }
                ?: stringResource(Res.string.breakdown_joined_body_no_email),
            style = GiTextStyle.Body,
            textAlign = TextAlign.Center
        )
        GiButton(
            text = stringResource(Res.string.breakdown_back_to_discover),
            onClick = onBack,
            modifier = Modifier.padding(top = GiSpace.x2)
        )
    }
}

@Composable
private fun GlassChip(text: String) {
    GiText(
        text = text,
        modifier = Modifier
            .clip(GiRadius.xs)
            .background(GiTheme.colors.raised.copy(alpha = GLASS_ALPHA))
            .padding(horizontal = GiSpace.x2, vertical = GiSpace.x1),
        style = GiTextStyle.Meta,
        color = GiTheme.colors.ink,
        fontWeight = FontWeight.Medium
    )
}

private const val GLASS_ALPHA = 0.55f

@Composable
private fun QuestionBubble(text: String, shape: RoundedCornerShape) {
    GiText(
        text = text,
        modifier = Modifier
            .heightIn(min = 32.dp)
            .clip(shape)
            .background(GiTheme.colors.raised)
            .border(1.dp, GiTheme.colors.line, shape)
            .padding(horizontal = GiSpace.x3, vertical = 6.dp),
        style = GiTextStyle.BodySmall,
        color = GiTheme.colors.ink,
        fontWeight = FontWeight.Medium
    )
}

@PreviewLightDark
@Preview(name = "200%", fontScale = 2f)
@Composable
private fun BreakdownComingSoonPreview() {
    GPTInvestorTheme { BreakdownScreen(state = BreakdownUiState(), onEvent = {}) }
}

@PreviewLightDark
@Composable
private fun BreakdownJoinedPreview() {
    GPTInvestorTheme {
        BreakdownScreen(state = BreakdownUiState(joined = true, email = "diogo@example.com"), onEvent = {})
    }
}
