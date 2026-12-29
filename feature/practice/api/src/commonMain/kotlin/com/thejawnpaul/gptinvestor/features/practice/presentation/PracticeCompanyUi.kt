package com.thejawnpaul.gptinvestor.features.practice.presentation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.thejawnpaul.gptinvestor.features.practice.domain.HeldShares
import com.thejawnpaul.gptinvestor.features.practice.domain.WaitingOrder
import com.thejawnpaul.gptinvestor.practice.api.Res
import com.thejawnpaul.gptinvestor.practice.api.practice_add_reason
import com.thejawnpaul.gptinvestor.practice.api.practice_bought_on
import com.thejawnpaul.gptinvestor.practice.api.practice_bought_today
import com.thejawnpaul.gptinvestor.practice.api.practice_buy
import com.thejawnpaul.gptinvestor.practice.api.practice_buy_order_waiting
import com.thejawnpaul.gptinvestor.practice.api.practice_buy_waiting
import com.thejawnpaul.gptinvestor.practice.api.practice_buys_at
import com.thejawnpaul.gptinvestor.practice.api.practice_sell_waiting
import com.thejawnpaul.gptinvestor.practice.api.practice_sells_at
import com.thejawnpaul.gptinvestor.practice.api.practice_share_count
import com.thejawnpaul.gptinvestor.practice.api.practice_trade
import com.thejawnpaul.gptinvestor.practice.api.practice_why_bought
import com.thejawnpaul.gptinvestor.practice.api.practice_you_hold
import com.thejawnpaul.gptinvestor.practice.api.practice_your_shares
import com.thejawnpaul.gptinvestor.theme.GiControlHeight
import com.thejawnpaul.gptinvestor.theme.GiIconSize
import com.thejawnpaul.gptinvestor.theme.GiMotion
import com.thejawnpaul.gptinvestor.theme.GiSpace
import com.thejawnpaul.gptinvestor.theme.GiTheme
import com.thejawnpaul.gptinvestor.theme.components.GiButton
import com.thejawnpaul.gptinvestor.theme.components.GiButtonSize
import com.thejawnpaul.gptinvestor.theme.components.GiButtonVariant
import com.thejawnpaul.gptinvestor.theme.components.GiDivider
import com.thejawnpaul.gptinvestor.theme.components.GiIcons
import com.thejawnpaul.gptinvestor.theme.components.GiListGroup
import com.thejawnpaul.gptinvestor.theme.components.GiText
import com.thejawnpaul.gptinvestor.theme.components.GiTextStyle
import com.thejawnpaul.gptinvestor.theme.isReducedMotionEnabled
import kotlin.time.Instant
import org.jetbrains.compose.resources.stringResource

@Composable
fun PracticeTradePill(holds: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val reducedMotion = isReducedMotionEnabled()
    AnimatedContent(
        targetState = holds,
        modifier = modifier,
        transitionSpec = {
            if (reducedMotion) {
                EnterTransition.None togetherWith ExitTransition.None using null
            } else {
                fadeIn(tween(GiMotion.BASE, delayMillis = GiMotion.FAST)) togetherWith
                    fadeOut(tween(GiMotion.FAST)) using
                    SizeTransform(clip = false) { _, _ -> GiMotion.smooth() }
            }
        },
        contentAlignment = Alignment.CenterEnd,
        label = "practice-pill"
    ) { held ->
        GiButton(
            text = stringResource(if (held) Res.string.practice_trade else Res.string.practice_buy),
            onClick = onClick,
            size = GiButtonSize.Medium,
            variant = GiButtonVariant.Secondary,
            leadingIcon = if (held) GiIcons.arrowsDownUp else GiIcons.chartLineUp
        )
    }
}

@Composable
fun PracticePosition(
    holding: HeldShares?,
    waitingOrder: WaitingOrder?,
    onHoldingClick: () -> Unit,
    onWaitingClick: () -> Unit,
    onReasonClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (holding == null && waitingOrder == null) return
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(GiSpace.x2)) {
        if (holding != null) {
            GiText(
                text = stringResource(Res.string.practice_your_shares),
                style = GiTextStyle.FieldLabel,
                color = GiTheme.colors.muted,
                modifier = Modifier.padding(horizontal = GiSpace.x1).semantics { heading() }
            )
        }
        GiListGroup {
            holding?.let {
                HoldingRow(it, onHoldingClick)
                if (it.canGiveReason) {
                    GiDivider()
                    ReasonRow(it.reason?.label, onReasonClick)
                }
            }
            if (holding != null && waitingOrder != null) GiDivider()
            waitingOrder?.let { WaitingRow(it, onWaitingClick) }
        }
    }
}

@Composable
fun holdingText(shares: String): String = stringResource(Res.string.practice_you_hold, formatShares(shares))

@Composable
fun buyWaitingText(): String = stringResource(Res.string.practice_buy_order_waiting)

@Composable
private fun HoldingRow(holding: HeldShares, onClick: () -> Unit) {
    val colors = GiTheme.colors
    PositionRow(onClick) {
        Column(modifier = Modifier.weight(1f)) {
            GiText(
                text = stringResource(Res.string.practice_share_count, formatShares(holding.shares)),
                style = GiTextStyle.Label
            )
            holding.boughtAt?.let {
                GiText(text = boughtText(it), style = GiTextStyle.Meta, color = colors.muted)
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            holding.value?.let { GiText(text = formatMoney(it), style = GiTextStyle.Label, maxLines = 1) }
            GiText(
                text = formatPercent(holding.gainPct),
                style = GiTextStyle.Delta,
                color = when {
                    isFlat(holding.gainPct) -> colors.muted
                    holding.gainPct < 0 -> colors.loss
                    else -> colors.gain
                },
                maxLines = 1
            )
        }
    }
}

@Composable
private fun boughtText(at: Instant): String = if (rememberFillTime(at).day == FillDay.Today) {
    stringResource(Res.string.practice_bought_today)
} else {
    stringResource(Res.string.practice_bought_on, remember(at) { formatDayMonth(at) })
}

@Composable
private fun ReasonRow(reason: String?, onClick: () -> Unit) {
    PositionRow(onClick) {
        GiText(
            text = stringResource(Res.string.practice_why_bought),
            style = GiTextStyle.Label,
            modifier = Modifier.weight(1f)
        )
        GiText(
            text = reason ?: stringResource(Res.string.practice_add_reason),
            style = GiTextStyle.LabelRegular,
            color = GiTheme.colors.muted,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun WaitingRow(order: WaitingOrder, onClick: () -> Unit) {
    val title = when (order) {
        is WaitingOrder.Buy -> stringResource(Res.string.practice_buy_waiting, formatMoney(order.amount, true))
        is WaitingOrder.Sell -> stringResource(Res.string.practice_sell_waiting, formatShares(order.shares))
    }
    val time = order.fillsAt?.let { fillTimeText(it) }
    PositionRow(onClick) {
        GiText(text = title, style = GiTextStyle.Label, modifier = Modifier.weight(1f))
        time?.let {
            GiText(
                text = stringResource(
                    if (order is WaitingOrder.Buy) Res.string.practice_buys_at else Res.string.practice_sells_at,
                    it
                ),
                style = GiTextStyle.Meta,
                color = GiTheme.colors.muted,
                textAlign = TextAlign.End
            )
        }
    }
}

@Composable
private fun PositionRow(onClick: () -> Unit, content: @Composable RowScope.() -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(interactionSource = interactionSource, indication = null, role = Role.Button, onClick = onClick)
            .background(if (isPressed) GiTheme.colors.ink.copy(alpha = GiMotion.PRESSED_ALPHA) else Color.Transparent)
            .heightIn(min = GiControlHeight.search)
            .padding(horizontal = GiSpace.x4, vertical = GiSpace.x3),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(GiSpace.x3)
    ) {
        content()
        Icon(
            imageVector = GiIcons.caretRight,
            contentDescription = null,
            modifier = Modifier.size(GiIconSize.sm),
            tint = GiTheme.colors.muted
        )
    }
}
