package com.thejawnpaul.gptinvestor.features.company.presentation.ui.brief

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.EaseOutQuart
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.thejawnpaul.gptinvestor.Res
import com.thejawnpaul.gptinvestor.features.practice.presentation.PracticeTradePill
import com.thejawnpaul.gptinvestor.got_it
import com.thejawnpaul.gptinvestor.theme.GiMotion
import com.thejawnpaul.gptinvestor.theme.GiSpace
import com.thejawnpaul.gptinvestor.theme.GiTheme
import com.thejawnpaul.gptinvestor.theme.components.GiCoachMark
import com.thejawnpaul.gptinvestor.theme.components.GiCoachMarkRow
import com.thejawnpaul.gptinvestor.theme.components.GiIcons
import com.thejawnpaul.gptinvestor.theme.isReducedMotionEnabled
import com.thejawnpaul.gptinvestor.trade_spotlight_desc
import com.thejawnpaul.gptinvestor.trade_spotlight_title
import org.jetbrains.compose.resources.stringResource

@Composable
fun CompanyTradeTip(
    visible: Boolean,
    holds: Boolean,
    onDismiss: () -> Unit,
    onTrade: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = isReducedMotionEnabled()
    NavigationBackHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        isBackEnabled = visible,
        onBackCompleted = onDismiss
    )
    AnimatedVisibility(
        visible = visible,
        modifier = modifier.fillMaxSize(),
        enter = fadeIn(tween(GiMotion.BASE, easing = EaseOutQuart)),
        exit = fadeOut(tween(GiMotion.FAST, easing = LinearEasing))
    ) {
        val density = LocalDensity.current
        var pillWidth by remember { mutableIntStateOf(0) }
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(GiTheme.colors.scrim)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = GiSpace.x2, end = GiSpace.gutter)
                    .height(GiSpace.touchTarget),
                contentAlignment = Alignment.Center
            ) {
                PracticeTradePill(
                    holds = holds,
                    onClick = onTrade,
                    modifier = Modifier.onSizeChanged { pillWidth = it.width }
                )
            }
            GiCoachMark(
                title = stringResource(Res.string.trade_spotlight_title),
                actionText = stringResource(Res.string.got_it),
                onAction = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = TRADE_CARD_TOP, start = GiSpace.gutter, end = GiSpace.gutter)
                    .animateEnterExit(
                        enter = if (reducedMotion) {
                            EnterTransition.None
                        } else {
                            scaleIn(
                                animationSpec = GiMotion.smooth(),
                                initialScale = TRADE_CARD_INITIAL_SCALE,
                                transformOrigin = TRADE_CARD_ORIGIN
                            )
                        },
                        exit = ExitTransition.None
                    ),
                caretEndOffset = { caretEndFor(with(density) { pillWidth.toDp() }) }
            ) {
                GiCoachMarkRow(icon = GiIcons.chartLineUp, text = stringResource(Res.string.trade_spotlight_desc))
            }
        }
    }
}

private fun caretEndFor(targetWidth: Dp): Dp = (targetWidth / 2 - CARET_HALF_WIDTH).coerceAtLeast(0.dp)

private val CARET_HALF_WIDTH = 6.dp
private val TRADE_CARD_TOP = GiSpace.x2 + GiSpace.touchTarget + GiSpace.x3
private const val TRADE_CARD_INITIAL_SCALE = 0.96f
private val TRADE_CARD_ORIGIN = TransformOrigin(pivotFractionX = 0.85f, pivotFractionY = 0f)
