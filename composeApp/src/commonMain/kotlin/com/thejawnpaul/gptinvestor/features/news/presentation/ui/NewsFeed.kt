package com.thejawnpaul.gptinvestor.features.news.presentation.ui

import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemContentType
import androidx.paging.compose.itemKey
import com.thejawnpaul.gptinvestor.Res
import com.thejawnpaul.gptinvestor.check_connection_try_again
import com.thejawnpaul.gptinvestor.features.news.domain.model.NewsTopic
import com.thejawnpaul.gptinvestor.features.news.domain.model.StoryPrice
import com.thejawnpaul.gptinvestor.features.news.domain.model.StoryPriceBasis
import com.thejawnpaul.gptinvestor.features.news.domain.model.StoryPriceStatus
import com.thejawnpaul.gptinvestor.features.news.domain.model.StoryStock
import com.thejawnpaul.gptinvestor.features.news.presentation.NewsFeedContent
import com.thejawnpaul.gptinvestor.features.news.presentation.NewsFeedEvent
import com.thejawnpaul.gptinvestor.features.news.presentation.NewsFeedState
import com.thejawnpaul.gptinvestor.features.news.presentation.NewsFilter
import com.thejawnpaul.gptinvestor.features.news.presentation.StoryCardUi
import com.thejawnpaul.gptinvestor.home_top_story_meta
import com.thejawnpaul.gptinvestor.news_add_stocks
import com.thejawnpaul.gptinvestor.news_cold_start_body
import com.thejawnpaul.gptinvestor.news_cold_start_title
import com.thejawnpaul.gptinvestor.news_connected_stocks
import com.thejawnpaul.gptinvestor.news_empty_body
import com.thejawnpaul.gptinvestor.news_empty_title
import com.thejawnpaul.gptinvestor.news_error_title
import com.thejawnpaul.gptinvestor.news_filter_all
import com.thejawnpaul.gptinvestor.news_filter_empty_body
import com.thejawnpaul.gptinvestor.news_filter_empty_title
import com.thejawnpaul.gptinvestor.news_filter_for_you
import com.thejawnpaul.gptinvestor.news_for_you_strip
import com.thejawnpaul.gptinvestor.news_loading_more
import com.thejawnpaul.gptinvestor.news_manage
import com.thejawnpaul.gptinvestor.news_more_error
import com.thejawnpaul.gptinvestor.news_paste_link_body
import com.thejawnpaul.gptinvestor.news_paste_link_title
import com.thejawnpaul.gptinvestor.news_popular_now
import com.thejawnpaul.gptinvestor.news_show_all
import com.thejawnpaul.gptinvestor.news_watch_reason
import com.thejawnpaul.gptinvestor.theme.GPTInvestorTheme
import com.thejawnpaul.gptinvestor.theme.GiEasing
import com.thejawnpaul.gptinvestor.theme.GiEdge
import com.thejawnpaul.gptinvestor.theme.GiIconSize
import com.thejawnpaul.gptinvestor.theme.GiMotion
import com.thejawnpaul.gptinvestor.theme.GiRadius
import com.thejawnpaul.gptinvestor.theme.GiSpace
import com.thejawnpaul.gptinvestor.theme.GiTheme
import com.thejawnpaul.gptinvestor.theme.Res as GiRes
import com.thejawnpaul.gptinvestor.theme.components.GiButton
import com.thejawnpaul.gptinvestor.theme.components.GiButtonSize
import com.thejawnpaul.gptinvestor.theme.components.GiButtonVariant
import com.thejawnpaul.gptinvestor.theme.components.GiCard
import com.thejawnpaul.gptinvestor.theme.components.GiChip
import com.thejawnpaul.gptinvestor.theme.components.GiEmptyState
import com.thejawnpaul.gptinvestor.theme.components.GiErrorState
import com.thejawnpaul.gptinvestor.theme.components.GiEyebrow
import com.thejawnpaul.gptinvestor.theme.components.GiIcons
import com.thejawnpaul.gptinvestor.theme.components.GiImage
import com.thejawnpaul.gptinvestor.theme.components.GiLogoTile
import com.thejawnpaul.gptinvestor.theme.components.GiSkeleton
import com.thejawnpaul.gptinvestor.theme.components.GiSpinner
import com.thejawnpaul.gptinvestor.theme.components.GiText
import com.thejawnpaul.gptinvestor.theme.components.GiTextStyle
import com.thejawnpaul.gptinvestor.theme.isReducedMotionEnabled
import com.thejawnpaul.gptinvestor.theme.try_again
import org.jetbrains.compose.resources.stringResource

private val StoryThumbSize = 72.dp
private val StackLogoSize = 24.dp
private val StackOverlap = 6.dp
private const val SKELETON_CARDS = 3

@Composable
fun NewsTab(
    state: NewsFeedState,
    stories: LazyPagingItems<StoryCardUi>,
    onEvent: (NewsFeedEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = isReducedMotionEnabled()
    val content = state.content(refresh = stories.loadState.refresh, storyCount = stories.itemCount)
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = GiSpace.gutter, end = GiSpace.gutter, bottom = GiSpace.sectionGap),
        verticalArrangement = Arrangement.spacedBy(GiSpace.x4)
    ) {
        stickyHeader(key = "news-filters", contentType = "news-filters") {
            FilterRow(
                filters = state.filters,
                selected = state.filter,
                onSelect = { onEvent(NewsFeedEvent.SelectFilter(it)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .background(GiTheme.colors.bg)
                    .padding(vertical = GiSpace.x2)
            )
        }
        when (content) {
            NewsFeedContent.Loading -> items(
                SKELETON_CARDS,
                key = { "news-skeleton-$it" },
                contentType = { "news-skeleton" }
            ) {
                StoryCardSkeleton(modifier = newsItemMotion(reducedMotion))
            }

            NewsFeedContent.Error -> item(key = "news-error", contentType = "news-state") {
                GiErrorState(
                    title = stringResource(Res.string.news_error_title),
                    body = stringResource(Res.string.check_connection_try_again),
                    actionText = stringResource(GiRes.string.try_again),
                    onAction = stories::retry,
                    modifier = newsItemMotion(reducedMotion).padding(top = GiSpace.x6)
                )
            }

            NewsFeedContent.Empty -> item(key = "news-empty", contentType = "news-state") {
                GiEmptyState(
                    icon = GiIcons.newspaper,
                    title = stringResource(Res.string.news_empty_title),
                    body = stringResource(Res.string.news_empty_body),
                    actionText = stringResource(GiRes.string.try_again),
                    onAction = stories::refresh,
                    modifier = newsItemMotion(reducedMotion).padding(top = GiSpace.x6)
                )
            }

            NewsFeedContent.FilterEmpty -> item(key = "news-filter-empty", contentType = "news-state") {
                GiEmptyState(
                    icon = GiIcons.newspaper,
                    title = stringResource(Res.string.news_filter_empty_title),
                    body = stringResource(Res.string.news_filter_empty_body),
                    actionText = stringResource(Res.string.news_show_all),
                    onAction = { onEvent(NewsFeedEvent.ShowAll) },
                    modifier = newsItemMotion(reducedMotion).padding(top = GiSpace.x6)
                )
            }

            is NewsFeedContent.ColdStart -> {
                item(key = "news-cold-start", contentType = "news-cold-start") {
                    ColdStartCard(
                        onAddStocks = { onEvent(NewsFeedEvent.AddStocks) },
                        modifier = newsItemMotion(reducedMotion)
                    )
                }
                if (content.showPopularHeader) {
                    item(key = "news-popular", contentType = "news-header") {
                        GiEyebrow(
                            text = stringResource(Res.string.news_popular_now),
                            modifier = newsItemMotion(reducedMotion).semantics { heading() }
                        )
                    }
                }
                storyItems(stories, reducedMotion, onEvent)
            }

            is NewsFeedContent.Stories -> {
                if (content.showForYouStrip) {
                    item(key = "news-for-you-strip", contentType = "news-strip") {
                        ForYouStrip(
                            onManage = { onEvent(NewsFeedEvent.ManageWatchlist) },
                            modifier = newsItemMotion(reducedMotion)
                        )
                    }
                }
                storyItems(stories, reducedMotion, onEvent)
            }
        }
        appendFooter(stories)
        item(key = "news-paste-link", contentType = "news-paste-link") {
            PasteLinkCard(
                onClick = { onEvent(NewsFeedEvent.PasteLink) },
                modifier = newsItemMotion(reducedMotion)
            )
        }
    }
}

private fun LazyListScope.storyItems(
    stories: LazyPagingItems<StoryCardUi>,
    reducedMotion: Boolean,
    onEvent: (NewsFeedEvent) -> Unit
) {
    items(
        count = stories.itemCount,
        key = stories.itemKey { "story-${it.id}" },
        contentType = stories.itemContentType { "news-story" }
    ) { index ->
        val card = stories[index] ?: return@items
        StoryCard(
            card = card,
            onClick = { onEvent(NewsFeedEvent.OpenStory(card.id)) },
            modifier = newsItemMotion(reducedMotion)
        )
    }
}

private fun LazyListScope.appendFooter(stories: LazyPagingItems<StoryCardUi>) {
    when (stories.loadState.append) {
        is LoadState.Loading -> item(key = "news-append-loading", contentType = "news-append") {
            val description = stringResource(Res.string.news_loading_more)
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

        is LoadState.Error -> item(key = "news-append-error", contentType = "news-append") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(GiSpace.x3),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GiText(
                    text = stringResource(Res.string.news_more_error),
                    style = GiTextStyle.BodySmall,
                    modifier = Modifier.weight(1f)
                )
                GiButton(
                    text = stringResource(GiRes.string.try_again),
                    onClick = stories::retry,
                    size = GiButtonSize.Medium,
                    variant = GiButtonVariant.Text
                )
            }
        }

        is LoadState.NotLoading -> Unit
    }
}

private fun LazyItemScope.newsItemMotion(reducedMotion: Boolean): Modifier = if (reducedMotion) {
    Modifier.animateItem(fadeInSpec = null, placementSpec = null, fadeOutSpec = null)
} else {
    Modifier.animateItem(
        fadeInSpec = tween(GiMotion.BASE, easing = GiEasing.emphasised),
        placementSpec = GiMotion.smooth(),
        fadeOutSpec = tween(GiMotion.FAST, easing = GiEasing.emphasised)
    )
}

@Composable
internal fun FilterRow(
    filters: List<NewsFilter>,
    selected: NewsFilter,
    onSelect: (NewsFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .bleedHorizontally()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = GiSpace.gutter),
        horizontalArrangement = Arrangement.spacedBy(GiSpace.x2)
    ) {
        filters.forEach { filter ->
            GiChip(
                text = filter.label(),
                onClick = { onSelect(filter) },
                selected = filter == selected,
                leadingIcon = filter.icon,
                singleChoice = true
            )
        }
    }
}

@Composable
internal fun ForYouStrip(onManage: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(GiSpace.x3),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GiText(
            text = stringResource(Res.string.news_for_you_strip),
            style = GiTextStyle.BodySmall,
            modifier = Modifier.weight(1f)
        )
        GiButton(
            text = stringResource(Res.string.news_manage),
            onClick = onManage,
            size = GiButtonSize.Small,
            variant = GiButtonVariant.Text
        )
    }
}

@Composable
internal fun ColdStartCard(onAddStocks: () -> Unit, modifier: Modifier = Modifier) {
    GiCard(modifier = modifier.fillMaxWidth()) {
        Icon(
            imageVector = GiIcons.sparkle,
            contentDescription = null,
            modifier = Modifier.size(GiIconSize.md),
            tint = GiTheme.colors.violet
        )
        GiText(
            text = stringResource(Res.string.news_cold_start_title),
            style = GiTextStyle.Label,
            modifier = Modifier.semantics { heading() }
        )
        GiText(text = stringResource(Res.string.news_cold_start_body), style = GiTextStyle.BodySmall)
        GiButton(
            text = stringResource(Res.string.news_add_stocks),
            onClick = onAddStocks,
            size = GiButtonSize.Small,
            variant = GiButtonVariant.Secondary,
            leadingIcon = GiIcons.plus
        )
    }
}

@Composable
internal fun StoryCard(card: StoryCardUi, onClick: () -> Unit, modifier: Modifier = Modifier) {
    GiCard(modifier = modifier.fillMaxWidth(), onClick = onClick) {
        Row(horizontalArrangement = Arrangement.spacedBy(GiSpace.x4), verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(GiSpace.x1)) {
                GiText(text = card.meta, style = GiTextStyle.Meta)
                GiText(
                    text = card.title,
                    style = GiTextStyle.Body,
                    color = GiTheme.colors.ink,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                if (card.hasWhyTags) WhyTags(watchedTickers = card.watchedTickers, topic = card.topic)
            }
            StoryThumb(imageUrl = card.imageUrl, size = StoryThumbSize)
        }
        if (card.connected.isNotEmpty()) ConnectedLogos(card = card, modifier = Modifier.padding(top = GiSpace.x1))
    }
}

@Composable
private fun WhyTags(watchedTickers: List<String>, topic: NewsTopic?) {
    FlowRow(
        modifier = Modifier.padding(top = GiSpace.x1),
        horizontalArrangement = Arrangement.spacedBy(GiSpace.x1_5),
        verticalArrangement = Arrangement.spacedBy(GiSpace.x1)
    ) {
        watchedTickers.forEach {
            NewsTag(text = stringResource(Res.string.news_watch_reason, it), icon = GiIcons.starFill, accent = true)
        }
        topic?.let { NewsTag(text = it.label, icon = GiIcons.newspaper) }
    }
}

@Composable
private fun NewsTag(text: String, icon: ImageVector, accent: Boolean = false) {
    val colors = GiTheme.colors
    Row(
        modifier = Modifier
            .clip(GiRadius.xs)
            .background(if (accent) colors.violetSoft else colors.tile)
            .padding(horizontal = GiSpace.x1_5, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(GiSpace.x1),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(12.dp),
            tint = if (accent) colors.violet else colors.muted
        )
        GiText(text = text, style = GiTextStyle.Tag, color = if (accent) colors.violet else colors.body)
    }
}

@Composable
private fun ConnectedLogos(card: StoryCardUi, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(GiTheme.colors.line)
        )
        LogoStack(
            stocks = card.connected,
            modifier = Modifier.padding(top = GiSpace.x3),
            spokenLabel = stringResource(Res.string.news_connected_stocks, card.connectedNames)
        )
    }
}

@Composable
internal fun LogoStack(stocks: List<StoryStock>, modifier: Modifier = Modifier, spokenLabel: String? = null) {
    Box(modifier = modifier.clearAndSetSemantics { if (spokenLabel != null) contentDescription = spokenLabel }) {
        stocks.forEachIndexed { index, stock ->
            GiLogoTile(
                initials = stock.ticker.take(2),
                imageUrl = stock.logoUrl,
                size = StackLogoSize,
                modifier = Modifier
                    .offset(x = (StackLogoSize - StackOverlap) * index)
                    .border(2.dp, GiTheme.colors.raised, GiRadius.sm)
            )
        }
        Box(
            Modifier.size(
                width = StackLogoSize + (StackLogoSize - StackOverlap) * (stocks.size - 1),
                height = StackLogoSize
            )
        )
    }
}

@Composable
internal fun StoryThumb(imageUrl: String?, size: Dp, modifier: Modifier = Modifier) {
    GiImage(
        url = imageUrl,
        modifier = modifier
            .size(size)
            .clip(GiRadius.sm)
            .background(GiTheme.colors.violetSoft)
            .clearAndSetSemantics {},
        shape = GiRadius.sm
    ) {
        Icon(
            imageVector = GiIcons.mark,
            contentDescription = null,
            modifier = Modifier.size(GiIconSize.lg),
            tint = GiTheme.colors.violet
        )
    }
}

@Composable
private fun PasteLinkCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    GiCard(modifier = modifier.fillMaxWidth(), onClick = onClick, contentPadding = PaddingValues(GiSpace.x4)) {
        Row(horizontalArrangement = Arrangement.spacedBy(GiSpace.x3), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = GiIcons.chatText,
                contentDescription = null,
                modifier = Modifier.size(GiIconSize.md),
                tint = GiTheme.colors.violet
            )
            Column(modifier = Modifier.weight(1f)) {
                GiText(text = stringResource(Res.string.news_paste_link_title), style = GiTextStyle.Label)
                GiText(text = stringResource(Res.string.news_paste_link_body), style = GiTextStyle.Meta)
            }
            Icon(
                imageVector = GiIcons.caretRight,
                contentDescription = null,
                modifier = Modifier.size(GiIconSize.sm),
                tint = GiTheme.colors.muted
            )
        }
    }
}

@Composable
internal fun StoryCardSkeleton(modifier: Modifier = Modifier) {
    GiCard(modifier = modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(GiSpace.x4)) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(GiSpace.x2)) {
                GiSkeleton(modifier = Modifier.fillMaxWidth(0.4f).height(12.dp))
                GiSkeleton(modifier = Modifier.fillMaxWidth().height(16.dp))
                GiSkeleton(modifier = Modifier.fillMaxWidth(0.7f).height(16.dp))
            }
            GiSkeleton(modifier = Modifier.size(StoryThumbSize))
        }
        GiSkeleton(modifier = Modifier.fillMaxWidth(0.8f).height(14.dp))
    }
}

private val RailCardWidth = 248.dp
private val TopStoryThumb = 40.dp

@Composable
internal fun DiscoverStoryCard(card: StoryCardUi, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val colors = GiTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    Column(
        modifier = modifier
            .width(RailCardWidth)
            .clip(GiRadius.md)
            .background(colors.raised)
            .border(GiEdge.width, colors.line, GiRadius.md)
    ) {
        Column(
            modifier = Modifier
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onOpen
                )
                .drawWithContent {
                    drawContent()
                    if (isPressed) drawRect(colors.ink.copy(alpha = GiMotion.PRESSED_ALPHA))
                }
        ) {
            GiImage(
                url = card.imageUrl,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f)
                    .background(colors.violetSoft)
                    .clearAndSetSemantics {}
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = GiIcons.mark,
                        contentDescription = null,
                        modifier = Modifier.size(GiIconSize.lg),
                        tint = colors.violet
                    )
                }
            }
            Column(
                modifier = Modifier.padding(GiSpace.x3),
                verticalArrangement = Arrangement.spacedBy(GiSpace.x2)
            ) {
                GiText(text = card.meta, style = GiTextStyle.Meta, maxLines = 1, overflow = TextOverflow.Ellipsis)
                GiText(
                    text = card.title,
                    style = GiTextStyle.Label,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (card.connected.isNotEmpty()) {
                    LogoStack(
                        stocks = card.connected,
                        spokenLabel = stringResource(Res.string.news_connected_stocks, card.connectedNames)
                    )
                }
            }
        }
    }
}

@Composable
internal fun DiscoverStoryCardSkeleton(modifier: Modifier = Modifier) {
    GiCard(
        modifier = modifier.width(RailCardWidth).clearAndSetSemantics {},
        contentPadding = PaddingValues(GiSpace.x3)
    ) {
        GiSkeleton(modifier = Modifier.fillMaxWidth().aspectRatio(2f))
        GiSkeleton(modifier = Modifier.fillMaxWidth(0.4f).height(12.dp))
        GiSkeleton(modifier = Modifier.fillMaxWidth().height(14.dp))
        GiSkeleton(modifier = Modifier.fillMaxWidth(0.7f).height(14.dp))
    }
}

@Composable
fun HomeTopStoryRow(card: StoryCardUi, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    GiCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onOpen,
        contentPadding = PaddingValues(horizontal = GiSpace.x4, vertical = GiSpace.x3)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(GiSpace.x3), verticalAlignment = Alignment.CenterVertically) {
            StoryThumb(imageUrl = card.imageUrl, size = TopStoryThumb)
            Column(modifier = Modifier.weight(1f)) {
                GiText(
                    text = stringResource(Res.string.home_top_story_meta, card.meta),
                    style = GiTextStyle.Meta,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                GiText(text = card.title, style = GiTextStyle.Label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(
                imageVector = GiIcons.caretRight,
                contentDescription = null,
                modifier = Modifier.size(GiIconSize.sm),
                tint = GiTheme.colors.muted
            )
        }
    }
}

@Composable
private fun NewsFilter.label(): String = when (this) {
    NewsFilter.All -> stringResource(Res.string.news_filter_all)
    NewsFilter.ForYou -> stringResource(Res.string.news_filter_for_you)
    is NewsFilter.Topic -> topic.label
}

private fun Modifier.bleedHorizontally(): Modifier = layout { measurable, constraints ->
    val bleed = GiSpace.gutter.roundToPx()
    val placeable = measurable.measure(
        constraints.copy(minWidth = constraints.maxWidth + bleed * 2, maxWidth = constraints.maxWidth + bleed * 2)
    )
    layout(constraints.maxWidth, placeable.height) { placeable.place(-bleed, 0) }
}

private val NewsFilter.icon: ImageVector?
    get() = if (this == NewsFilter.ForYou) GiIcons.sparkle else null

private fun previewStock(ticker: String, name: String) = StoryStock(
    ticker = ticker,
    name = name,
    exchange = "NASDAQ",
    logoUrl = null,
    reason = "",
    connection = null,
    source = null,
    isOnWatchlist = false,
    price = StoryPrice(
        basis = StoryPriceBasis.LAST_CLOSE,
        atStory = null,
        atStoryTime = null,
        now = null,
        nowTime = null,
        changePercent = null,
        status = StoryPriceStatus.UNAVAILABLE,
        nextOpenTime = null,
        bigMove = false
    ),
    currencySymbol = "$"
)

private val previewCard = StoryCardUi(
    id = "1",
    meta = "Reuters · 2h ago",
    title = "Chipmakers rally as demand for AI hardware outpaces supply forecasts",
    imageUrl = null,
    movers = listOf(previewStock("NVDA", "NVIDIA"), previewStock("AVGO", "Broadcom"), previewStock("AMD", "AMD")),
    movedCount = 5,
    connectedCount = 7,
    watchedTickers = listOf("NVDA"),
    topic = NewsTopic("ai", "AI")
)

@PreviewLightDark
@Preview(name = "200%", fontScale = 2f)
@Composable
private fun StoryCardPreview() {
    GPTInvestorTheme {
        Column(modifier = Modifier.padding(GiSpace.gutter), verticalArrangement = Arrangement.spacedBy(GiSpace.x4)) {
            StoryCard(card = previewCard, onClick = {})
            StoryCard(
                card = previewCard.copy(
                    movers = emptyList(),
                    watchedTickers = emptyList(),
                    topic = null
                ),
                onClick = {}
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun NewsFeedPartsPreview() {
    GPTInvestorTheme {
        Column(modifier = Modifier.padding(GiSpace.gutter), verticalArrangement = Arrangement.spacedBy(GiSpace.x4)) {
            FilterRow(
                filters = listOf(NewsFilter.All, NewsFilter.ForYou, NewsFilter.Topic(NewsTopic("ai", "AI"))),
                selected = NewsFilter.ForYou,
                onSelect = {}
            )
            ForYouStrip(onManage = {})
            ColdStartCard(onAddStocks = {})
            PasteLinkCard(onClick = {})
            StoryCardSkeleton()
        }
    }
}
