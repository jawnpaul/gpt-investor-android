package com.thejawnpaul.gptinvestor.core.navigation

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.thejawnpaul.gptinvestor.Res
import com.thejawnpaul.gptinvestor.added_to_watchlist
import com.thejawnpaul.gptinvestor.core.platform.PlatformActions
import com.thejawnpaul.gptinvestor.failed_to_remove_from_watchlist
import com.thejawnpaul.gptinvestor.features.authentication.AuthenticationRoutes
import com.thejawnpaul.gptinvestor.features.onboarding.presentation.ui.AlertsQuestion
import com.thejawnpaul.gptinvestor.features.practice.PracticeRoutes
import com.thejawnpaul.gptinvestor.features.practice.presentation.PracticePortfolio
import com.thejawnpaul.gptinvestor.features.watchlist.presentation.ui.WatchlistScreen
import com.thejawnpaul.gptinvestor.features.watchlist.presentation.viewmodel.WatchlistAction
import com.thejawnpaul.gptinvestor.features.watchlist.presentation.viewmodel.WatchlistViewModel
import com.thejawnpaul.gptinvestor.removed_from_watchlist
import kotlinx.coroutines.flow.collectLatest
import org.jetbrains.compose.resources.getString
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

fun NavGraphBuilder.watchlistNavGraph(navController: NavHostController, platformActions: PlatformActions) {
    composable(Screen.WatchlistTabScreen.route) {
        val viewModel = koinViewModel<WatchlistViewModel>()
        val state by viewModel.uiState.collectAsState()
        val practicePortfolio = koinInject<PracticePortfolio>()

        LaunchedEffect(Unit) {
            viewModel.actions.collectLatest { action ->
                when (action) {
                    WatchlistAction.NavigateToSearch -> navController.navigate(Screen.SearchScreen.route)
                    WatchlistAction.NavigateToTopPicks -> navController.navigate(Screen.AllTopPicksScreen.route)
                    WatchlistAction.NavigateToSignUp ->
                        navController.navigateClearingBackStack(AuthenticationRoutes.SIGN_UP)
                    WatchlistAction.NavigateToLogin -> navController.navigateClearingBackStack(
                        AuthenticationRoutes.LOGIN
                    )
                    is WatchlistAction.NavigateToCompanyDetail -> navController.navigate(
                        Screen.CompanyDetailScreen.createRoute(action.ticker)
                    )
                    is WatchlistAction.ShowAddedMessage -> platformActions.showMessage(
                        getString(Res.string.added_to_watchlist, action.ticker)
                    )
                    is WatchlistAction.ShowRemovedMessage -> platformActions.showMessage(
                        getString(Res.string.removed_from_watchlist, action.ticker)
                    )
                    is WatchlistAction.ShowRemoveErrorMessage -> platformActions.showMessage(
                        getString(Res.string.failed_to_remove_from_watchlist, action.ticker)
                    )
                }
            }
        }

        WatchlistScreen(
            state = state,
            onEvent = viewModel::onEvent,
            practicePortfolio = { modifier ->
                practicePortfolio.Content(
                    onOpenCompany = { navController.navigate(Screen.CompanyDetailScreen.createRoute(it)) },
                    onFindStock = { navController.navigate(PracticeRoutes.FIND_STOCK) },
                    onOpenHistory = { navController.navigate(PracticeRoutes.HISTORY) },
                    onOpenLeaderboard = { navController.navigate(PracticeRoutes.LEADERBOARD) },
                    onOpenCheckIn = {
                        navController.navigate(PracticeRoutes.checkIn(it, PracticeRoutes.CHECK_IN_SOURCE_PORTFOLIO))
                    },
                    onMessage = { platformActions.showMessage(it) },
                    modifier = modifier
                )
            }
        )
        AlertsQuestion(
            state = viewModel.alertsQuestion.collectAsState().value,
            onEvent = viewModel::onAlertsQuestionEvent
        )
    }
}
