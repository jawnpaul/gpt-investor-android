package com.thejawnpaul.gptinvestor.features.practice.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.InvestorHoldingsContent
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.InvestorHoldingsUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.InvestorStockUi
import com.thejawnpaul.gptinvestor.practice.Res
import com.thejawnpaul.gptinvestor.practice.practice_investor_add_reason
import com.thejawnpaul.gptinvestor.practice.practice_investor_empty
import com.thejawnpaul.gptinvestor.practice.practice_investor_empty_you
import com.thejawnpaul.gptinvestor.practice.practice_investor_error
import com.thejawnpaul.gptinvestor.practice.practice_investor_error_you
import com.thejawnpaul.gptinvestor.practice.practice_investor_loading
import com.thejawnpaul.gptinvestor.practice.practice_investor_you_title
import com.thejawnpaul.gptinvestor.practice.practice_leaderboard_investor
import com.thejawnpaul.gptinvestor.theme.GiIconSize
import com.thejawnpaul.gptinvestor.theme.GiMotion
import com.thejawnpaul.gptinvestor.theme.GiRadius
import com.thejawnpaul.gptinvestor.theme.GiSpace
import com.thejawnpaul.gptinvestor.theme.GiTheme
import com.thejawnpaul.gptinvestor.theme.Res as GiRes
import com.thejawnpaul.gptinvestor.theme.close
import com.thejawnpaul.gptinvestor.theme.components.GiBottomSheet
import com.thejawnpaul.gptinvestor.theme.components.GiButton
import com.thejawnpaul.gptinvestor.theme.components.GiDeltaPill
import com.thejawnpaul.gptinvestor.theme.components.GiDivider
import com.thejawnpaul.gptinvestor.theme.components.GiIcons
import com.thejawnpaul.gptinvestor.theme.components.GiListGroup
import com.thejawnpaul.gptinvestor.theme.components.GiLogoTile
import com.thejawnpaul.gptinvestor.theme.components.GiSkeleton
import com.thejawnpaul.gptinvestor.theme.components.GiText
import com.thejawnpaul.gptinvestor.theme.components.GiTextStyle
import com.thejawnpaul.gptinvestor.theme.components.isLargeText
import com.thejawnpaul.gptinvestor.theme.try_again
import org.jetbrains.compose.resources.stringResource

private const val SKELETON_ROWS = 3

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun InvestorHoldingsSheet(
    sheet: InvestorHoldingsUi,
    onOpenStock: (String) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    GiBottomSheet(
        onDismissRequest = onDismiss,
        title = if (sheet.isYou) {
            stringResource(Res.string.practice_investor_you_title)
        } else {
            stringResource(Res.string.practice_leaderboard_investor, sheet.investorNumber.toString())
        },
        closeContentDescription = stringResource(GiRes.string.close),
        modifier = modifier,
        sheetState = sheetState,
        scrollable = false
    ) {
        Folding(
            target = sheet.content,
            contentKey = { it::class },
            modifier = Modifier.weight(1f, fill = false),
            isSettled = { sheetState.currentValue == SheetValue.Expanded && !sheetState.isAnimationRunning }
        ) { content ->
            when (content) {
                InvestorHoldingsContent.Loading -> HoldingsLoading()

                InvestorHoldingsContent.Failed -> HoldingsFailed(isYou = sheet.isYou, onRetry = onRetry)

                is InvestorHoldingsContent.Loaded -> if (content.stocks.isEmpty()) {
                    Message(
                        stringResource(
                            if (sheet.isYou) {
                                Res.string.practice_investor_empty_you
                            } else {
                                Res.string.practice_investor_empty
                            }
                        )
                    )
                } else {
                    HoldingsList(stocks = content.stocks, onOpenStock = onOpenStock)
                }
            }
        }
    }
}

@Composable
private fun HoldingsFailed(isYou: Boolean, onRetry: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(GiSpace.x4)) {
        Message(
            stringResource(if (isYou) Res.string.practice_investor_error_you else Res.string.practice_investor_error)
        )
        GiButton(
            text = stringResource(GiRes.string.try_again),
            onClick = onRetry,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun Message(text: String) {
    GiText(
        text = text,
        style = GiTextStyle.Body,
        color = GiTheme.colors.body,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    )
}

@Composable
private fun HoldingsList(stocks: List<InvestorStockUi>, onOpenStock: (String) -> Unit) {
    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        GiListGroup {
            stocks.forEachIndexed { index, stock ->
                if (index > 0) GiDivider()
                StockRow(stock = stock, onClick = { onOpenStock(stock.ticker) })
            }
        }
    }
}

@Composable
private fun StockRow(stock: InvestorStockUi, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val largeText = isLargeText()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(interactionSource = interactionSource, indication = null, role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {}
            .background(if (isPressed) GiTheme.colors.ink.copy(alpha = GiMotion.PRESSED_ALPHA) else Color.Transparent)
            .heightIn(min = GiSpace.stockRow)
            .padding(start = GiSpace.x4, end = GiSpace.x3, top = GiSpace.x3, bottom = GiSpace.x3),
        horizontalArrangement = Arrangement.spacedBy(GiSpace.x3),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GiLogoTile(initials = initials(stock.ticker), imageUrl = stock.logoUrl)
        Column(modifier = Modifier.weight(1f)) {
            GiText(
                text = stock.name,
                style = GiTextStyle.Label,
                maxLines = if (largeText) 2 else 1,
                overflow = TextOverflow.Ellipsis
            )
            when {
                stock.canAddReason -> Text(
                    text = stringResource(Res.string.practice_investor_add_reason),
                    style = GiTheme.type.meta.copy(fontWeight = FontWeight.SemiBold),
                    color = GiTheme.colors.violet
                )

                stock.reason != null -> GiText(
                    text = stock.reason,
                    style = GiTextStyle.Meta,
                    color = GiTheme.colors.muted,
                    maxLines = if (largeText) Int.MAX_VALUE else 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        GiDeltaPill(percent = stock.gainPct)
        Icon(
            imageVector = GiIcons.caretRight,
            contentDescription = null,
            modifier = Modifier.size(GiIconSize.sm),
            tint = GiTheme.colors.muted
        )
    }
}

@Composable
private fun HoldingsLoading() {
    val description = stringResource(Res.string.practice_investor_loading)
    Box(
        modifier = Modifier.semantics {
            liveRegion = LiveRegionMode.Polite
            contentDescription = description
        }
    ) {
        GiListGroup {
            repeat(SKELETON_ROWS) { index ->
                if (index > 0) GiDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = GiSpace.stockRow)
                        .padding(horizontal = GiSpace.x4, vertical = GiSpace.x3),
                    horizontalArrangement = Arrangement.spacedBy(GiSpace.x3),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GiSkeleton(modifier = Modifier.size(40.dp), shape = GiRadius.sm)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(GiSpace.x2)) {
                        GiSkeleton(modifier = Modifier.size(width = 96.dp, height = 16.dp))
                        GiSkeleton(modifier = Modifier.size(width = 120.dp, height = 12.dp))
                    }
                    GiSkeleton(modifier = Modifier.size(width = 72.dp, height = 24.dp), shape = GiRadius.xs)
                }
            }
        }
    }
}

private fun initials(ticker: String) = if (ticker.length <= 3) ticker else ticker.take(2)
