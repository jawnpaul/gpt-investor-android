package com.thejawnpaul.gptinvestor.features.practice.presentation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.thejawnpaul.gptinvestor.features.practice.domain.WaitingOrder
import com.thejawnpaul.gptinvestor.features.practice.domain.model.Money
import com.thejawnpaul.gptinvestor.practice.api.Res
import com.thejawnpaul.gptinvestor.practice.api.practice_buy_waiting
import com.thejawnpaul.gptinvestor.practice.api.practice_card_buys
import com.thejawnpaul.gptinvestor.practice.api.practice_card_sells
import com.thejawnpaul.gptinvestor.practice.api.practice_portfolio
import com.thejawnpaul.gptinvestor.practice.api.practice_portfolio_metal
import com.thejawnpaul.gptinvestor.practice.api.practice_sell_waiting
import com.thejawnpaul.gptinvestor.practice.api.practice_share_results
import com.thejawnpaul.gptinvestor.theme.GiMotion
import com.thejawnpaul.gptinvestor.theme.GiRadius
import com.thejawnpaul.gptinvestor.theme.GiSpace
import com.thejawnpaul.gptinvestor.theme.GiTheme
import com.thejawnpaul.gptinvestor.theme.components.GiDeltaPill
import com.thejawnpaul.gptinvestor.theme.components.GiText
import com.thejawnpaul.gptinvestor.theme.components.GiTextStyle
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val CardArt = 96.dp
private val CardArtBleed = 12.dp

@Composable
fun PracticePortfolioCard(
    total: Money,
    returnPct: Double,
    modifier: Modifier = Modifier,
    waitingOrder: WaitingOrder? = null,
    onClick: (() -> Unit)? = null,
    onShare: (() -> Unit)? = null
) {
    val colors = GiTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(GiRadius.lg)
            .background(colors.violetSoft)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            )
            .background(if (isPressed) colors.ink.copy(alpha = GiMotion.PRESSED_ALPHA) else Color.Transparent)
            .padding(horizontal = GiSpace.x5, vertical = GiSpace.x4),
        horizontalArrangement = Arrangement.spacedBy(GiSpace.x4),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(GiSpace.x1)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(GiSpace.x3),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GiText(
                    text = stringResource(Res.string.practice_portfolio),
                    style = GiTextStyle.MetaRelaxed,
                    color = colors.body
                )
                if (onShare != null) {
                    PracticeShareIcon(
                        contentDescription = stringResource(Res.string.practice_share_results),
                        onClick = onShare,
                        tint = colors.body
                    )
                }
            }
            GiText(text = formatMoney(total), style = GiTextStyle.PageTitle, maxLines = 1)
            if (waitingOrder != null) {
                WaitingLine(waitingOrder)
            } else {
                GiDeltaPill(percent = returnPct)
            }
        }
        Image(
            painter = painterResource(Res.drawable.practice_portfolio_metal),
            contentDescription = null,
            modifier = Modifier.layout { measurable, _ ->
                val art = CardArt.roundToPx()
                val bleed = CardArtBleed.roundToPx()
                val placeable = measurable.measure(Constraints.fixed(art, art))
                layout(art - bleed, art - bleed * 2) { placeable.place(0, -bleed) }
            }
        )
    }
}

@Composable
private fun WaitingLine(order: WaitingOrder) {
    val time = order.fillsAt?.let { fillTimeText(it) }
    GiText(
        text = when (order) {
            is WaitingOrder.Buy -> if (time != null) {
                stringResource(Res.string.practice_card_buys, formatMoney(order.amount, true), time)
            } else {
                stringResource(Res.string.practice_buy_waiting, formatMoney(order.amount, true))
            }
            is WaitingOrder.Sell -> if (time != null) {
                stringResource(Res.string.practice_card_sells, formatShares(order.shares), time)
            } else {
                stringResource(Res.string.practice_sell_waiting, formatShares(order.shares))
            }
        },
        style = GiTextStyle.MetaRelaxed,
        color = GiTheme.colors.body
    )
}
