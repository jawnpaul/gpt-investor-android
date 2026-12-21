package com.thejawnpaul.gptinvestor.features.investor.presentation.ui.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.thejawnpaul.gptinvestor.Res
import com.thejawnpaul.gptinvestor.add
import com.thejawnpaul.gptinvestor.check_connection_try_again
import com.thejawnpaul.gptinvestor.core.ui.Brand3dIcon
import com.thejawnpaul.gptinvestor.core.ui.Brand3dImage
import com.thejawnpaul.gptinvestor.core.ui.giMetal
import com.thejawnpaul.gptinvestor.couldn_t_load_your_digest
import com.thejawnpaul.gptinvestor.digest_pending_description
import com.thejawnpaul.gptinvestor.digest_pending_description_at
import com.thejawnpaul.gptinvestor.digest_pending_description_premium
import com.thejawnpaul.gptinvestor.digest_pending_description_premium_at
import com.thejawnpaul.gptinvestor.digest_pending_title
import com.thejawnpaul.gptinvestor.features.digest.data.remote.model.RecommendedDigestCompany
import com.thejawnpaul.gptinvestor.features.digest.presentation.ui.DailyDigestStatus
import com.thejawnpaul.gptinvestor.features.digest.presentation.ui.DailyDigestView
import com.thejawnpaul.gptinvestor.features.digest.presentation.ui.LockedStockDigestPresentation
import com.thejawnpaul.gptinvestor.features.digest.presentation.ui.StockDigestPresentation
import com.thejawnpaul.gptinvestor.features.digest.presentation.ui.WatchlistStock
import com.thejawnpaul.gptinvestor.features.investor.presentation.state.DigestCardUi
import com.thejawnpaul.gptinvestor.features.investor.presentation.state.HOME_STOCK_COLUMNS
import com.thejawnpaul.gptinvestor.features.investor.presentation.state.HomeStockItem
import com.thejawnpaul.gptinvestor.features.investor.presentation.state.HomeStockTile
import com.thejawnpaul.gptinvestor.features.investor.presentation.state.HomeStocksUi
import com.thejawnpaul.gptinvestor.features.investor.presentation.state.toHomeDigestUi
import com.thejawnpaul.gptinvestor.full_summaries_with_premium
import com.thejawnpaul.gptinvestor.home_add_a_stock
import com.thejawnpaul.gptinvestor.home_add_card_hint
import com.thejawnpaul.gptinvestor.home_add_ticker
import com.thejawnpaul.gptinvestor.home_digest_get_notified
import com.thejawnpaul.gptinvestor.home_digest_label_morning
import com.thejawnpaul.gptinvestor.home_digest_pick_stock
import com.thejawnpaul.gptinvestor.home_digest_read
import com.thejawnpaul.gptinvestor.home_digest_start_title
import com.thejawnpaul.gptinvestor.home_digest_title
import com.thejawnpaul.gptinvestor.home_digest_title_count
import com.thejawnpaul.gptinvestor.home_no_stocks_body
import com.thejawnpaul.gptinvestor.home_no_stocks_title
import com.thejawnpaul.gptinvestor.home_your_watchlist
import com.thejawnpaul.gptinvestor.latest_digest
import com.thejawnpaul.gptinvestor.retry
import com.thejawnpaul.gptinvestor.stocks_locked
import com.thejawnpaul.gptinvestor.theme.GPTInvestorTheme
import com.thejawnpaul.gptinvestor.theme.GiEdge
import com.thejawnpaul.gptinvestor.theme.GiIconSize
import com.thejawnpaul.gptinvestor.theme.GiMotion
import com.thejawnpaul.gptinvestor.theme.GiRadius
import com.thejawnpaul.gptinvestor.theme.GiSpace
import com.thejawnpaul.gptinvestor.theme.GiTheme
import com.thejawnpaul.gptinvestor.theme.LocalGiColors
import com.thejawnpaul.gptinvestor.theme.components.GiButton
import com.thejawnpaul.gptinvestor.theme.components.GiButtonSize
import com.thejawnpaul.gptinvestor.theme.components.GiCard
import com.thejawnpaul.gptinvestor.theme.components.GiChip
import com.thejawnpaul.gptinvestor.theme.components.GiDeltaPill
import com.thejawnpaul.gptinvestor.theme.components.GiEyebrow
import com.thejawnpaul.gptinvestor.theme.components.GiIcons
import com.thejawnpaul.gptinvestor.theme.components.GiLogoTile
import com.thejawnpaul.gptinvestor.theme.components.GiSkeleton
import com.thejawnpaul.gptinvestor.theme.components.GiText
import com.thejawnpaul.gptinvestor.theme.components.GiTextStyle
import com.thejawnpaul.gptinvestor.theme.giLightColors
import com.thejawnpaul.gptinvestor.theme.rememberGiStateFade
import com.thejawnpaul.gptinvestor.today_s_digest
import com.thejawnpaul.gptinvestor.unlock
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val HeroArt = 249.dp
private val HeroArtBleedX = 121.dp
private val HeroArtBleedY = 32.dp
private val HeroTextWidth = 200.dp
private val DigestMetal = Color(0xFFC9D6EA)
private val TileLogo = 32.dp
private val RailTileWidth = 108.dp
private val RailTileHeight = 144.dp
private const val GLASS_ALPHA = 0.55f
private val BoxRadius = 16.dp
private val DashOn = 4.dp
private val DashOff = 4.dp

@Composable
fun HomeDigestCard(
    card: DigestCardUi,
    onOpenDigest: () -> Unit,
    onAddStock: () -> Unit,
    onNotifyMe: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = card,
        modifier = modifier,
        transitionSpec = rememberGiStateFade(),
        contentKey = { it::class },
        label = "homeDigest"
    ) { current ->
        when (current) {
            DigestCardUi.Loading -> GiSkeleton(modifier = Modifier.fillMaxWidth().height(172.dp))
            DigestCardUi.Error -> HeroCard(
                label = stringResource(Res.string.home_digest_label_morning),
                title = stringResource(Res.string.couldn_t_load_your_digest),
                subtitle = stringResource(Res.string.check_connection_try_again),
                action = stringResource(Res.string.retry),
                onAction = onRetry,
                onClick = onRetry,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                showArt = false
            )
            DigestCardUi.Empty -> HeroCard(
                label = stringResource(Res.string.today_s_digest),
                title = stringResource(Res.string.home_digest_start_title),
                action = stringResource(Res.string.home_digest_pick_stock),
                onAction = onAddStock,
                onClick = onAddStock
            )
            is DigestCardUi.Pending -> HeroCard(
                label = stringResource(Res.string.home_digest_label_morning),
                title = stringResource(Res.string.digest_pending_title),
                subtitle = pendingSubtitle(current),
                action = if (current.canNotify) stringResource(Res.string.home_digest_get_notified) else null,
                onAction = onNotifyMe
            )
            is DigestCardUi.Ready -> HeroCard(
                label = stringResource(if (current.isStale) Res.string.latest_digest else Res.string.today_s_digest),
                title = if (current.stockCount > 0) {
                    pluralStringResource(Res.plurals.home_digest_title_count, current.stockCount, current.stockCount)
                } else {
                    stringResource(Res.string.home_digest_title)
                },
                action = stringResource(Res.string.home_digest_read),
                onAction = onOpenDigest,
                onClick = onOpenDigest
            )
        }
    }
}

@Composable
private fun pendingSubtitle(card: DigestCardUi.Pending): String {
    val next = card.nextTime
    return when {
        next == null && card.isPremium -> stringResource(Res.string.digest_pending_description_premium)
        next == null -> stringResource(Res.string.digest_pending_description)
        card.isPremium -> stringResource(Res.string.digest_pending_description_premium_at, next)
        else -> stringResource(Res.string.digest_pending_description_at, next)
    }
}

@Composable
private fun HeroCard(
    label: String,
    title: String,
    action: String?,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    subtitle: String? = null,
    showArt: Boolean = true
) {
    if (GiTheme.colors.isDark) {
        CompositionLocalProvider(LocalGiColors provides giLightColors) {
            HeroCardContent(label, title, action, onAction, modifier, onClick, subtitle, showArt)
        }
    } else {
        HeroCardContent(label, title, action, onAction, modifier, onClick, subtitle, showArt)
    }
}

@Composable
private fun HeroCardContent(
    label: String,
    title: String,
    action: String?,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    subtitle: String? = null,
    showArt: Boolean = true
) {
    val colors = GiTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 148.dp)
            .giMetal(base = DigestMetal, shape = GiRadius.lg)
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
    ) {
        if (showArt) {
            Brand3dImage(
                icon = Brand3dIcon.ResearchMetal,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .layout { measurable, _ ->
                        val art = HeroArt.roundToPx()
                        val placeable = measurable.measure(Constraints.fixed(art, art))
                        layout(0, 0) {
                            placeable.place(HeroArtBleedX.roundToPx() - art, HeroArtBleedY.roundToPx() - art)
                        }
                    }
            )
        }
        Column(
            modifier = Modifier.padding(GiSpace.x5),
            verticalArrangement = Arrangement.spacedBy(GiSpace.x4)
        ) {
            Column(
                modifier = Modifier.widthIn(max = if (showArt) HeroTextWidth else 400.dp),
                verticalArrangement = Arrangement.spacedBy(GiSpace.x2)
            ) {
                GiText(
                    text = label,
                    modifier = Modifier
                        .clip(GiRadius.xs)
                        .background(colors.raised.copy(alpha = GLASS_ALPHA))
                        .padding(horizontal = GiSpace.x2, vertical = GiSpace.x1),
                    style = GiTextStyle.Meta,
                    color = colors.ink,
                    fontWeight = FontWeight.Medium
                )
                GiText(text = title, modifier = Modifier.semantics { heading() }, style = GiTextStyle.PageTitle)
                if (subtitle != null) GiText(text = subtitle, style = GiTextStyle.BodySmall)
            }
            if (action != null) {
                GiButton(text = action, onClick = onAction, size = GiButtonSize.Small)
            }
        }
    }
}

@Composable
fun HomeStocksSection(
    stocks: HomeStocksUi,
    onClickStock: (String) -> Unit,
    onAddStock: () -> Unit,
    onAddSuggestion: (String) -> Unit,
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = stocks,
        modifier = modifier,
        transitionSpec = rememberGiStateFade(),
        contentKey = { it::class },
        label = "homeStocks"
    ) { current ->
        when (current) {
            HomeStocksUi.Loading -> TilesSkeleton(modifier = Modifier.padding(horizontal = GiSpace.gutter))
            HomeStocksUi.Hidden -> Unit
            is HomeStocksUi.Suggestions -> NoStocksYet(
                suggestions = current,
                onAdd = onAddSuggestion,
                onAddStock = onAddStock,
                modifier = Modifier.padding(horizontal = GiSpace.gutter)
            )
            is HomeStocksUi.YourStocks -> YourStocks(
                stocks = current,
                onClickStock = onClickStock,
                onAddStock = onAddStock,
                onUnlock = onUnlock
            )
        }
    }
}

@Composable
private fun NoStocksYet(
    suggestions: HomeStocksUi.Suggestions,
    onAdd: (String) -> Unit,
    onAddStock: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = GiTheme.colors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(GiSpace.x2)) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = LocalMinimumInteractiveComponentSize.current),
            horizontalArrangement = Arrangement.spacedBy(GiSpace.x3),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GiEyebrow(
                text = stringResource(Res.string.home_your_watchlist),
                modifier = Modifier.weight(1f).semantics { heading() }
            )
            AddStockLink(onClick = onAddStock)
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawWithCache {
                    val stroke = Stroke(
                        width = GiEdge.width.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(DashOn.toPx(), DashOff.toPx()))
                    )
                    val radius = CornerRadius(BoxRadius.toPx())
                    onDrawBehind {
                        drawRoundRect(color = colors.raised, cornerRadius = radius)
                        drawRoundRect(color = colors.line, cornerRadius = radius, style = stroke)
                    }
                }
                .padding(GiSpace.x5),
            verticalArrangement = Arrangement.spacedBy(GiSpace.x2)
        ) {
            GiText(
                text = stringResource(Res.string.home_no_stocks_title),
                modifier = Modifier.semantics { heading() },
                style = GiTextStyle.SectionTitle
            )
            GiText(text = stringResource(Res.string.home_no_stocks_body), style = GiTextStyle.BodySmall)
            if (suggestions.stocks.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(GiSpace.x2),
                    verticalArrangement = Arrangement.spacedBy(GiSpace.x2)
                ) {
                    suggestions.stocks.forEach { suggestion ->
                        val ticker = suggestion.stock.ticker
                        val addLabel = stringResource(Res.string.home_add_ticker, ticker)
                        GiChip(
                            text = ticker,
                            onClick = { onAdd(ticker) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .semantics {
                                    contentDescription = addLabel
                                    role = Role.Button
                                },
                            selected = suggestion.isAdded,
                            leadingIcon = GiIcons.plus,
                            enabled = !suggestion.isAdding && !suggestion.isAdded
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun YourStocks(
    stocks: HomeStocksUi.YourStocks,
    onClickStock: (String) -> Unit,
    onAddStock: () -> Unit,
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(GiSpace.x2)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = LocalMinimumInteractiveComponentSize.current)
                .padding(horizontal = GiSpace.gutter),
            horizontalArrangement = Arrangement.spacedBy(GiSpace.x3),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GiEyebrow(
                text = stringResource(Res.string.home_your_watchlist),
                modifier = Modifier.weight(1f).semantics { heading() }
            )
            if (stocks.showAddLink) AddStockLink(onClick = onAddStock)
        }
        BoxWithConstraints {
            val wideAddWidth = maxWidth - GiSpace.gutter * 2 - RailTileWidth - GiSpace.x3
            LazyRow(
                contentPadding = PaddingValues(horizontal = GiSpace.gutter),
                horizontalArrangement = Arrangement.spacedBy(GiSpace.x3)
            ) {
                items(stocks.items, key = { it.key }, contentType = { it::class }) { item ->
                    when (item) {
                        is HomeStockItem.Stock -> StockTile(
                            tile = item.tile,
                            onClick = { onClickStock(item.tile.ticker) },
                            modifier = Modifier.width(RailTileWidth).heightIn(min = RailTileHeight)
                        )
                        HomeStockItem.Add -> AddStockTile(
                            onClick = onAddStock,
                            modifier = Modifier.width(RailTileWidth).height(RailTileHeight)
                        )
                        HomeStockItem.AddWide -> AddStockCard(
                            onClick = onAddStock,
                            modifier = Modifier.width(wideAddWidth).height(RailTileHeight)
                        )
                    }
                }
            }
        }
        stocks.locked?.let {
            LockedRow(
                summary = it.summary,
                onUnlock = onUnlock,
                modifier = Modifier.padding(horizontal = GiSpace.gutter)
            )
        }
    }
}

@Composable
private fun AddStockTile(onClick: () -> Unit, modifier: Modifier = Modifier) {
    GiCard(modifier = modifier, onClick = onClick, contentPadding = PaddingValues(GiSpace.x3)) {
        Box(
            modifier = Modifier
                .size(TileLogo)
                .clip(GiRadius.sm)
                .background(GiTheme.colors.tile),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = GiIcons.plus,
                contentDescription = null,
                modifier = Modifier.size(GiIconSize.sm),
                tint = GiTheme.colors.ink
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        GiText(
            text = stringResource(Res.string.home_add_a_stock),
            style = GiTextStyle.Label,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AddStockCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    GiCard(modifier = modifier, onClick = onClick, contentPadding = PaddingValues(GiSpace.x3)) {
        Box(
            modifier = Modifier
                .size(TileLogo)
                .clip(GiRadius.sm)
                .background(GiTheme.colors.tile),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = GiIcons.plus,
                contentDescription = null,
                modifier = Modifier.size(GiIconSize.sm),
                tint = GiTheme.colors.ink
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        Column {
            GiText(text = stringResource(Res.string.home_add_a_stock), style = GiTextStyle.Label)
            GiText(
                text = stringResource(Res.string.home_add_card_hint),
                style = GiTextStyle.Meta,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AddStockLink(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(Res.string.home_add_a_stock)
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(GiRadius.xs)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
            .padding(horizontal = GiSpace.x1, vertical = GiSpace.x1)
            .clearAndSetSemantics { contentDescription = label },
        horizontalArrangement = Arrangement.spacedBy(GiSpace.x1),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = GiIcons.plus,
            contentDescription = null,
            modifier = Modifier.size(GiIconSize.sm),
            tint = GiTheme.colors.violet
        )
        GiText(text = stringResource(Res.string.add), style = GiTextStyle.Link)
    }
}

@Composable
private fun StockTile(tile: HomeStockTile, onClick: () -> Unit, modifier: Modifier = Modifier) {
    GiCard(modifier = modifier, onClick = onClick, contentPadding = PaddingValues(GiSpace.x3)) {
        val stock =
            tickerStock(
                ticker = tile.ticker,
                title = tile.ticker,
                subtitle = tile.name.orEmpty(),
                percent = tile.priceChange
            )
        GiLogoTile(
            initials = stock.initials,
            brandColor = stock.brandColor,
            imageUrl = tile.logoUrl ?: stock.imageUrl,
            size = TileLogo
        )
        Column {
            GiText(text = tile.ticker, style = GiTextStyle.Label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            tile.name?.let {
                GiText(text = it, style = GiTextStyle.Meta, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        tile.priceChange?.let { GiDeltaPill(percent = it) }
    }
}

@Composable
private fun LockedRow(summary: String?, onUnlock: () -> Unit, modifier: Modifier = Modifier) {
    GiCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onUnlock,
        contentPadding = PaddingValues(horizontal = GiSpace.x4, vertical = GiSpace.x3)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(GiSpace.x3), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                GiText(
                    text = summary?.let { stringResource(Res.string.stocks_locked, it) }
                        ?: stringResource(Res.string.full_summaries_with_premium),
                    style = GiTextStyle.Label
                )
                GiText(text = stringResource(Res.string.full_summaries_with_premium), style = GiTextStyle.Meta)
            }
            GiText(text = stringResource(Res.string.unlock), style = GiTextStyle.Link)
        }
    }
}

@Composable
private fun TilesSkeleton(modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(GiSpace.x2)) {
        GiSkeleton(modifier = Modifier.width(88.dp).height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(GiSpace.x3)) {
            repeat(HOME_STOCK_COLUMNS) { GiSkeleton(modifier = Modifier.width(RailTileWidth).height(RailTileHeight)) }
        }
    }
}

private val previewStocks = listOf(
    StockDigestPresentation(
        ticker = "AAPL",
        name = "Apple Inc.",
        summary = "Apple rose 0.1% to \$341.27.",
        priceChange = 0.1
    ),
    StockDigestPresentation(ticker = "NVDA", name = "NVIDIA Corp.", summary = "Nvidia fell 1.2%.", priceChange = -1.2)
)

@Composable
private fun HomeDigestPreviewHost(view: DailyDigestView) {
    GPTInvestorTheme {
        Column(
            modifier = Modifier.padding(GiSpace.gutter),
            verticalArrangement = Arrangement.spacedBy(GiSpace.sectionGap)
        ) {
            val ui = view.toHomeDigestUi(notificationsOn = false)
            HomeDigestCard(card = ui.card, onOpenDigest = {}, onAddStock = {}, onNotifyMe = {}, onRetry = {})
            HomeStocksSection(
                stocks = ui.stocks,
                onClickStock = {},
                onAddStock = {},
                onAddSuggestion = {},
                onUnlock = {}
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun HomeDigestReadyPreview() {
    HomeDigestPreviewHost(
        DailyDigestView(
            stocks = previewStocks,
            lockedStocks = listOf(LockedStockDigestPresentation("MTNN", "MTN Nigeria", priceChange = 2.3)),
            lockedStocksCount = 1,
            lockedStocksSummary = "MTNN",
            isPremium = false,
            watchlist = listOf(
                WatchlistStock("AAPL", "Apple Inc.", 0.1),
                WatchlistStock("NVDA", "NVIDIA Corp.", -1.2),
                WatchlistStock("MTNN", "MTN Nigeria", 2.3)
            )
        )
    )
}

@PreviewLightDark
@Composable
private fun HomeDigestEmptyPreview() {
    HomeDigestPreviewHost(
        DailyDigestView(
            status = DailyDigestStatus.EMPTY,
            suggestedStocks = listOf(
                RecommendedDigestCompany("AAPL", "Apple Inc."),
                RecommendedDigestCompany("NVDA", "NVIDIA Corp."),
                RecommendedDigestCompany("MTNN", "MTN Nigeria")
            )
        )
    )
}

@PreviewLightDark
@Composable
private fun HomeDigestPendingPreview() {
    HomeDigestPreviewHost(
        DailyDigestView(status = DailyDigestStatus.PENDING, trackedTickers = listOf("AAPL"), isPremium = false)
    )
}
