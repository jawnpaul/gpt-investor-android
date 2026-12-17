package com.thejawnpaul.gptinvestor.features.practice.presentation.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.thejawnpaul.gptinvestor.features.practice.domain.model.SearchSectionKind
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.FindStockContent
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.PracticeFindStockUiState
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeFindStockEvent
import com.thejawnpaul.gptinvestor.practice.Res
import com.thejawnpaul.gptinvestor.practice.practice_clear_search
import com.thejawnpaul.gptinvestor.practice.practice_find_stock
import com.thejawnpaul.gptinvestor.practice.practice_most_practised
import com.thejawnpaul.gptinvestor.practice.practice_no_results_body
import com.thejawnpaul.gptinvestor.practice.practice_no_results_title
import com.thejawnpaul.gptinvestor.practice.practice_results
import com.thejawnpaul.gptinvestor.practice.practice_search_error_body
import com.thejawnpaul.gptinvestor.practice.practice_search_error_title
import com.thejawnpaul.gptinvestor.practice.practice_search_placeholder
import com.thejawnpaul.gptinvestor.practice.practice_search_prompt_title
import com.thejawnpaul.gptinvestor.practice.practice_your_watchlist
import com.thejawnpaul.gptinvestor.theme.GiEasing
import com.thejawnpaul.gptinvestor.theme.GiMotion
import com.thejawnpaul.gptinvestor.theme.GiSpace
import com.thejawnpaul.gptinvestor.theme.Res as GiRes
import com.thejawnpaul.gptinvestor.theme.back
import com.thejawnpaul.gptinvestor.theme.components.GiEmptyState
import com.thejawnpaul.gptinvestor.theme.components.GiErrorState
import com.thejawnpaul.gptinvestor.theme.components.GiIcons
import com.thejawnpaul.gptinvestor.theme.components.GiSearchField
import com.thejawnpaul.gptinvestor.theme.components.GiTopBar
import com.thejawnpaul.gptinvestor.theme.isReducedMotionEnabled
import com.thejawnpaul.gptinvestor.theme.try_again
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun PracticeFindStockScreen(
    state: PracticeFindStockUiState,
    onEvent: (PracticeFindStockEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = isReducedMotionEnabled()
    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .imePadding()
    ) {
        GiTopBar(
            title = stringResource(Res.string.practice_find_stock),
            onBack = { onEvent(PracticeFindStockEvent.Back) },
            backContentDescription = stringResource(GiRes.string.back)
        )
        GiSearchField(
            value = state.query,
            onValueChange = { onEvent(PracticeFindStockEvent.QueryChanged(it)) },
            placeholder = stringResource(Res.string.practice_search_placeholder),
            clearContentDescription = stringResource(Res.string.practice_clear_search),
            modifier = Modifier.padding(horizontal = GiSpace.gutter)
        )
        AnimatedContent(
            targetState = state.content,
            modifier = Modifier.weight(1f),
            transitionSpec = {
                if (reducedMotion) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    fadeIn(tween(GiMotion.BASE, easing = GiEasing.emphasised)) togetherWith
                        fadeOut(tween(GiMotion.FAST, easing = GiEasing.emphasised))
                }
            },
            contentKey = { it::class },
            label = "practice_find_stock"
        ) { content ->
            when (content) {
                FindStockContent.Loading -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = GiSpace.gutter, end = GiSpace.gutter, top = GiSpace.x6)
                ) {
                    SkeletonStockList()
                }
                FindStockContent.Error -> GiErrorState(
                    title = stringResource(Res.string.practice_search_error_title),
                    body = stringResource(Res.string.practice_search_error_body),
                    actionText = stringResource(GiRes.string.try_again),
                    onAction = { onEvent(PracticeFindStockEvent.Retry) }
                )
                FindStockContent.Prompt -> GiEmptyState(
                    icon = GiIcons.magnifyingGlass,
                    title = stringResource(Res.string.practice_search_prompt_title),
                    body = stringResource(Res.string.practice_no_results_body),
                    modifier = Modifier.padding(horizontal = GiSpace.gutter, vertical = GiSpace.x10)
                )
                is FindStockContent.NoResults -> GiEmptyState(
                    icon = GiIcons.magnifyingGlass,
                    title = stringResource(Res.string.practice_no_results_title, content.query),
                    body = stringResource(Res.string.practice_no_results_body),
                    modifier = Modifier.padding(horizontal = GiSpace.gutter, vertical = GiSpace.x10)
                )
                is FindStockContent.Sections -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = GiSpace.gutter,
                        end = GiSpace.gutter,
                        top = GiSpace.x6,
                        bottom = GiSpace.x10
                    ),
                    verticalArrangement = Arrangement.spacedBy(GiSpace.x6)
                ) {
                    items(items = content.sections, key = { it.kind }, contentType = { "section" }) { section ->
                        StockSection(
                            title = stringResource(
                                when (section.kind) {
                                    SearchSectionKind.Watchlist -> Res.string.practice_your_watchlist
                                    SearchSectionKind.MostPractised -> Res.string.practice_most_practised
                                    SearchSectionKind.Results -> Res.string.practice_results
                                }
                            ),
                            stocks = section.stocks,
                            onOpen = { onEvent(PracticeFindStockEvent.OpenStock(it.ticker, it.market)) }
                        )
                    }
                }
            }
        }
    }
}
