package com.thejawnpaul.gptinvestor.features.investor.presentation.ui.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.thejawnpaul.gptinvestor.Res
import com.thejawnpaul.gptinvestor.add
import com.thejawnpaul.gptinvestor.check_connection_try_again
import com.thejawnpaul.gptinvestor.core.ui.Brand3dIcon
import com.thejawnpaul.gptinvestor.core.ui.Brand3dImage
import com.thejawnpaul.gptinvestor.couldn_t_load_your_brief
import com.thejawnpaul.gptinvestor.digest_pending_description
import com.thejawnpaul.gptinvestor.digest_pending_description_at
import com.thejawnpaul.gptinvestor.digest_pending_description_premium
import com.thejawnpaul.gptinvestor.digest_pending_description_premium_at
import com.thejawnpaul.gptinvestor.digest_pending_title
import com.thejawnpaul.gptinvestor.done
import com.thejawnpaul.gptinvestor.features.digest.data.remote.model.RecommendedDigestCompany
import com.thejawnpaul.gptinvestor.features.digest.presentation.ui.DailyDigestStatus
import com.thejawnpaul.gptinvestor.features.digest.presentation.ui.DailyDigestView
import com.thejawnpaul.gptinvestor.features.digest.presentation.ui.LockedStockDigestPresentation
import com.thejawnpaul.gptinvestor.features.digest.presentation.ui.StockDigestPresentation
import com.thejawnpaul.gptinvestor.features.investor.presentation.state.HomeStockTile
import com.thejawnpaul.gptinvestor.features.investor.presentation.state.homeTiles
import com.thejawnpaul.gptinvestor.full_summaries_with_premium
import com.thejawnpaul.gptinvestor.home_add_a_stock
import com.thejawnpaul.gptinvestor.home_add_stock_hint
import com.thejawnpaul.gptinvestor.home_brief_add_first
import com.thejawnpaul.gptinvestor.home_brief_get_notified
import com.thejawnpaul.gptinvestor.home_brief_label_morning
import com.thejawnpaul.gptinvestor.home_brief_read
import com.thejawnpaul.gptinvestor.home_brief_title_many
import com.thejawnpaul.gptinvestor.home_brief_title_one
import com.thejawnpaul.gptinvestor.home_popular_to_start
import com.thejawnpaul.gptinvestor.home_your_stocks
import com.thejawnpaul.gptinvestor.latest_digest
import com.thejawnpaul.gptinvestor.retry
import com.thejawnpaul.gptinvestor.stocks_locked
import com.thejawnpaul.gptinvestor.theme.GPTInvestorTheme
import com.thejawnpaul.gptinvestor.theme.GiIconSize
import com.thejawnpaul.gptinvestor.theme.GiRadius
import com.thejawnpaul.gptinvestor.theme.GiSpace
import com.thejawnpaul.gptinvestor.theme.GiTheme
import com.thejawnpaul.gptinvestor.theme.components.GiButton
import com.thejawnpaul.gptinvestor.theme.components.GiButtonSize
import com.thejawnpaul.gptinvestor.theme.components.GiButtonVariant
import com.thejawnpaul.gptinvestor.theme.components.GiCard
import com.thejawnpaul.gptinvestor.theme.components.GiDeltaPill
import com.thejawnpaul.gptinvestor.theme.components.GiEyebrow
import com.thejawnpaul.gptinvestor.theme.components.GiIcons
import com.thejawnpaul.gptinvestor.theme.components.GiLogoTile
import com.thejawnpaul.gptinvestor.theme.components.GiSkeleton
import com.thejawnpaul.gptinvestor.theme.components.GiSpinner
import com.thejawnpaul.gptinvestor.theme.components.GiText
import com.thejawnpaul.gptinvestor.theme.components.GiTextStyle
import com.thejawnpaul.gptinvestor.theme.rememberGiStateFade
import com.thejawnpaul.gptinvestor.today_s_digest
import com.thejawnpaul.gptinvestor.unlock
import org.jetbrains.compose.resources.stringResource

private val HeroArt = 168.dp
private val HeroTextWidth = 210.dp
private val TileLogo = 32.dp
private val RailTileWidth = 108.dp
private const val GRID_MAX = 3
private const val GLASS_ALPHA = 0.55f

@Composable
fun HomeBriefCard(
    view: DailyDigestView,
    onOpenBrief: () -> Unit,
    onAddStock: () -> Unit,
    onNotifyMe: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = view,
        modifier = modifier,
        transitionSpec = rememberGiStateFade(),
        contentKey = { it.briefDisplay() },
        label = "homeBrief"
    ) { current ->
        HomeBriefContent(
            view = current,
            onOpenBrief = onOpenBrief,
            onAddStock = onAddStock,
            onNotifyMe = onNotifyMe,
            onRetry = onRetry
        )
    }
}

private enum class BriefDisplay { Loading, Error, Empty, Pending, Ready }

private fun DailyDigestView.briefDisplay(): BriefDisplay = when {
    loading -> BriefDisplay.Loading
    error -> BriefDisplay.Error
    status == DailyDigestStatus.EMPTY -> BriefDisplay.Empty
    status == DailyDigestStatus.PENDING -> BriefDisplay.Pending
    else -> BriefDisplay.Ready
}

@Composable
private fun HomeBriefContent(
    view: DailyDigestView,
    onOpenBrief: () -> Unit,
    onAddStock: () -> Unit,
    onNotifyMe: () -> Unit,
    onRetry: () -> Unit
) {
    when (view.briefDisplay()) {
        BriefDisplay.Loading -> GiSkeleton(modifier = Modifier.fillMaxWidth().height(172.dp))
        BriefDisplay.Error -> HeroCard(
            label = stringResource(Res.string.home_brief_label_morning),
            title = stringResource(Res.string.couldn_t_load_your_brief),
            subtitle = stringResource(Res.string.check_connection_try_again),
            action = stringResource(Res.string.retry),
            onAction = onRetry,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            showArt = false
        )
        BriefDisplay.Empty -> HeroCard(
            label = stringResource(Res.string.home_brief_label_morning),
            title = stringResource(Res.string.home_brief_add_first),
            action = stringResource(Res.string.home_add_a_stock),
            onAction = onAddStock
        )
        BriefDisplay.Pending -> {
            val next = view.nextDigestLabel
            HeroCard(
                label = stringResource(Res.string.home_brief_label_morning),
                title = stringResource(Res.string.digest_pending_title),
                subtitle = when {
                    next == null && view.isPremium -> stringResource(Res.string.digest_pending_description_premium)
                    next == null -> stringResource(Res.string.digest_pending_description)
                    view.isPremium -> stringResource(Res.string.digest_pending_description_premium_at, next)
                    else -> stringResource(Res.string.digest_pending_description_at, next)
                },
                action = if (view.isPremium) null else stringResource(Res.string.home_brief_get_notified),
                onAction = onNotifyMe
            )
        }
        BriefDisplay.Ready -> {
            val total = view.stocks.size + view.lockedStocksCount
            val single = view.stocks.singleOrNull()?.takeIf { total == 1 }
            HeroCard(
                label = stringResource(
                    if (view.isStale) Res.string.latest_digest else Res.string.today_s_digest
                ),
                title = if (single != null) {
                    stringResource(Res.string.home_brief_title_one, single.name)
                } else {
                    stringResource(Res.string.home_brief_title_many, total)
                },
                action = stringResource(Res.string.home_brief_read),
                onAction = onOpenBrief
            )
        }
    }
}

@Composable
private fun HeroCard(
    label: String,
    title: String,
    action: String?,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    showArt: Boolean = true
) {
    val colors = GiTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 148.dp)
            .clip(GiRadius.lg)
            .background(colors.violetSoft)
    ) {
        if (showArt) {
            Brand3dImage(
                icon = Brand3dIcon.Chart,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = GiSpace.x3, y = GiSpace.x5)
                    .size(HeroArt)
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
    view: DailyDigestView,
    onClickStock: (String) -> Unit,
    onAddStock: () -> Unit,
    onAddSuggestion: (String) -> Unit,
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = view,
        modifier = modifier,
        transitionSpec = rememberGiStateFade(),
        contentKey = { it.stocksDisplay() },
        label = "homeStocks"
    ) { current ->
        when (current.stocksDisplay()) {
            StocksDisplay.Loading -> TilesSkeleton()
            StocksDisplay.None -> Unit
            StocksDisplay.Suggestions -> SuggestedStocks(view = current, onAdd = onAddSuggestion)
            StocksDisplay.YourStocks -> YourStocks(
                view = current,
                onClickStock = onClickStock,
                onAddStock = onAddStock,
                onUnlock = onUnlock
            )
        }
    }
}

private enum class StocksDisplay { Loading, None, Suggestions, YourStocks }

private fun DailyDigestView.stocksDisplay(): StocksDisplay = when {
    loading -> StocksDisplay.Loading
    error -> StocksDisplay.None
    status == DailyDigestStatus.EMPTY -> StocksDisplay.Suggestions
    else -> StocksDisplay.YourStocks
}

@Composable
private fun SuggestedStocks(view: DailyDigestView, onAdd: (String) -> Unit, modifier: Modifier = Modifier) {
    if (view.suggestedStocks.isEmpty()) return
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(GiSpace.x2)) {
        GiEyebrow(text = stringResource(Res.string.home_popular_to_start), modifier = Modifier.semantics { heading() })
        EqualRow {
            view.suggestedStocks.take(GRID_MAX).forEach { stock ->
                SuggestionTile(
                    stock = stock,
                    isAdding = stock.ticker in view.addingTickers,
                    isAdded = stock.ticker in view.addedTickers,
                    onAdd = { onAdd(stock.ticker) },
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
        }
    }
}

@Composable
private fun YourStocks(
    view: DailyDigestView,
    onClickStock: (String) -> Unit,
    onAddStock: () -> Unit,
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tiles = view.homeTiles()
    if (tiles.isEmpty()) return
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(GiSpace.x2)) {
        GiEyebrow(text = stringResource(Res.string.home_your_stocks), modifier = Modifier.semantics { heading() })
        if (tiles.size > GRID_MAX) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(GiSpace.x3)) {
                items(tiles, key = { it.ticker }) { tile ->
                    StockTile(
                        tile = tile,
                        onClick = { onClickStock(tile.ticker) },
                        modifier = Modifier.width(RailTileWidth)
                    )
                }
            }
        } else {
            EqualRow {
                tiles.forEach { tile ->
                    StockTile(
                        tile = tile,
                        onClick = { onClickStock(tile.ticker) },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
                if (tiles.size < GRID_MAX) {
                    val span = (GRID_MAX - tiles.size).toFloat()
                    AddStockTile(
                        onClick = onAddStock,
                        wide = span > 1f,
                        modifier = Modifier.weight(span).fillMaxHeight()
                    )
                }
            }
        }
        if (view.status == DailyDigestStatus.READY && view.lockedStocksCount > 0) {
            LockedRow(summary = view.lockedStocksSummary, onUnlock = onUnlock)
        }
    }
}

@Composable
private fun EqualRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(GiSpace.x3),
        content = content
    )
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
        GiLogoTile(initials = stock.initials, brandColor = stock.brandColor, imageUrl = stock.imageUrl, size = TileLogo)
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
private fun AddStockTile(onClick: () -> Unit, wide: Boolean, modifier: Modifier = Modifier) {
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
        Column(modifier = Modifier.weight(1f, fill = false)) {
            GiText(
                text = stringResource(Res.string.home_add_a_stock),
                style = GiTextStyle.Label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (wide) {
                GiText(
                    text = stringResource(Res.string.home_add_stock_hint),
                    style = GiTextStyle.Meta,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SuggestionTile(
    stock: RecommendedDigestCompany,
    isAdding: Boolean,
    isAdded: Boolean,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    GiCard(modifier = modifier, contentPadding = PaddingValues(GiSpace.x3)) {
        val tile =
            tickerStock(ticker = stock.ticker, title = stock.ticker, subtitle = stock.companyName, percent = null)
        GiLogoTile(initials = tile.initials, brandColor = tile.brandColor, size = TileLogo)
        Column {
            GiText(text = stock.ticker, style = GiTextStyle.Label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            GiText(text = stock.companyName, style = GiTextStyle.Meta, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        when {
            isAdding -> GiSpinner()
            isAdded -> Row(
                horizontalArrangement = Arrangement.spacedBy(GiSpace.x1),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = GiIcons.check,
                    contentDescription = null,
                    modifier = Modifier.size(GiIconSize.sm),
                    tint = GiTheme.colors.gain
                )
                GiText(text = stringResource(Res.string.done), style = GiTextStyle.Link, color = GiTheme.colors.gain)
            }
            else -> GiButton(
                text = stringResource(Res.string.add),
                onClick = onAdd,
                size = GiButtonSize.Small,
                variant = GiButtonVariant.Secondary,
                leadingIcon = GiIcons.plus
            )
        }
    }
}

@Composable
private fun LockedRow(summary: String?, onUnlock: () -> Unit) {
    GiCard(
        modifier = Modifier.fillMaxWidth(),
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
            repeat(GRID_MAX) { GiSkeleton(modifier = Modifier.weight(1f).height(124.dp)) }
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
private fun HomeBriefPreviewHost(view: DailyDigestView) {
    GPTInvestorTheme {
        Column(
            modifier = Modifier.padding(GiSpace.gutter),
            verticalArrangement = Arrangement.spacedBy(GiSpace.sectionGap)
        ) {
            HomeBriefCard(view = view, onOpenBrief = {}, onAddStock = {}, onNotifyMe = {}, onRetry = {})
            HomeStocksSection(view = view, onClickStock = {}, onAddStock = {}, onAddSuggestion = {}, onUnlock = {})
        }
    }
}

@PreviewLightDark
@Composable
private fun HomeBriefReadyPreview() {
    HomeBriefPreviewHost(
        DailyDigestView(
            stocks = previewStocks,
            lockedStocks = listOf(LockedStockDigestPresentation("MTNN", "MTN Nigeria", priceChange = 2.3)),
            lockedStocksCount = 1,
            lockedStocksSummary = "MTNN",
            isPremium = false
        )
    )
}

@PreviewLightDark
@Composable
private fun HomeBriefEmptyPreview() {
    HomeBriefPreviewHost(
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
private fun HomeBriefPendingPreview() {
    HomeBriefPreviewHost(
        DailyDigestView(status = DailyDigestStatus.PENDING, trackedTickers = listOf("AAPL"), isPremium = false)
    )
}
