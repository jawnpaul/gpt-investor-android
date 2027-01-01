package com.thejawnpaul.gptinvestor.features.practice.presentation.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.thejawnpaul.gptinvestor.core.format.currentNumberStyle
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderSide
import com.thejawnpaul.gptinvestor.features.practice.presentation.PracticePortfolioCard
import com.thejawnpaul.gptinvestor.features.practice.presentation.fillTimeText
import com.thejawnpaul.gptinvestor.features.practice.presentation.formatCount
import com.thejawnpaul.gptinvestor.features.practice.presentation.formatMoney
import com.thejawnpaul.gptinvestor.features.practice.presentation.formatOrdinal
import com.thejawnpaul.gptinvestor.features.practice.presentation.formatShares
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.PortfolioContent
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.PortfolioStockUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.PracticePortfolioUiState
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.StockDetail
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.WaitingOrderUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticePortfolioEvent
import com.thejawnpaul.gptinvestor.practice.Res
import com.thejawnpaul.gptinvestor.practice.practice_cash
import com.thejawnpaul.gptinvestor.practice.practice_chart
import com.thejawnpaul.gptinvestor.practice.practice_check_in_question
import com.thejawnpaul.gptinvestor.practice.practice_check_in_row
import com.thejawnpaul.gptinvestor.practice.practice_check_in_why_title
import com.thejawnpaul.gptinvestor.practice.practice_empty_body
import com.thejawnpaul.gptinvestor.practice.practice_empty_title
import com.thejawnpaul.gptinvestor.practice.practice_find_stock
import com.thejawnpaul.gptinvestor.practice.practice_history
import com.thejawnpaul.gptinvestor.practice.practice_holdings
import com.thejawnpaul.gptinvestor.practice.practice_leaderboard
import com.thejawnpaul.gptinvestor.practice.practice_leaderboard_week
import com.thejawnpaul.gptinvestor.practice.practice_portfolio_error_body
import com.thejawnpaul.gptinvestor.practice.practice_portfolio_error_title
import com.thejawnpaul.gptinvestor.practice.practice_portfolio_loading
import com.thejawnpaul.gptinvestor.practice.practice_queued_info
import com.thejawnpaul.gptinvestor.practice.practice_queued_info_label
import com.thejawnpaul.gptinvestor.practice.practice_shares_count
import com.thejawnpaul.gptinvestor.practice.practice_side_buy
import com.thejawnpaul.gptinvestor.practice.practice_side_sell
import com.thejawnpaul.gptinvestor.practice.practice_suggestions
import com.thejawnpaul.gptinvestor.practice.practice_waiting
import com.thejawnpaul.gptinvestor.theme.GiEasing
import com.thejawnpaul.gptinvestor.theme.GiMotion
import com.thejawnpaul.gptinvestor.theme.GiRadius
import com.thejawnpaul.gptinvestor.theme.GiSpace
import com.thejawnpaul.gptinvestor.theme.GiTheme
import com.thejawnpaul.gptinvestor.theme.Res as GiRes
import com.thejawnpaul.gptinvestor.theme.components.GiButton
import com.thejawnpaul.gptinvestor.theme.components.GiDivider
import com.thejawnpaul.gptinvestor.theme.components.GiIcons
import com.thejawnpaul.gptinvestor.theme.components.GiInfoTooltip
import com.thejawnpaul.gptinvestor.theme.components.GiListGroup
import com.thejawnpaul.gptinvestor.theme.components.GiSkeleton
import com.thejawnpaul.gptinvestor.theme.components.GiStock
import com.thejawnpaul.gptinvestor.theme.components.GiStockRow
import com.thejawnpaul.gptinvestor.theme.components.GiText
import com.thejawnpaul.gptinvestor.theme.components.GiTextStyle
import com.thejawnpaul.gptinvestor.theme.isReducedMotionEnabled
import com.thejawnpaul.gptinvestor.theme.try_again
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val Illustration = 160.dp
private val TextColumn = 300.dp
private const val SKELETON_HOLDINGS = 3
private val SECTION_HEADING_HEIGHT = 16.dp
private val INFO_ICON_PULL = 10.dp

@Composable
internal fun PracticePortfolioScreen(
    state: PracticePortfolioUiState,
    onEvent: (PracticePortfolioEvent) -> Unit,
    onOpenHolding: (String) -> Unit,
    onOpenCompany: (String) -> Unit,
    onFindStock: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenCheckIn: (String) -> Unit,
    showCirclesCard: Boolean,
    onShowCirclesCard: () -> Unit,
    onOpenCircles: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = isReducedMotionEnabled()
    AnimatedContent(
        targetState = state.content,
        modifier = modifier.fillMaxSize(),
        transitionSpec = {
            if (reducedMotion) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                fadeIn(tween(GiMotion.BASE, easing = GiEasing.emphasised)) togetherWith
                    fadeOut(tween(GiMotion.FAST, easing = GiEasing.emphasised))
            }
        },
        contentKey = { it::class },
        label = "practice_portfolio"
    ) { content ->
        when (content) {
            PortfolioContent.Loading -> PortfolioLoading()
            PortfolioContent.Error -> PortfolioMessage(
                title = stringResource(Res.string.practice_portfolio_error_title),
                body = stringResource(Res.string.practice_portfolio_error_body),
                action = stringResource(GiRes.string.try_again),
                onAction = { onEvent(PracticePortfolioEvent.Retry) }
            )
            is PortfolioContent.Empty -> PortfolioEmpty(
                content = content,
                onOpenCompany = onOpenCompany,
                onFindStock = onFindStock,
                onOpenLeaderboard = onOpenLeaderboard
            )
            is PortfolioContent.Portfolio -> PortfolioList(
                content = content,
                onEvent = onEvent,
                onOpenHolding = onOpenHolding,
                onOpenHistory = onOpenHistory,
                onOpenLeaderboard = onOpenLeaderboard,
                onOpenCheckIn = onOpenCheckIn,
                showCirclesCard = showCirclesCard,
                onShowCirclesCard = onShowCirclesCard,
                onOpenCircles = onOpenCircles,
                onShare = onShare
            )
        }
    }
}

@Composable
private fun PortfolioList(
    content: PortfolioContent.Portfolio,
    onEvent: (PracticePortfolioEvent) -> Unit,
    onOpenHolding: (String) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenCheckIn: (String) -> Unit,
    showCirclesCard: Boolean,
    onShowCirclesCard: () -> Unit,
    onOpenCircles: () -> Unit,
    onShare: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = GiSpace.gutter,
            end = GiSpace.gutter,
            top = GiSpace.x2,
            bottom = GiSpace.x8
        ),
        verticalArrangement = Arrangement.spacedBy(GiSpace.x6)
    ) {
        item(key = "hero", contentType = "hero") {
            PracticePortfolioCard(
                total = content.total,
                returnPct = content.returnPct,
                modifier = Modifier.animateItem(),
                onShare = onShare.takeIf { content.canShare }
            )
        }
        item(key = "cash", contentType = "cash") {
            GiListGroup(modifier = Modifier.animateItem()) {
                EntryRow(
                    label = stringResource(Res.string.practice_leaderboard),
                    value = content.leaderboardRank?.let { currentNumberStyle().leftToRight(formatOrdinal(it)) },
                    valueStyle = GiTextStyle.Label,
                    valueColor = GiTheme.colors.ink,
                    onClick = onOpenLeaderboard,
                    labelNote = content.leaderboardRank?.let { stringResource(Res.string.practice_leaderboard_week) }
                )
                GiDivider()
                ValueRow(label = stringResource(Res.string.practice_cash), value = formatMoney(content.cash))
                GiDivider()
                EntryRow(
                    label = stringResource(Res.string.practice_history),
                    value = content.tradeCount?.let { formatCount(it) },
                    valueStyle = GiTextStyle.LabelRegular,
                    valueColor = GiTheme.colors.muted,
                    onClick = onOpenHistory
                )
            }
        }
        if (showCirclesCard) {
            item(key = "circles", contentType = "circles") {
                CirclesQuestionCard(
                    onShow = onShowCirclesCard,
                    onClick = onOpenCircles,
                    modifier = Modifier.animateItem()
                )
            }
        }
        if (content.waitingOrders.isNotEmpty()) {
            item(key = "waiting", contentType = "section") {
                Section(
                    title = stringResource(Res.string.practice_waiting),
                    info = stringResource(Res.string.practice_queued_info),
                    infoDescription = stringResource(Res.string.practice_queued_info_label),
                    modifier = Modifier.animateItem()
                ) {
                    content.waitingOrders.forEachIndexed { index, order ->
                        if (index > 0) GiDivider()
                        WaitingRow(
                            order = order,
                            onClick = if (order.canCancel) {
                                { onEvent(PracticePortfolioEvent.OpenWaitingOrder(order.id)) }
                            } else {
                                null
                            }
                        )
                    }
                }
            }
        }
        if (content.holdings.isNotEmpty()) {
            item(key = "holdings", contentType = "section") {
                StockSection(
                    title = stringResource(Res.string.practice_holdings),
                    stocks = content.holdings,
                    onOpen = { onOpenHolding(it.ticker) }
                )
            }
        }
        content.checkIn?.let { checkIn ->
            item(key = "checkIn", contentType = "checkIn") {
                GiListGroup(modifier = Modifier.animateItem()) {
                    EntryRow(
                        label = stringResource(Res.string.practice_check_in_row, checkIn.name),
                        value = null,
                        valueStyle = GiTextStyle.Label,
                        valueColor = GiTheme.colors.ink,
                        onClick = { onOpenCheckIn(checkIn.ticker) },
                        labelNote = stringResource(
                            if (checkIn.hasReason) {
                                Res.string.practice_check_in_question
                            } else {
                                Res.string.practice_check_in_why_title
                            }
                        )
                    )
                }
            }
        }
    }
}

@Composable
internal fun LazyItemScope.StockSection(
    title: String,
    stocks: List<PortfolioStockUi>,
    onOpen: (PortfolioStockUi) -> Unit
) {
    Section(title = title, modifier = Modifier.animateItem()) {
        stocks.forEachIndexed { index, stock ->
            if (index > 0) GiDivider()
            GiStockRow(
                stock = stock.toGiStock(
                    subtitle = when (val detail = stock.detail) {
                        is StockDetail.Shares -> stringResource(
                            Res.string.practice_shares_count,
                            formatShares(detail.shares)
                        )
                        is StockDetail.Ticker -> detail.ticker
                    }
                ),
                price = formatMoney(stock.value),
                onClick = { onOpen(stock) },
                trailing = { RowDots(modifier = Modifier.padding(end = GiSpace.x2)) }
            )
        }
    }
}

@Composable
private fun WaitingRow(order: WaitingOrderUi, onClick: (() -> Unit)?) {
    val colors = GiTheme.colors
    val buy = order.side == OrderSide.Buy
    val time = order.fillsAt?.let { fillTimeText(it) }
    GiStockRow(
        stock = GiStock(
            initials = initials(order.ticker),
            brandColor = Color.Unspecified,
            title = order.name,
            subtitle = time ?: order.ticker,
            percent = null,
            imageUrl = order.logoUrl,
            subtitleLead = stringResource(if (buy) Res.string.practice_side_buy else Res.string.practice_side_sell),
            subtitleLeadColor = if (buy) colors.gain else colors.loss
        ),
        price = order.amount?.let { formatMoney(it) }
            ?: order.shares?.let { stringResource(Res.string.practice_shares_count, formatShares(it)) },
        onClick = onClick
    )
}

@Composable
private fun Section(
    title: String,
    modifier: Modifier = Modifier,
    info: String? = null,
    infoDescription: String? = null,
    content: @Composable () -> Unit
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(GiSpace.x2)) {
        Row(
            modifier = Modifier.padding(horizontal = GiSpace.x1).heightIn(min = SECTION_HEADING_HEIGHT),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GiText(
                text = title,
                modifier = Modifier.semantics { heading() },
                style = GiTextStyle.Eyebrow,
                color = GiTheme.colors.muted
            )
            if (info != null) {
                GiInfoTooltip(
                    text = info,
                    contentDescription = infoDescription ?: title,
                    modifier = Modifier
                        .offset(x = -INFO_ICON_PULL)
                        .layout { measurable, constraints ->
                            val placeable = measurable.measure(
                                constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity)
                            )
                            val height = minOf(placeable.height, SECTION_HEADING_HEIGHT.roundToPx())
                            layout(placeable.width, height) { placeable.place(0, (height - placeable.height) / 2) }
                        }
                )
            }
        }
        GiListGroup { content() }
    }
}

@Composable
private fun EntryRow(
    label: String,
    value: String?,
    valueStyle: GiTextStyle,
    valueColor: Color,
    onClick: () -> Unit,
    labelNote: String? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(interactionSource = interactionSource, indication = null, role = Role.Button, onClick = onClick)
            .background(if (isPressed) GiTheme.colors.ink.copy(alpha = GiMotion.PRESSED_ALPHA) else Color.Transparent)
            .heightIn(min = 48.dp)
            .padding(horizontal = GiSpace.x4, vertical = GiSpace.x3),
        horizontalArrangement = Arrangement.spacedBy(GiSpace.x2),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FlowRow(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(GiSpace.x2)) {
            GiText(text = label, style = GiTextStyle.LabelRegular)
            if (labelNote != null) {
                GiText(text = labelNote, style = GiTextStyle.LabelRegular, color = GiTheme.colors.muted)
            }
        }
        if (value != null) {
            GiText(text = value, style = valueStyle, color = valueColor, maxLines = 1)
        }
        Icon(
            imageVector = GiIcons.caretRight,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = GiTheme.colors.muted
        )
    }
}

@Composable
private fun ValueRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(horizontal = GiSpace.x4, vertical = GiSpace.x3),
        horizontalArrangement = Arrangement.spacedBy(GiSpace.x3),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GiText(text = label, style = GiTextStyle.LabelRegular, modifier = Modifier.weight(1f))
        GiText(text = value, style = GiTextStyle.Label, maxLines = 1)
    }
}

@Composable
private fun PortfolioEmpty(
    content: PortfolioContent.Empty,
    onOpenCompany: (String) -> Unit,
    onFindStock: () -> Unit,
    onOpenLeaderboard: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = GiSpace.gutter,
            end = GiSpace.gutter,
            top = GiSpace.x6,
            bottom = GiSpace.x8
        ),
        verticalArrangement = Arrangement.spacedBy(GiSpace.x6)
    ) {
        item(key = "intro", contentType = "intro") {
            PortfolioIntro(
                title = stringResource(
                    Res.string.practice_empty_title,
                    formatMoney(content.cash, dropWholeCents = true)
                ),
                body = stringResource(Res.string.practice_empty_body),
                modifier = Modifier.animateItem()
            )
        }
        item(key = "leaderboard", contentType = "cash") {
            GiListGroup(modifier = Modifier.animateItem()) {
                EntryRow(
                    label = stringResource(Res.string.practice_leaderboard),
                    value = null,
                    valueStyle = GiTextStyle.Label,
                    valueColor = GiTheme.colors.ink,
                    onClick = onOpenLeaderboard
                )
            }
        }
        if (content.suggestions.isNotEmpty()) {
            item(key = "suggestions", contentType = "section") {
                StockSection(
                    title = stringResource(Res.string.practice_suggestions),
                    stocks = content.suggestions,
                    onOpen = { onOpenCompany(it.ticker) }
                )
            }
        }
        item(key = "find", contentType = "find") {
            Box(modifier = Modifier.fillMaxWidth().animateItem(), contentAlignment = Alignment.Center) {
                GiButton(text = stringResource(Res.string.practice_find_stock), onClick = onFindStock)
            }
        }
    }
}

@Composable
private fun PortfolioIntro(title: String, body: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(GiSpace.x4)
    ) {
        Image(
            painter = painterResource(Res.drawable.practice_chart),
            contentDescription = null,
            modifier = Modifier.size(Illustration)
        )
        Column(
            modifier = Modifier.widthIn(max = TextColumn),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(GiSpace.x2)
        ) {
            GiText(
                text = title,
                modifier = Modifier.semantics { heading() },
                style = GiTextStyle.PageTitle,
                textAlign = TextAlign.Center
            )
            GiText(text = body, style = GiTextStyle.Body, color = GiTheme.colors.body, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun PortfolioMessage(title: String, body: String, action: String, onAction: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = GiSpace.gutter, vertical = GiSpace.x6),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(GiSpace.x4)
    ) {
        PortfolioIntro(title = title, body = body)
        Spacer(modifier = Modifier.height(GiSpace.x2))
        GiButton(text = action, onClick = onAction)
    }
}

@Composable
private fun PortfolioLoading() {
    val label = stringResource(Res.string.practice_portfolio_loading)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = GiSpace.gutter, end = GiSpace.gutter, top = GiSpace.x2)
            .semantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(GiSpace.x6)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(GiRadius.lg)
                .background(GiTheme.colors.violetSoft)
                .padding(horizontal = GiSpace.x5, vertical = GiSpace.x4),
            verticalArrangement = Arrangement.spacedBy(GiSpace.x2)
        ) {
            GiSkeleton(modifier = Modifier.size(width = 120.dp, height = 12.dp))
            GiSkeleton(modifier = Modifier.size(width = 160.dp, height = 24.dp))
            GiSkeleton(modifier = Modifier.size(width = 64.dp, height = 20.dp), shape = GiRadius.xs)
        }
        GiListGroup {
            SkeletonValueRow()
            GiDivider()
            SkeletonValueRow()
        }
        SkeletonStockList()
    }
}

@Composable
internal fun SkeletonStockList(modifier: Modifier = Modifier) {
    GiListGroup(modifier = modifier) {
        repeat(SKELETON_HOLDINGS) { index ->
            if (index > 0) GiDivider()
            SkeletonStockRow()
        }
    }
}

@Composable
private fun SkeletonValueRow() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(horizontal = GiSpace.x4, vertical = GiSpace.x3),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        GiSkeleton(modifier = Modifier.size(width = 96.dp, height = 12.dp))
        GiSkeleton(modifier = Modifier.size(width = 48.dp, height = 12.dp))
    }
}

@Composable
private fun SkeletonStockRow() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = GiSpace.x4, vertical = GiSpace.x3),
        horizontalArrangement = Arrangement.spacedBy(GiSpace.x3),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GiSkeleton(modifier = Modifier.size(40.dp), shape = GiRadius.sm)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(GiSpace.x2)) {
            GiSkeleton(modifier = Modifier.size(width = 96.dp, height = 12.dp))
            GiSkeleton(modifier = Modifier.size(width = 64.dp, height = 10.dp))
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(GiSpace.x2)) {
            GiSkeleton(modifier = Modifier.size(width = 64.dp, height = 12.dp))
            GiSkeleton(modifier = Modifier.size(width = 48.dp, height = 20.dp), shape = GiRadius.xs)
        }
    }
}

private fun PortfolioStockUi.toGiStock(subtitle: String) = GiStock(
    initials = initials(ticker),
    brandColor = Color.Unspecified,
    title = name,
    subtitle = subtitle,
    percent = changePct,
    imageUrl = logoUrl
)

private fun initials(ticker: String) = if (ticker.length <= 3) ticker else ticker.take(2)
