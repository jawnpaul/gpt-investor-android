package com.thejawnpaul.gptinvestor.features.practice.presentation.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemContentType
import androidx.paging.compose.itemKey
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardPeriod
import com.thejawnpaul.gptinvestor.features.practice.presentation.PracticeShareIcon
import com.thejawnpaul.gptinvestor.features.practice.presentation.countryName
import com.thejawnpaul.gptinvestor.features.practice.presentation.formatCount
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.LeaderboardRowUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.LeaderboardYouUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.PracticeLeaderboardUiState
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeLeaderboardEvent
import com.thejawnpaul.gptinvestor.practice.Res
import com.thejawnpaul.gptinvestor.practice.practice_leaderboard
import com.thejawnpaul.gptinvestor.practice.practice_leaderboard_all
import com.thejawnpaul.gptinvestor.practice.practice_leaderboard_empty_body
import com.thejawnpaul.gptinvestor.practice.practice_leaderboard_empty_title
import com.thejawnpaul.gptinvestor.practice.practice_leaderboard_error_title
import com.thejawnpaul.gptinvestor.practice.practice_leaderboard_footer
import com.thejawnpaul.gptinvestor.practice.practice_leaderboard_investor
import com.thejawnpaul.gptinvestor.practice.practice_leaderboard_loading
import com.thejawnpaul.gptinvestor.practice.practice_leaderboard_more_error
import com.thejawnpaul.gptinvestor.practice.practice_leaderboard_of
import com.thejawnpaul.gptinvestor.practice.practice_leaderboard_week
import com.thejawnpaul.gptinvestor.practice.practice_leaderboard_you
import com.thejawnpaul.gptinvestor.practice.practice_search_error_body
import com.thejawnpaul.gptinvestor.practice.practice_share_rank
import com.thejawnpaul.gptinvestor.theme.GiEasing
import com.thejawnpaul.gptinvestor.theme.GiIconSize
import com.thejawnpaul.gptinvestor.theme.GiMotion
import com.thejawnpaul.gptinvestor.theme.GiSpace
import com.thejawnpaul.gptinvestor.theme.GiTheme
import com.thejawnpaul.gptinvestor.theme.Res as GiRes
import com.thejawnpaul.gptinvestor.theme.back
import com.thejawnpaul.gptinvestor.theme.components.GiButton
import com.thejawnpaul.gptinvestor.theme.components.GiButtonSize
import com.thejawnpaul.gptinvestor.theme.components.GiButtonVariant
import com.thejawnpaul.gptinvestor.theme.components.GiDeltaPill
import com.thejawnpaul.gptinvestor.theme.components.GiEmptyState
import com.thejawnpaul.gptinvestor.theme.components.GiErrorState
import com.thejawnpaul.gptinvestor.theme.components.GiIcons
import com.thejawnpaul.gptinvestor.theme.components.GiImage
import com.thejawnpaul.gptinvestor.theme.components.GiListGroup
import com.thejawnpaul.gptinvestor.theme.components.GiSegmentedControl
import com.thejawnpaul.gptinvestor.theme.components.GiSkeleton
import com.thejawnpaul.gptinvestor.theme.components.GiSpinner
import com.thejawnpaul.gptinvestor.theme.components.GiText
import com.thejawnpaul.gptinvestor.theme.components.GiTextStyle
import com.thejawnpaul.gptinvestor.theme.components.GiTopBar
import com.thejawnpaul.gptinvestor.theme.components.giLazyListGroup
import com.thejawnpaul.gptinvestor.theme.components.isLargeText
import com.thejawnpaul.gptinvestor.theme.isReducedMotionEnabled
import com.thejawnpaul.gptinvestor.theme.try_again
import org.jetbrains.compose.resources.stringResource

private const val ROW_CONTENT_TYPE = "board_row"
private const val SKELETON_ROWS = 6
private val StateTop = 48.dp
private val RankWidth = 28.dp

@Composable
internal fun PracticeLeaderboardScreen(
    state: PracticeLeaderboardUiState,
    players: LazyPagingItems<LeaderboardRowUi>,
    onEvent: (PracticeLeaderboardEvent) -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier
) {
    val refresh = players.loadState.refresh
    val isEmpty = players.itemCount == 0
    val listStates = LeaderboardPeriod.entries.associateWith { rememberLazyListState() }
    val listState = listStates.getValue(state.period)
    val hasBar = state.you is LeaderboardYouUi.Ranked
    Column(modifier = modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
        GiTopBar(
            title = stringResource(Res.string.practice_leaderboard),
            onBack = { onEvent(PracticeLeaderboardEvent.Back) },
            backContentDescription = stringResource(GiRes.string.back)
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
            item(key = "period", contentType = "period") {
                GiSegmentedControl(
                    options = listOf(
                        stringResource(Res.string.practice_leaderboard_week),
                        stringResource(Res.string.practice_leaderboard_all)
                    ),
                    selectedIndex = state.period.ordinal,
                    onSelect = { onEvent(PracticeLeaderboardEvent.SelectPeriod(LeaderboardPeriod.entries[it])) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = GiSpace.gutter)
                )
            }

            item(key = "listTop", contentType = "spacer") { Box(modifier = Modifier.height(GiSpace.x6)) }

            when {
                isEmpty && refresh is LoadState.Loading -> item(key = "loading", contentType = "loading") {
                    LeaderboardSkeleton(modifier = Modifier.padding(horizontal = GiSpace.gutter))
                }

                isEmpty && refresh is LoadState.Error -> item(key = "error", contentType = "state") {
                    GiErrorState(
                        title = stringResource(Res.string.practice_leaderboard_error_title),
                        body = stringResource(Res.string.practice_search_error_body),
                        actionText = stringResource(GiRes.string.try_again),
                        onAction = { players.retry() },
                        modifier = Modifier.padding(top = StateTop - GiSpace.x6)
                    )
                }

                isEmpty && refresh is LoadState.NotLoading -> item(key = "empty", contentType = "state") {
                    GiEmptyState(
                        icon = GiIcons.chartLineUp,
                        title = stringResource(Res.string.practice_leaderboard_empty_title),
                        body = stringResource(Res.string.practice_leaderboard_empty_body),
                        modifier = Modifier.padding(horizontal = GiSpace.x8).padding(top = StateTop - GiSpace.x6)
                    )
                }

                else -> items(
                    count = players.itemCount,
                    key = players.itemKey { it.key },
                    contentType = players.itemContentType { ROW_CONTENT_TYPE }
                ) { index ->
                    players[index]?.let { row ->
                        PlayerRow(
                            row = row,
                            onOpen = if (state.canOpenHoldings) {
                                { onEvent(PracticeLeaderboardEvent.OpenHoldings(row.investorNumber)) }
                            } else {
                                null
                            },
                            modifier = Modifier.padding(horizontal = GiSpace.gutter)
                        )
                    }
                }
            }

            when (players.loadState.append) {
                is LoadState.Loading -> if (!isEmpty) {
                    item(key = "appendLoading", contentType = "append") { AppendLoading() }
                }

                is LoadState.Error -> item(key = "appendError", contentType = "append") {
                    AppendError(onRetry = { players.retry() })
                }

                is LoadState.NotLoading -> if (!isEmpty && players.loadState.append.endOfPaginationReached) {
                    item(key = "footer", contentType = "footer") {
                        GiText(
                            text = stringResource(Res.string.practice_leaderboard_footer),
                            style = GiTextStyle.Meta,
                            color = GiTheme.colors.muted,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = GiSpace.x3, start = GiSpace.gutter + GiSpace.x1, end = GiSpace.gutter)
                        )
                    }
                }
            }

            item(key = "bottomSpace", contentType = "spacer") {
                Column {
                    Box(modifier = Modifier.height(GiSpace.x8))
                    if (!hasBar) Box(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                }
            }
        }
        YouBar(
            you = state.you,
            onShare = onShare.takeIf { state.canShare },
            onOpen = if (state.canOpenHoldings) {
                { number -> onEvent(PracticeLeaderboardEvent.OpenHoldings(number)) }
            } else {
                null
            }
        )
    }
    state.holdings?.let { sheet ->
        InvestorHoldingsSheet(
            sheet = sheet,
            onOpenStock = { onEvent(PracticeLeaderboardEvent.OpenStock(it)) },
            onRetry = { onEvent(PracticeLeaderboardEvent.RetryHoldings) },
            onDismiss = { onEvent(PracticeLeaderboardEvent.DismissHoldings) }
        )
    }
}

@Composable
private fun YouBar(you: LeaderboardYouUi, onShare: (() -> Unit)?, onOpen: ((Long) -> Unit)?) {
    val reducedMotion = isReducedMotionEnabled()
    AnimatedContent(
        targetState = you,
        transitionSpec = {
            if (reducedMotion) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                fadeIn(tween(GiMotion.BASE, easing = GiEasing.emphasised)) togetherWith
                    fadeOut(tween(GiMotion.FAST, easing = GiEasing.emphasised))
            }
        },
        contentKey = { it::class },
        label = "leaderboard_you"
    ) { target ->
        if (target is LeaderboardYouUi.Ranked) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(GiTheme.colors.bg)
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(GiTheme.colors.line))
                Box(
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = GiSpace.gutter, vertical = GiSpace.x3)
                ) {
                    GiListGroup {
                        BoardRow(
                            rank = target.rank,
                            title = stringResource(Res.string.practice_leaderboard_you),
                            subtitle = stringResource(
                                Res.string.practice_leaderboard_of,
                                formatCount(target.players)
                            ),
                            returnPct = target.returnPct,
                            highlighted = true,
                            onShare = onShare,
                            onClick = if (onOpen != null && target.investorNumber != null) {
                                { onOpen(target.investorNumber) }
                            } else {
                                null
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerRow(row: LeaderboardRowUi, onOpen: (() -> Unit)?, modifier: Modifier = Modifier) {
    val investor = stringResource(Res.string.practice_leaderboard_investor, row.investorNumber.toString())
    BoardRow(
        rank = row.rank,
        title = if (row.isYou) stringResource(Res.string.practice_leaderboard_you) else investor,
        subtitle = row.countryCode?.let { countryName(it) },
        flagUrl = row.countryFlag,
        returnPct = row.returnPct,
        highlighted = row.isYou,
        modifier = modifier,
        onClick = onOpen
    )
}

@Composable
private fun BoardRow(
    rank: Int,
    title: String,
    subtitle: String?,
    returnPct: Double,
    highlighted: Boolean,
    modifier: Modifier = Modifier,
    flagUrl: String? = null,
    onShare: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    val largeText = isLargeText()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(if (highlighted) GiTheme.colors.violetSoft else Color.Transparent)
            .then(
                if (onClick != null) {
                    Modifier
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Button,
                            onClick = onClick
                        )
                        .background(
                            if (isPressed) {
                                GiTheme.colors.ink.copy(
                                    alpha = GiMotion.PRESSED_ALPHA
                                )
                            } else {
                                Color.Transparent
                            }
                        )
                } else {
                    Modifier
                }
            )
            .semantics(mergeDescendants = true) {}
            .heightIn(min = 64.dp)
            .padding(
                start = GiSpace.x4,
                end = if (onClick != null) GiSpace.x3 else GiSpace.x4,
                top = GiSpace.x3,
                bottom = GiSpace.x3
            ),
        horizontalArrangement = Arrangement.spacedBy(GiSpace.x3),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GiText(
            text = rank.toString(),
            style = GiTextStyle.Label,
            color = GiTheme.colors.muted,
            modifier = Modifier.widthIn(min = RankWidth),
            maxLines = 1
        )
        Column(modifier = Modifier.weight(1f)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(GiSpace.x3),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GiText(
                    text = title,
                    style = GiTextStyle.Label,
                    color = if (highlighted) GiTheme.colors.violet else GiTheme.colors.ink,
                    maxLines = if (largeText) Int.MAX_VALUE else 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (onShare != null) {
                    PracticeShareIcon(
                        contentDescription = stringResource(Res.string.practice_share_rank),
                        onClick = onShare,
                        tint = GiTheme.colors.muted
                    )
                }
            }
            if (subtitle != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(GiSpace.x2),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (flagUrl != null) {
                        GiImage(
                            url = flagUrl,
                            modifier = Modifier
                                .size(width = 18.dp, height = 12.dp)
                                .border(1.dp, GiTheme.colors.line, FlagShape),
                            shape = FlagShape
                        )
                    }
                    GiText(
                        text = subtitle,
                        style = GiTextStyle.Meta,
                        color = GiTheme.colors.muted,
                        maxLines = if (largeText) Int.MAX_VALUE else 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        GiDeltaPill(percent = returnPct)
        if (onClick != null) {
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
private fun LeaderboardSkeleton(modifier: Modifier = Modifier) {
    GiListGroup(modifier = modifier) {
        repeat(SKELETON_ROWS) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .padding(horizontal = GiSpace.x4, vertical = GiSpace.x3),
                horizontalArrangement = Arrangement.spacedBy(GiSpace.x3),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GiSkeleton(modifier = Modifier.width(RankWidth).height(14.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(GiSpace.x2)) {
                    GiSkeleton(modifier = Modifier.fillMaxWidth(0.5f).height(14.dp))
                    GiSkeleton(modifier = Modifier.fillMaxWidth(0.3f).height(12.dp))
                }
                GiSkeleton(modifier = Modifier.width(64.dp).height(24.dp))
            }
        }
    }
}

@Composable
private fun AppendLoading() {
    val description = stringResource(Res.string.practice_leaderboard_loading)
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
            text = stringResource(Res.string.practice_leaderboard_more_error),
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

private val FlagShape = RoundedCornerShape(2.dp)
