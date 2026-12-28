package com.thejawnpaul.gptinvestor.features.practice.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.paging.compose.collectAsLazyPagingItems
import com.thejawnpaul.gptinvestor.core.navigation.CompanyRoutes
import com.thejawnpaul.gptinvestor.core.navigation.Navigator
import com.thejawnpaul.gptinvestor.core.navigation.Page
import com.thejawnpaul.gptinvestor.core.navigation.PageProvider
import com.thejawnpaul.gptinvestor.features.practice.PracticeRoutes
import com.thejawnpaul.gptinvestor.features.practice.domain.PracticeTradingService
import com.thejawnpaul.gptinvestor.features.practice.domain.model.DetailsRequest
import com.thejawnpaul.gptinvestor.features.practice.domain.model.ShareCard
import com.thejawnpaul.gptinvestor.features.practice.domain.model.ShareRequest
import com.thejawnpaul.gptinvestor.features.practice.presentation.ui.PracticeFindStockScreen
import com.thejawnpaul.gptinvestor.features.practice.presentation.ui.PracticeHistoryScreen
import com.thejawnpaul.gptinvestor.features.practice.presentation.ui.PracticeLeaderboardScreen
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeFindStockAction
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeFindStockViewModel
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeHistoryAction
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeHistoryViewModel
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeLeaderboardAction
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeLeaderboardViewModel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.Single

@Single(binds = [PageProvider::class])
internal class PracticePages : PageProvider {
    override val pages = listOf(
        Page(route = PracticeRoutes.FIND_STOCK) { FindStockPage(navigator) },
        Page(route = PracticeRoutes.HISTORY) { HistoryPage(navigator) },
        Page(route = PracticeRoutes.LEADERBOARD) { LeaderboardPage(navigator) }
    )
}

@Composable
private fun FindStockPage(navigator: Navigator) {
    val viewModel = koinViewModel<PracticeFindStockViewModel>()
    val state by viewModel.state.collectAsState()
    LaunchedEffect(viewModel) {
        viewModel.actions.collect { action ->
            when (action) {
                is PracticeFindStockAction.OpenCompany -> navigator.navigate(CompanyRoutes.detail(action.ticker))
                PracticeFindStockAction.GoBack -> navigator.popBackStack()
            }
        }
    }
    PracticeFindStockScreen(state = state, onEvent = viewModel::handleEvent)
}

@Composable
private fun HistoryPage(navigator: Navigator) {
    val viewModel = koinViewModel<PracticeHistoryViewModel>()
    val trading = koinInject<PracticeTradingService>()
    val state by viewModel.state.collectAsState()
    val trades = state.openedFilters.associateWith { filter ->
        key(filter) { viewModel.trades.getValue(filter).collectAsLazyPagingItems() }
    }
    LaunchedEffect(viewModel) {
        viewModel.actions.collect { action ->
            when (action) {
                is PracticeHistoryAction.OpenDetails -> trading.openDetails(action.request)
                is PracticeHistoryAction.OpenCompany -> navigator.navigate(CompanyRoutes.detail(action.ticker))
                PracticeHistoryAction.GoBack -> navigator.popBackStack()
            }
        }
    }
    PracticeHistoryScreen(
        state = state,
        trades = trades[state.filter] ?: return,
        onEvent = viewModel::handleEvent,
        onFindStock = { navigator.navigate(PracticeRoutes.FIND_STOCK) }
    )
}

@Composable
private fun LeaderboardPage(navigator: Navigator) {
    val viewModel = koinViewModel<PracticeLeaderboardViewModel>()
    val trading = koinInject<PracticeTradingService>()
    val state by viewModel.state.collectAsState()
    val players = state.openedPeriods.associateWith { period ->
        key(period) { viewModel.players.getValue(period).collectAsLazyPagingItems() }
    }
    LaunchedEffect(viewModel) {
        viewModel.actions.collect { action ->
            when (action) {
                is PracticeLeaderboardAction.OpenCompany -> navigator.navigate(CompanyRoutes.detail(action.ticker))
                is PracticeLeaderboardAction.OpenHolding ->
                    trading.openDetails(DetailsRequest.Holding(action.ticker, SOURCE_LEADERBOARD))
                is PracticeLeaderboardAction.OpenReason -> trading.openReason(action.ticker, SOURCE_LEADERBOARD)
                PracticeLeaderboardAction.GoBack -> navigator.popBackStack()
            }
        }
    }
    PracticeLeaderboardScreen(
        state = state,
        players = players[state.period] ?: return,
        onEvent = viewModel::handleEvent,
        onShare = { trading.share(ShareRequest(ShareCard.Results(state.period), SOURCE_LEADERBOARD)) }
    )
}

private const val SOURCE_LEADERBOARD = "leaderboard"
