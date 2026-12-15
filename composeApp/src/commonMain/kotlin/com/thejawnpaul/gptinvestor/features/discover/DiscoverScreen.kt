package com.thejawnpaul.gptinvestor.features.discover

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.thejawnpaul.gptinvestor.Res
import com.thejawnpaul.gptinvestor.browse_all_companies
import com.thejawnpaul.gptinvestor.browse_filter_by_sector_or_market
import com.thejawnpaul.gptinvestor.check_connection_try_again
import com.thejawnpaul.gptinvestor.core.ui.Brand3dIcon
import com.thejawnpaul.gptinvestor.core.ui.Brand3dImage
import com.thejawnpaul.gptinvestor.discover
import com.thejawnpaul.gptinvestor.discover_breakdown_subtitle
import com.thejawnpaul.gptinvestor.discover_breakdown_title
import com.thejawnpaul.gptinvestor.discover_news
import com.thejawnpaul.gptinvestor.discover_picks_error_title
import com.thejawnpaul.gptinvestor.discover_search_stocks
import com.thejawnpaul.gptinvestor.features.news.presentation.NewsFeedContent
import com.thejawnpaul.gptinvestor.features.news.presentation.NewsFeedEvent
import com.thejawnpaul.gptinvestor.features.news.presentation.NewsFeedState
import com.thejawnpaul.gptinvestor.features.news.presentation.StoryCardUi
import com.thejawnpaul.gptinvestor.features.news.presentation.ui.ColdStartCard
import com.thejawnpaul.gptinvestor.features.news.presentation.ui.DiscoverStoryCard
import com.thejawnpaul.gptinvestor.features.news.presentation.ui.DiscoverStoryCardSkeleton
import com.thejawnpaul.gptinvestor.features.news.presentation.ui.FilterRow
import com.thejawnpaul.gptinvestor.features.news.presentation.ui.ForYouStrip
import com.thejawnpaul.gptinvestor.features.toppick.presentation.model.TopPickPresentation
import com.thejawnpaul.gptinvestor.features.toppick.presentation.state.TopPicksView
import com.thejawnpaul.gptinvestor.features.toppick.presentation.ui.NoPicksForGoalNote
import com.thejawnpaul.gptinvestor.features.toppick.presentation.ui.revealEnter
import com.thejawnpaul.gptinvestor.features.toppick.presentation.ui.revealExit
import com.thejawnpaul.gptinvestor.news_empty_title
import com.thejawnpaul.gptinvestor.news_error_title
import com.thejawnpaul.gptinvestor.news_filter_empty_title
import com.thejawnpaul.gptinvestor.news_show_all
import com.thejawnpaul.gptinvestor.see_all
import com.thejawnpaul.gptinvestor.tag_new
import com.thejawnpaul.gptinvestor.theme.GPTInvestorTheme
import com.thejawnpaul.gptinvestor.theme.GiControlHeight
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
import com.thejawnpaul.gptinvestor.theme.components.GiDivider
import com.thejawnpaul.gptinvestor.theme.components.GiIcons
import com.thejawnpaul.gptinvestor.theme.components.GiLargeTopBar
import com.thejawnpaul.gptinvestor.theme.components.GiListGroup
import com.thejawnpaul.gptinvestor.theme.components.GiSectionHeader
import com.thejawnpaul.gptinvestor.theme.components.GiSignInBanner
import com.thejawnpaul.gptinvestor.theme.components.GiText
import com.thejawnpaul.gptinvestor.theme.components.GiTextStyle
import com.thejawnpaul.gptinvestor.theme.isReducedMotionEnabled
import com.thejawnpaul.gptinvestor.theme.rememberGiStateFade
import com.thejawnpaul.gptinvestor.theme.try_again
import com.thejawnpaul.gptinvestor.top_picks_today
import kotlinx.coroutines.flow.flowOf
import org.jetbrains.compose.resources.stringResource

@Composable
fun DiscoverScreen(
    picksState: DiscoveryScreenState,
    onPicksEvent: (DiscoveryEvent) -> Unit,
    newsState: NewsFeedState,
    stories: LazyPagingItems<StoryCardUi>,
    onNewsEvent: (NewsFeedEvent) -> Unit,
    onSeeAllNews: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = isReducedMotionEnabled()
    val gutter = Modifier.padding(horizontal = GiSpace.gutter)
    val listState = rememberLazyListState()
    remember(picksState.showSignInBanner) {
        if (listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0) {
            listState.requestScrollToItem(0)
        }
    }
    Scaffold(
        modifier = modifier,
        containerColor = GiTheme.colors.bg,
        contentWindowInsets = WindowInsets(0),
        topBar = { GiLargeTopBar(title = stringResource(Res.string.discover)) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.padding(innerPadding).fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(top = GiSpace.x2, bottom = GiSpace.sectionGap),
            verticalArrangement = Arrangement.spacedBy(GiSpace.sectionGap)
        ) {
            if (picksState.showSignInBanner) {
                item(key = "sign_in_banner") {
                    GiSignInBanner(onClick = { onPicksEvent(DiscoveryEvent.GoToLogin) }, modifier = gutter)
                }
            }
            item(key = "search") {
                DiscoverSearchEntry(onClick = { onPicksEvent(DiscoveryEvent.GoToSearch) }, modifier = gutter)
            }
            if (picksState.showGoalBanner) {
                item(key = "goal_banner", contentType = "goal_banner") {
                    GoalBanner(
                        onSelect = { onPicksEvent(DiscoveryEvent.AnswerGoal(it)) },
                        onDismiss = { onPicksEvent(DiscoveryEvent.DismissGoalBanner) },
                        modifier = discoverItemMotion(reducedMotion).then(gutter)
                    )
                }
            }
            item(key = "news", contentType = "news") {
                TodaysNewsSection(
                    state = newsState,
                    stories = stories,
                    onEvent = onNewsEvent,
                    onSeeAll = onSeeAllNews
                )
            }
            item(key = "tools", contentType = "tools") {
                DiscoverTools(
                    onBrowse = { onPicksEvent(DiscoveryEvent.GoToBrowse) },
                    onBreakdown = { onPicksEvent(DiscoveryEvent.GoToBreakdown) },
                    modifier = gutter
                )
            }
            if (picksState.showTopPicksSection) {
                item(key = "picks", contentType = "picks") {
                    TopPicksSection(
                        view = picksState.topPicksView,
                        picks = picksState.previewTopPicks,
                        noPicksForGoal = picksState.noPicksForGoal,
                        onSeeAll = { onPicksEvent(DiscoveryEvent.GoToAllTopPicks) },
                        onRetry = { onPicksEvent(DiscoveryEvent.RetryTopPicks) },
                        onClickPick = { onPicksEvent(DiscoveryEvent.ClickTopPick(id = it)) },
                        modifier = discoverItemMotion(reducedMotion)
                    )
                }
            }
        }
    }
}

private const val NEWS_RAIL_MAX = 8

@Composable
private fun TodaysNewsSection(
    state: NewsFeedState,
    stories: LazyPagingItems<StoryCardUi>,
    onEvent: (NewsFeedEvent) -> Unit,
    onSeeAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gutter = Modifier.padding(horizontal = GiSpace.gutter)
    val content = state.content(refresh = stories.loadState.refresh, storyCount = stories.itemCount)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(GiSpace.titleToContent)) {
        GiSectionHeader(
            title = stringResource(Res.string.discover_news),
            modifier = gutter.semantics { heading() },
            trailingText = stringResource(Res.string.see_all),
            onTrailingClick = onSeeAll
        )
        FilterRow(
            filters = state.filters,
            selected = state.filter,
            onSelect = { onEvent(NewsFeedEvent.SelectFilter(it)) },
            modifier = gutter.fillMaxWidth()
        )
        AnimatedContent(
            targetState = content,
            transitionSpec = rememberGiStateFade(),
            contentKey = { it::class },
            label = "discoverNews"
        ) { current ->
            Column(verticalArrangement = Arrangement.spacedBy(GiSpace.titleToContent)) {
                when (current) {
                    NewsFeedContent.Loading -> StoryRail(count = { 2 }) { DiscoverStoryCardSkeleton() }
                    NewsFeedContent.Error -> DiscoverSectionError(
                        title = stringResource(Res.string.news_error_title),
                        body = stringResource(Res.string.check_connection_try_again),
                        onRetry = stories::retry,
                        modifier = gutter
                    )
                    NewsFeedContent.Empty -> Row(
                        modifier = gutter.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(GiSpace.x3),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GiText(
                            text = stringResource(Res.string.news_empty_title),
                            modifier = Modifier.weight(1f),
                            style = GiTextStyle.BodySmall
                        )
                        GiButton(
                            text = stringResource(GiRes.string.try_again),
                            onClick = stories::refresh,
                            size = GiButtonSize.Small,
                            variant = GiButtonVariant.Text
                        )
                    }
                    NewsFeedContent.FilterEmpty -> Row(
                        modifier = gutter.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(GiSpace.x3),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GiText(
                            text = stringResource(Res.string.news_filter_empty_title),
                            modifier = Modifier.weight(1f),
                            style = GiTextStyle.BodySmall
                        )
                        GiButton(
                            text = stringResource(Res.string.news_show_all),
                            onClick = { onEvent(NewsFeedEvent.ShowAll) },
                            size = GiButtonSize.Small,
                            variant = GiButtonVariant.Text
                        )
                    }
                    is NewsFeedContent.ColdStart -> {
                        ColdStartCard(onAddStocks = { onEvent(NewsFeedEvent.AddStocks) }, modifier = gutter)
                        if (current.showPopularHeader) StoriesRail(stories = stories, onEvent = onEvent)
                    }
                    is NewsFeedContent.Stories -> {
                        if (current.showForYouStrip) {
                            ForYouStrip(onManage = { onEvent(NewsFeedEvent.ManageWatchlist) }, modifier = gutter)
                        }
                        StoriesRail(stories = stories, onEvent = onEvent)
                    }
                }
            }
        }
    }
}

@Composable
private fun StoriesRail(stories: LazyPagingItems<StoryCardUi>, onEvent: (NewsFeedEvent) -> Unit) {
    StoryRail(
        count = { minOf(stories.itemCount, NEWS_RAIL_MAX) },
        key = stories.itemKey { it.id }
    ) { index ->
        stories[index]?.let { card ->
            DiscoverStoryCard(
                card = card,
                onOpen = { onEvent(NewsFeedEvent.OpenStory(card.id)) }
            )
        }
    }
}

@Composable
private fun StoryRail(count: () -> Int, key: (Int) -> Any = { it }, item: @Composable (Int) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = GiSpace.gutter),
        horizontalArrangement = Arrangement.spacedBy(GiSpace.x3)
    ) {
        items(count(), key = key) { index -> item(index) }
    }
}

@Composable
private fun DiscoverTools(onBrowse: () -> Unit, onBreakdown: () -> Unit, modifier: Modifier = Modifier) {
    GiListGroup(modifier = modifier) {
        ToolRow(
            icon = Brand3dIcon.Globe,
            title = stringResource(Res.string.browse_all_companies),
            subtitle = stringResource(Res.string.browse_filter_by_sector_or_market),
            onClick = onBrowse
        )
        GiDivider()
        ToolRow(
            icon = Brand3dIcon.Report,
            title = stringResource(Res.string.discover_breakdown_title),
            subtitle = stringResource(Res.string.discover_breakdown_subtitle),
            onClick = onBreakdown,
            tag = stringResource(Res.string.tag_new)
        )
    }
}

@Composable
private fun ToolRow(icon: Brand3dIcon, title: String, subtitle: String, onClick: () -> Unit, tag: String? = null) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = GiSpace.stockRow)
            .clickable(interactionSource = interactionSource, indication = null, role = Role.Button, onClick = onClick)
            .background(if (isPressed) GiTheme.colors.ink.copy(alpha = GiMotion.PRESSED_ALPHA) else Color.Transparent)
            .padding(horizontal = GiSpace.x4, vertical = GiSpace.x3),
        horizontalArrangement = Arrangement.spacedBy(GiSpace.x3),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Brand3dImage(icon = icon, modifier = Modifier.size(GiIconSize.xl))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(GiSpace.x2),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GiText(text = title, style = GiTextStyle.Label)
                if (tag != null) NewTag(text = tag)
            }
            GiText(
                text = subtitle,
                style = GiTextStyle.MetaRelaxed,
                color = GiTheme.colors.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = GiIcons.caretRight,
            contentDescription = null,
            modifier = Modifier.size(GiIconSize.sm),
            tint = GiTheme.colors.muted
        )
    }
}

@Composable
private fun NewTag(text: String) {
    GiText(
        text = text,
        modifier = Modifier
            .clip(GiRadius.xs)
            .background(GiTheme.colors.violetSoft)
            .padding(horizontal = GiSpace.x1_5, vertical = GiSpace.x0_5),
        style = GiTextStyle.Tag,
        color = GiTheme.colors.violet
    )
}

@Composable
private fun TopPicksSection(
    view: TopPicksView,
    picks: List<TopPickPresentation>,
    onSeeAll: () -> Unit,
    onRetry: () -> Unit,
    onClickPick: (String) -> Unit,
    noPicksForGoal: Boolean,
    modifier: Modifier = Modifier
) {
    val gutter = Modifier.padding(horizontal = GiSpace.gutter)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(GiSpace.titleToContent)) {
        GiSectionHeader(
            title = stringResource(Res.string.top_picks_today),
            modifier = gutter.semantics { heading() },
            trailingText = stringResource(Res.string.see_all),
            onTrailingClick = onSeeAll
        )
        val reducedMotion = isReducedMotionEnabled()
        AnimatedVisibility(
            visible = noPicksForGoal,
            enter = revealEnter(reducedMotion),
            exit = revealExit(reducedMotion)
        ) {
            NoPicksForGoalNote(modifier = gutter)
        }
        when {
            view.loading && view.topPicks.isEmpty() -> TopPicksSkeleton(modifier = gutter)
            view.showError -> DiscoverSectionError(
                title = stringResource(Res.string.discover_picks_error_title),
                body = stringResource(Res.string.check_connection_try_again),
                onRetry = onRetry,
                modifier = gutter
            )
            else -> LazyRow(
                contentPadding = PaddingValues(horizontal = GiSpace.gutter),
                horizontalArrangement = Arrangement.spacedBy(GiSpace.x3)
            ) {
                items(picks, key = { it.id }) { pick ->
                    TopPickCard(
                        pick = pick,
                        onClick = { onClickPick(pick.id) },
                        modifier = discoverItemMotion(reducedMotion).width(PickCardWidth),
                        highlighted = true
                    )
                }
            }
        }
    }
}

private val PickCardWidth = 280.dp

private fun LazyItemScope.discoverItemMotion(reducedMotion: Boolean): Modifier = if (reducedMotion) {
    Modifier.animateItem(fadeInSpec = null, placementSpec = null, fadeOutSpec = null)
} else {
    Modifier.animateItem(
        fadeInSpec = tween(GiMotion.BASE, easing = GiEasing.emphasised),
        placementSpec = GiMotion.smooth(),
        fadeOutSpec = tween(GiMotion.FAST, easing = GiEasing.emphasised)
    )
}

@Composable
private fun DiscoverSearchEntry(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = GiTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = GiControlHeight.search)
            .clip(GiRadius.sm)
            .background(colors.raised)
            .border(GiEdge.width, colors.line, GiRadius.sm)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .background(if (isPressed) colors.ink.copy(alpha = GiMotion.PRESSED_ALPHA) else Color.Transparent)
            .padding(horizontal = GiSpace.x4, vertical = GiSpace.x2),
        horizontalArrangement = Arrangement.spacedBy(GiSpace.x3),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = GiIcons.magnifyingGlass,
            contentDescription = null,
            modifier = Modifier.size(GiIconSize.md),
            tint = colors.muted
        )
        GiText(
            text = stringResource(Res.string.discover_search_stocks),
            modifier = Modifier.weight(1f),
            style = GiTextStyle.Input,
            color = colors.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private val previewPicks = listOf(
    TopPickPresentation(
        id = "1",
        ticker = "GOOGL",
        companyName = "Alphabet Inc.",
        rationale = "Alphabet remains a cornerstone of the digital economy. Its dominance in search and " +
            "advertising provides a massive cash engine to fund its aggressive AI infrastructure build-out.",
        metrics = emptyList(),
        risks = emptyList(),
        confidenceScore = 80,
        isSaved = false,
        percentageChange = 1.2f,
        currentPrice = 185.0f
    ),
    TopPickPresentation(
        id = "2",
        ticker = "AVGO",
        companyName = "Broadcom Inc.",
        rationale = "Broadcom is the primary beneficiary of the AI infrastructure boom.",
        metrics = emptyList(),
        risks = emptyList(),
        confidenceScore = 75,
        isSaved = false,
        percentageChange = 0.4f,
        currentPrice = 320.0f
    )
)

@Composable
private fun DiscoverPreview(state: DiscoveryScreenState) {
    GPTInvestorTheme {
        DiscoverScreen(
            picksState = state,
            onPicksEvent = {},
            newsState = NewsFeedState(),
            stories = flowOf(PagingData.empty<StoryCardUi>()).collectAsLazyPagingItems(),
            onNewsEvent = {},
            onSeeAllNews = {}
        )
    }
}

@PreviewLightDark
@Preview(name = "200%", fontScale = 2f)
@Composable
private fun DiscoverScreenLoadedPreview() {
    DiscoverPreview(DiscoveryScreenState(topPicksView = TopPicksView(topPicks = previewPicks)))
}

@PreviewLightDark
@Composable
private fun DiscoverScreenSignInErrorPreview() {
    DiscoverPreview(
        DiscoveryScreenState(showSignInBanner = true, topPicksView = TopPicksView(error = "Something went wrong"))
    )
}
