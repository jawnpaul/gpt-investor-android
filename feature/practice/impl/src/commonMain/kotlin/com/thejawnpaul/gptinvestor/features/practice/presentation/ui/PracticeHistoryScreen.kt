package com.thejawnpaul.gptinvestor.features.practice.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemContentType
import androidx.paging.compose.itemKey
import com.thejawnpaul.gptinvestor.features.practice.domain.model.Money
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderSide
import com.thejawnpaul.gptinvestor.features.practice.presentation.formatDayMonth
import com.thejawnpaul.gptinvestor.features.practice.presentation.formatMoney
import com.thejawnpaul.gptinvestor.features.practice.presentation.formatMonth
import com.thejawnpaul.gptinvestor.features.practice.presentation.formatShares
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.HistoryFilter
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.HistoryItem
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.HistorySummaryUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.PracticeHistoryUiState
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeHistoryEvent
import com.thejawnpaul.gptinvestor.practice.Res
import com.thejawnpaul.gptinvestor.practice.practice_find_stock
import com.thejawnpaul.gptinvestor.practice.practice_history
import com.thejawnpaul.gptinvestor.practice.practice_history_all
import com.thejawnpaul.gptinvestor.practice.practice_history_bought
import com.thejawnpaul.gptinvestor.practice.practice_history_buys
import com.thejawnpaul.gptinvestor.practice.practice_history_detail
import com.thejawnpaul.gptinvestor.practice.practice_history_empty_body
import com.thejawnpaul.gptinvestor.practice.practice_history_empty_title
import com.thejawnpaul.gptinvestor.practice.practice_history_error_title
import com.thejawnpaul.gptinvestor.practice.practice_history_gain
import com.thejawnpaul.gptinvestor.practice.practice_history_gain_from_sales
import com.thejawnpaul.gptinvestor.practice.practice_history_loading
import com.thejawnpaul.gptinvestor.practice.practice_history_loss
import com.thejawnpaul.gptinvestor.practice.practice_history_more_error
import com.thejawnpaul.gptinvestor.practice.practice_history_no_buys_body
import com.thejawnpaul.gptinvestor.practice.practice_history_no_buys_title
import com.thejawnpaul.gptinvestor.practice.practice_history_no_sells_body
import com.thejawnpaul.gptinvestor.practice.practice_history_no_sells_title
import com.thejawnpaul.gptinvestor.practice.practice_history_opened
import com.thejawnpaul.gptinvestor.practice.practice_history_opened_detail
import com.thejawnpaul.gptinvestor.practice.practice_history_sells
import com.thejawnpaul.gptinvestor.practice.practice_history_sold
import com.thejawnpaul.gptinvestor.practice.practice_history_today
import com.thejawnpaul.gptinvestor.practice.practice_history_trades
import com.thejawnpaul.gptinvestor.practice.practice_not_real
import com.thejawnpaul.gptinvestor.practice.practice_search_error_body
import com.thejawnpaul.gptinvestor.theme.GiMotion
import com.thejawnpaul.gptinvestor.theme.GiRadius
import com.thejawnpaul.gptinvestor.theme.GiSpace
import com.thejawnpaul.gptinvestor.theme.GiTheme
import com.thejawnpaul.gptinvestor.theme.Res as GiRes
import com.thejawnpaul.gptinvestor.theme.back
import com.thejawnpaul.gptinvestor.theme.components.GiButton
import com.thejawnpaul.gptinvestor.theme.components.GiButtonSize
import com.thejawnpaul.gptinvestor.theme.components.GiButtonVariant
import com.thejawnpaul.gptinvestor.theme.components.GiEmptyState
import com.thejawnpaul.gptinvestor.theme.components.GiErrorState
import com.thejawnpaul.gptinvestor.theme.components.GiIcons
import com.thejawnpaul.gptinvestor.theme.components.GiListGroup
import com.thejawnpaul.gptinvestor.theme.components.GiLogoTile
import com.thejawnpaul.gptinvestor.theme.components.GiSegmentedControl
import com.thejawnpaul.gptinvestor.theme.components.GiSkeleton
import com.thejawnpaul.gptinvestor.theme.components.GiSpinner
import com.thejawnpaul.gptinvestor.theme.components.GiText
import com.thejawnpaul.gptinvestor.theme.components.GiTextStyle
import com.thejawnpaul.gptinvestor.theme.components.GiTopBar
import com.thejawnpaul.gptinvestor.theme.components.GiTopBarTitleStyle
import com.thejawnpaul.gptinvestor.theme.components.giLazyListGroup
import com.thejawnpaul.gptinvestor.theme.components.isLargeText
import com.thejawnpaul.gptinvestor.theme.try_again
import org.jetbrains.compose.resources.stringResource

private const val ROW_CONTENT_TYPE = "history_row"
private const val SKELETON_ROWS = 4
private val StateTop = 48.dp

@Composable
internal fun PracticeHistoryScreen(
    state: PracticeHistoryUiState,
    trades: LazyPagingItems<HistoryItem>,
    onEvent: (PracticeHistoryEvent) -> Unit,
    onFindStock: () -> Unit,
    modifier: Modifier = Modifier
) {
    val refresh = trades.loadState.refresh
    val isEmpty = trades.itemCount == 0
    val listStates = HistoryFilter.entries.associateWith { rememberLazyListState() }
    val listState = listStates.getValue(state.filter)
    Column(modifier = modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
        GiTopBar(
            title = stringResource(Res.string.practice_history),
            onBack = { onEvent(PracticeHistoryEvent.Back) },
            backContentDescription = stringResource(GiRes.string.back),
            titleStyle = GiTopBarTitleStyle.Page
        )
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .giLazyListGroup(
                    state = listState,
                    contentType = ROW_CONTENT_TYPE,
                    inset = GiSpace.gutter,
                    colors = GiTheme.colors
                ),
            state = listState,
            contentPadding = PaddingValues(top = GiSpace.x2)
        ) {
            item(key = "filter", contentType = "filter") {
                HistoryFilterControl(
                    selected = state.filter,
                    onSelect = { onEvent(PracticeHistoryEvent.SelectFilter(it)) },
                    modifier = Modifier.padding(horizontal = GiSpace.gutter)
                )
            }

            val summary = state.summary
            if (!isEmpty || refresh is LoadState.Loading) {
                item(key = "summary", contentType = "summary") {
                    if (summary != null) {
                        HistorySummaryCard(summary = summary, modifier = Modifier.padding(horizontal = GiSpace.gutter))
                    } else {
                        HistorySummarySkeleton(modifier = Modifier.padding(horizontal = GiSpace.gutter))
                    }
                }
            }

            when {
                isEmpty && refresh is LoadState.Loading -> item(key = "loading", contentType = "loading") {
                    HistorySkeleton(modifier = Modifier.padding(horizontal = GiSpace.gutter).padding(top = GiSpace.x6))
                }

                isEmpty && refresh is LoadState.Error -> item(key = "error", contentType = "state") {
                    GiErrorState(
                        title = stringResource(Res.string.practice_history_error_title),
                        body = stringResource(Res.string.practice_search_error_body),
                        actionText = stringResource(GiRes.string.try_again),
                        onAction = { trades.retry() },
                        modifier = Modifier.padding(top = StateTop)
                    )
                }

                isEmpty && refresh is LoadState.NotLoading -> item(key = "empty", contentType = "state") {
                    GiEmptyState(
                        icon = GiIcons.clockCounterClockwise,
                        title = stringResource(
                            when (state.filter) {
                                HistoryFilter.All -> Res.string.practice_history_empty_title
                                HistoryFilter.Buys -> Res.string.practice_history_no_buys_title
                                HistoryFilter.Sells -> Res.string.practice_history_no_sells_title
                            }
                        ),
                        body = stringResource(
                            when (state.filter) {
                                HistoryFilter.All -> Res.string.practice_history_empty_body
                                HistoryFilter.Buys -> Res.string.practice_history_no_buys_body
                                HistoryFilter.Sells -> Res.string.practice_history_no_sells_body
                            }
                        ),
                        actionText = stringResource(Res.string.practice_find_stock),
                        onAction = onFindStock,
                        modifier = Modifier.padding(horizontal = GiSpace.x8).padding(top = StateTop)
                    )
                }

                else -> items(
                    count = trades.itemCount,
                    key = trades.itemKey { it.key },
                    contentType = trades.itemContentType {
                        if (it is HistoryItem.Month) "month" else ROW_CONTENT_TYPE
                    }
                ) { index ->
                    when (val item = trades[index]) {
                        is HistoryItem.Month -> MonthHeader(month = item)
                        is HistoryItem.Trade -> TradeRow(
                            trade = item,
                            onClick = { onEvent(PracticeHistoryEvent.OpenTrade(item.ticker)) },
                            modifier = Modifier.padding(horizontal = GiSpace.gutter)
                        )
                        is HistoryItem.AccountOpened -> AccountOpenedRow(
                            opened = item,
                            modifier = Modifier.padding(horizontal = GiSpace.gutter)
                        )
                        null -> Unit
                    }
                }
            }

            when (trades.loadState.append) {
                is LoadState.Loading -> if (!isEmpty) {
                    item(key = "appendLoading", contentType = "append") { AppendLoading() }
                }

                is LoadState.Error -> item(key = "appendError", contentType = "append") {
                    AppendError(onRetry = { trades.retry() })
                }

                is LoadState.NotLoading -> if (!isEmpty && trades.loadState.append.endOfPaginationReached) {
                    item(key = "footer", contentType = "footer") {
                        GiText(
                            text = stringResource(Res.string.practice_not_real),
                            style = GiTextStyle.Meta,
                            color = GiTheme.colors.muted,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = GiSpace.x6, start = GiSpace.gutter, end = GiSpace.gutter),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            item(key = "bottomSpace", contentType = "spacer") {
                Column {
                    Box(modifier = Modifier.height(GiSpace.x8))
                    Box(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                }
            }
        }
    }
}

@Composable
private fun HistoryFilterControl(
    selected: HistoryFilter,
    onSelect: (HistoryFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    GiSegmentedControl(
        options = listOf(
            stringResource(Res.string.practice_history_all),
            stringResource(Res.string.practice_history_buys),
            stringResource(Res.string.practice_history_sells)
        ),
        selectedIndex = selected.ordinal,
        onSelect = { onSelect(HistoryFilter.entries[it]) },
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
private fun HistorySummaryCard(summary: HistorySummaryUi, modifier: Modifier = Modifier) {
    GiListGroup(modifier = modifier.padding(top = GiSpace.x6)) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            SummaryCell(
                label = stringResource(
                    if (summary.filter == HistoryFilter.Sells) {
                        Res.string.practice_history_sells
                    } else {
                        Res.string.practice_history_trades
                    }
                ),
                value = summary.trades.toString(),
                modifier = Modifier.weight(1f)
            )
            if (summary.gainFromSales != null) {
                Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(GiTheme.colors.line))
                SummaryCell(
                    label = stringResource(Res.string.practice_history_gain_from_sales),
                    value = signedMoney(summary.gainFromSales),
                    valueColor = gainColor(summary.gainFromSales),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HistorySummarySkeleton(modifier: Modifier = Modifier) {
    GiListGroup(modifier = modifier.padding(top = GiSpace.x6)) {
        Column(
            modifier = Modifier.padding(horizontal = GiSpace.x4, vertical = GiSpace.x3),
            verticalArrangement = Arrangement.spacedBy(GiSpace.x2)
        ) {
            GiSkeleton(modifier = Modifier.width(56.dp).height(12.dp))
            GiSkeleton(modifier = Modifier.width(32.dp).height(22.dp))
        }
    }
}

@Composable
private fun SummaryCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = GiTheme.colors.ink
) {
    Column(
        modifier = modifier
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = GiSpace.x4, vertical = GiSpace.x3),
        verticalArrangement = Arrangement.spacedBy(GiSpace.x1)
    ) {
        GiText(text = label, style = GiTextStyle.Meta, color = GiTheme.colors.muted)
        GiText(text = value, style = GiTextStyle.StatNumber, color = valueColor, maxLines = 1)
    }
}

@Composable
private fun MonthHeader(month: HistoryItem.Month) {
    GiText(
        text = formatMonth(month.at, month.withYear),
        style = GiTextStyle.Eyebrow,
        color = GiTheme.colors.muted,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = GiSpace.gutter + GiSpace.x1, end = GiSpace.gutter, top = GiSpace.x6, bottom = GiSpace.x2)
            .semantics { heading() }
    )
}

@Composable
private fun TradeRow(trade: HistoryItem.Trade, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val day = if (trade.filledToday) {
        stringResource(
            Res.string.practice_history_today
        )
    } else {
        formatDayMonth(trade.filledAt)
    }
    val isSell = trade.side == OrderSide.Sell
    HistoryRow(
        title = stringResource(
            if (isSell) Res.string.practice_history_sold else Res.string.practice_history_bought,
            trade.ticker
        ),
        subtitle = stringResource(
            Res.string.practice_history_detail,
            day,
            formatShares(trade.shares),
            formatMoney(trade.price)
        ),
        leading = {
            GiLogoTile(
                initials = if (trade.ticker.length <= 3) trade.ticker else trade.ticker.take(2),
                imageUrl = trade.logoUrl
            )
        },
        onClick = onClick,
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = if (isLargeText()) Alignment.Start else Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            GiText(
                text = (if (isSell) "+" else "−") + formatMoney(trade.total),
                style = GiTextStyle.Label,
                maxLines = 1
            )
            val gain = trade.gain
            if (isSell && gain != null) {
                GiText(
                    text = stringResource(
                        if (gain.amount < 0) Res.string.practice_history_loss else Res.string.practice_history_gain,
                        signedMoney(gain)
                    ),
                    style = GiTextStyle.Meta,
                    color = gainColor(gain),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun AccountOpenedRow(opened: HistoryItem.AccountOpened, modifier: Modifier = Modifier) {
    HistoryRow(
        title = stringResource(Res.string.practice_history_opened),
        subtitle = stringResource(Res.string.practice_history_opened_detail, formatDayMonth(opened.at)),
        leading = {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(GiTheme.colors.violetSoft, GiRadius.sm),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = GiIcons.wallet,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = GiTheme.colors.violet
                )
            }
        },
        modifier = modifier
    ) {
        GiText(text = "+" + formatMoney(opened.cash), style = GiTextStyle.Label, maxLines = 1)
    }
}

@Composable
private fun HistoryRow(
    title: String,
    subtitle: String,
    leading: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val largeText = isLargeText()
    val end = remember(trailing) { movableContentOf(trailing) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                        onClick = onClick
                    )
                } else {
                    Modifier.semantics(mergeDescendants = true) {}
                }
            )
            .background(if (isPressed) GiTheme.colors.ink.copy(alpha = GiMotion.PRESSED_ALPHA) else Color.Transparent)
            .heightIn(min = GiSpace.stockRow)
            .padding(horizontal = GiSpace.x4, vertical = GiSpace.x3),
        horizontalArrangement = Arrangement.spacedBy(GiSpace.x3),
        verticalAlignment = if (largeText) Alignment.Top else Alignment.CenterVertically
    ) {
        leading()
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(if (largeText) GiSpace.x2 else 0.dp)
        ) {
            Column {
                GiText(
                    text = title,
                    style = GiTextStyle.Label,
                    maxLines = if (largeText) Int.MAX_VALUE else 1,
                    overflow = TextOverflow.Ellipsis
                )
                GiText(
                    text = subtitle,
                    style = GiTextStyle.Meta,
                    maxLines = if (largeText) Int.MAX_VALUE else 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (largeText) end()
        }
        if (!largeText) end()
    }
}

@Composable
private fun HistorySkeleton(modifier: Modifier = Modifier) {
    GiListGroup(modifier = modifier) {
        repeat(SKELETON_ROWS) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = GiSpace.x4, vertical = GiSpace.x3),
                horizontalArrangement = Arrangement.spacedBy(GiSpace.x3),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GiSkeleton(modifier = Modifier.size(40.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(GiSpace.x2)) {
                    GiSkeleton(modifier = Modifier.fillMaxWidth(0.5f).height(14.dp))
                    GiSkeleton(modifier = Modifier.fillMaxWidth(0.7f).height(12.dp))
                }
                GiSkeleton(modifier = Modifier.width(64.dp).height(14.dp))
            }
        }
    }
}

@Composable
private fun AppendLoading() {
    val description = stringResource(Res.string.practice_history_loading)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = GiSpace.x4)
            .semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = description
            },
        contentAlignment = Alignment.Center
    ) {
        GiSpinner()
    }
}

@Composable
private fun AppendError(onRetry: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = GiSpace.gutter, vertical = GiSpace.x2),
        horizontalArrangement = Arrangement.spacedBy(GiSpace.x3),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GiText(
            text = stringResource(Res.string.practice_history_more_error),
            style = GiTextStyle.BodySmall,
            modifier = Modifier.weight(1f)
        )
        GiButton(
            text = stringResource(GiRes.string.try_again),
            onClick = onRetry,
            size = GiButtonSize.Medium,
            variant = GiButtonVariant.Text
        )
    }
}

@Composable
private fun gainColor(money: Money) = when {
    money.amount > 0 -> GiTheme.colors.gain
    money.amount < 0 -> GiTheme.colors.loss
    else -> GiTheme.colors.ink
}

private fun signedMoney(money: Money): String = if (money.amount > 0) "+" + formatMoney(money) else formatMoney(money)
