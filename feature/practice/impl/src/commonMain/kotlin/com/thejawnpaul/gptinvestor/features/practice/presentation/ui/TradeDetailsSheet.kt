package com.thejawnpaul.gptinvestor.features.practice.presentation.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.thejawnpaul.gptinvestor.core.format.currentNumberStyle
import com.thejawnpaul.gptinvestor.features.practice.domain.model.Money
import com.thejawnpaul.gptinvestor.features.practice.domain.model.TradeDetails
import com.thejawnpaul.gptinvestor.features.practice.presentation.formatDayMonth
import com.thejawnpaul.gptinvestor.features.practice.presentation.formatMoney
import com.thejawnpaul.gptinvestor.features.practice.presentation.formatPercent
import com.thejawnpaul.gptinvestor.features.practice.presentation.formatShares
import com.thejawnpaul.gptinvestor.features.practice.presentation.isFlat
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.TradeDetailsUiState
import com.thejawnpaul.gptinvestor.practice.Res
import com.thejawnpaul.gptinvestor.practice.practice_bought_at
import com.thejawnpaul.gptinvestor.practice.practice_details_bought_today
import com.thejawnpaul.gptinvestor.practice.practice_details_title
import com.thejawnpaul.gptinvestor.practice.practice_gain
import com.thejawnpaul.gptinvestor.practice.practice_held_days
import com.thejawnpaul.gptinvestor.practice.practice_held_return_in_dollars
import com.thejawnpaul.gptinvestor.practice.practice_history_sold
import com.thejawnpaul.gptinvestor.practice.practice_loss
import com.thejawnpaul.gptinvestor.practice.practice_now
import com.thejawnpaul.gptinvestor.practice.practice_return_in_dollars
import com.thejawnpaul.gptinvestor.practice.practice_share
import com.thejawnpaul.gptinvestor.practice.practice_shares
import com.thejawnpaul.gptinvestor.practice.practice_side_sell
import com.thejawnpaul.gptinvestor.practice.practice_sold_at
import com.thejawnpaul.gptinvestor.practice.practice_sold_on
import com.thejawnpaul.gptinvestor.theme.GiSpace
import com.thejawnpaul.gptinvestor.theme.GiTheme
import com.thejawnpaul.gptinvestor.theme.Res as GiRes
import com.thejawnpaul.gptinvestor.theme.close
import com.thejawnpaul.gptinvestor.theme.components.GiBottomSheet
import com.thejawnpaul.gptinvestor.theme.components.GiButton
import com.thejawnpaul.gptinvestor.theme.components.GiButtonSize
import com.thejawnpaul.gptinvestor.theme.components.GiButtonVariant
import com.thejawnpaul.gptinvestor.theme.components.GiDivider
import com.thejawnpaul.gptinvestor.theme.components.GiIcons
import com.thejawnpaul.gptinvestor.theme.components.GiListGroup
import com.thejawnpaul.gptinvestor.theme.components.GiText
import com.thejawnpaul.gptinvestor.theme.components.GiTextStyle
import kotlin.time.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TradeDetailsSheet(
    state: TradeDetailsUiState,
    onSell: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val details = state.trade
    val sale = details.sale
    GiBottomSheet(
        onDismissRequest = onDismiss,
        title = stringResource(
            if (sale != null) Res.string.practice_history_sold else Res.string.practice_details_title,
            details.ticker
        ),
        closeContentDescription = stringResource(GiRes.string.close),
        modifier = modifier
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(GiSpace.x4)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(GiSpace.x3),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GiText(
                        text = formatPercent(details.returnPct),
                        style = GiTextStyle.Hero,
                        color = when {
                            isFlat(details.returnPct) -> GiTheme.colors.ink
                            details.returnPct < 0 -> GiTheme.colors.loss
                            else -> GiTheme.colors.gain
                        },
                        modifier = Modifier.weight(1f)
                    )
                    if (sale == null) {
                        GiButton(
                            text = stringResource(Res.string.practice_side_sell),
                            onClick = onSell,
                            size = GiButtonSize.Small,
                            variant = GiButtonVariant.Secondary
                        )
                    }
                }
                returnCaption(details)?.let {
                    GiText(text = it, style = GiTextStyle.MetaRelaxed, color = GiTheme.colors.muted)
                }
            }
            GiListGroup {
                DetailRow(stringResource(Res.string.practice_shares), formatShares(details.shares))
                details.boughtPrice?.let {
                    GiDivider()
                    DetailRow(stringResource(Res.string.practice_bought_at), formatMoney(it))
                }
                GiDivider()
                DetailRow(
                    stringResource(if (sale != null) Res.string.practice_sold_at else Res.string.practice_now),
                    formatMoney(details.price)
                )
                sale?.let {
                    GiDivider()
                    DetailRow(
                        stringResource(if (it.gain.amount < 0) Res.string.practice_loss else Res.string.practice_gain),
                        signedMoney(it.gain)
                    )
                }
            }
            if (state.canShare) {
                GiButton(
                    text = stringResource(Res.string.practice_share),
                    onClick = onShare,
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = GiIcons.shareNetwork
                )
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .heightIn(min = 48.dp)
            .padding(horizontal = GiSpace.x4, vertical = GiSpace.x3),
        horizontalArrangement = Arrangement.spacedBy(GiSpace.x3),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GiText(
            text = label,
            style = GiTextStyle.LabelRegular,
            color = GiTheme.colors.muted,
            modifier = Modifier.weight(1f)
        )
        GiText(text = value, style = GiTextStyle.Label, maxLines = 1)
    }
}

@Composable
private fun returnCaption(details: TradeDetails): String? {
    val held = heldText(details)
    return when {
        !details.pricedOutsideDollars -> held
        held == null -> stringResource(Res.string.practice_return_in_dollars)
        else -> stringResource(Res.string.practice_held_return_in_dollars, held)
    }
}

@Composable
internal fun heldText(details: TradeDetails): String? {
    details.sale?.let { sale ->
        return sale.soldAt?.let { stringResource(Res.string.practice_sold_on, formatDayMonth(it)) }
    }
    val boughtAt = details.boughtAt ?: return null
    val zone = TimeZone.currentSystemDefault()
    val days = boughtAt.toLocalDateTime(zone).date.daysUntil(Clock.System.now().toLocalDateTime(zone).date)
    return if (days <= 0) {
        stringResource(Res.string.practice_details_bought_today)
    } else {
        pluralStringResource(Res.plurals.practice_held_days, days, days)
    }
}

internal fun signedMoney(money: Money): String =
    if (money.amount > 0) currentNumberStyle().signed("+", formatMoney(money)) else formatMoney(money)
