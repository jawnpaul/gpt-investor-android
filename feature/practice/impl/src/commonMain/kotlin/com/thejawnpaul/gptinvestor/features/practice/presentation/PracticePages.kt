package com.thejawnpaul.gptinvestor.features.practice.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.paging.compose.collectAsLazyPagingItems
import com.thejawnpaul.gptinvestor.core.navigation.CompanyRoutes
import com.thejawnpaul.gptinvestor.core.navigation.ConversationRoutes
import com.thejawnpaul.gptinvestor.core.navigation.NavigateOptions
import com.thejawnpaul.gptinvestor.core.navigation.Navigator
import com.thejawnpaul.gptinvestor.core.navigation.Page
import com.thejawnpaul.gptinvestor.core.navigation.PageProvider
import com.thejawnpaul.gptinvestor.features.practice.PracticeRoutes
import com.thejawnpaul.gptinvestor.features.practice.domain.PracticeTradingService
import com.thejawnpaul.gptinvestor.features.practice.domain.model.DetailsRequest
import com.thejawnpaul.gptinvestor.features.practice.domain.model.ShareCard
import com.thejawnpaul.gptinvestor.features.practice.domain.model.ShareRequest
import com.thejawnpaul.gptinvestor.features.practice.presentation.ui.PracticeCheckInScreen
import com.thejawnpaul.gptinvestor.features.practice.presentation.ui.PracticeFindStockScreen
import com.thejawnpaul.gptinvestor.features.practice.presentation.ui.PracticeHistoryScreen
import com.thejawnpaul.gptinvestor.features.practice.presentation.ui.PracticeLeaderboardScreen
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeCheckInAction
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeCheckInViewModel
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeFindStockAction
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeFindStockViewModel
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeHistoryAction
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeHistoryViewModel
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeLeaderboardAction
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeLeaderboardViewModel
import com.thejawnpaul.gptinvestor.practice.Res
import com.thejawnpaul.gptinvestor.practice.practice_check_in_ask_question
import com.thejawnpaul.gptinvestor.practice.practice_check_in_saved
import com.thejawnpaul.gptinvestor.theme.components.GiHaptics
import org.jetbrains.compose.resources.getString
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.Single

@Single(binds = [PageProvider::class])
internal class PracticePages : PageProvider {
    override val pages = listOf(
        Page(route = PracticeRoutes.FIND_STOCK) { FindStockPage(navigator) },
        Page(route = PracticeRoutes.HISTORY) { HistoryPage(navigator) },
        Page(route = PracticeRoutes.LEADERBOARD) { LeaderboardPage(navigator) },
        Page(
            route = PracticeRoutes.CHECK_IN,
            arguments = listOf(
                navArgument("ticker") { type = NavType.StringType },
                navArgument("source") {
                    type = NavType.StringType
                    defaultValue = PracticeRoutes.CHECK_IN_SOURCE_LINK
                }
            )
        ) { CheckInPage(navigator = navigator, onMessage = ::showMessage) }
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

@Composable
private fun CheckInPage(navigator: Navigator, onMessage: (String) -> Unit) {
    val viewModel = koinViewModel<PracticeCheckInViewModel>()
    val state by viewModel.state.collectAsState()
    val haptics = LocalHapticFeedback.current
    val showMessage by rememberUpdatedState(onMessage)
    LaunchedEffect(viewModel) {
        viewModel.actions.collect { action ->
            when (action) {
                PracticeCheckInAction.GoBack -> navigator.popBackStack()
                PracticeCheckInAction.ReasonSaved -> {
                    haptics.performHapticFeedback(GiHaptics.Confirm)
                    showMessage(getString(Res.string.practice_check_in_saved))
                    navigator.popBackStack()
                }
                PracticeCheckInAction.SaveFailed -> haptics.performHapticFeedback(GiHaptics.Reject)
                is PracticeCheckInAction.AskWhatChanged -> navigator.navigate(
                    ConversationRoutes.ask(
                        question = getString(Res.string.practice_check_in_ask_question, action.name),
                        ticker = action.ticker
                    ),
                    NavigateOptions(launchSingleTop = true)
                )
                is PracticeCheckInAction.OpenCompany -> navigator.navigate(
                    CompanyRoutes.detail(action.ticker),
                    NavigateOptions(launchSingleTop = true)
                )
                is PracticeCheckInAction.NoCheckIn -> navigator.navigate(
                    CompanyRoutes.detail(action.ticker),
                    NavigateOptions(popUpToRoute = PracticeRoutes.CHECK_IN, inclusive = true)
                )
            }
        }
    }
    PracticeCheckInScreen(state = state, onEvent = viewModel::handleEvent)
}

private const val SOURCE_LEADERBOARD = "leaderboard"
