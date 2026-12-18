package com.thejawnpaul.gptinvestor.core.navigation

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.thejawnpaul.gptinvestor.Res
import com.thejawnpaul.gptinvestor.added_to_watchlist_error
import com.thejawnpaul.gptinvestor.added_to_watchlist_success
import com.thejawnpaul.gptinvestor.answer_copied
import com.thejawnpaul.gptinvestor.core.platform.PlatformActions
import com.thejawnpaul.gptinvestor.failed_to_remove_from_watchlist
import com.thejawnpaul.gptinvestor.features.authentication.AuthenticationRoutes
import com.thejawnpaul.gptinvestor.features.company.presentation.ui.CompanyDetailScreen
import com.thejawnpaul.gptinvestor.features.company.presentation.ui.WebViewScreen
import com.thejawnpaul.gptinvestor.features.company.presentation.viewmodel.CompanyDetailAction
import com.thejawnpaul.gptinvestor.features.company.presentation.viewmodel.CompanyViewModel
import com.thejawnpaul.gptinvestor.features.onboarding.presentation.ui.AlertsQuestion
import com.thejawnpaul.gptinvestor.features.practice.domain.PracticeTrading
import com.thejawnpaul.gptinvestor.removed_from_watchlist
import com.thejawnpaul.gptinvestor.share_brief_text
import com.thejawnpaul.gptinvestor.theme.components.GiHaptics
import com.thejawnpaul.gptinvestor.theme.components.GiIcons
import com.thejawnpaul.gptinvestor.theme.components.GiToastResult
import com.thejawnpaul.gptinvestor.theme.components.rememberGiToastState
import com.thejawnpaul.gptinvestor.view
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

fun NavGraphBuilder.companyNavGraph(navController: NavHostController, platformActions: PlatformActions) {
    composable(
        route = Screen.CompanyDetailScreen.route,
        arguments = listOf(
            navArgument("ask") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) {
        val parentViewModel = koinViewModel<CompanyViewModel>()
        val state = parentViewModel.selectedCompany.collectAsState()

        val haptics = LocalHapticFeedback.current
        val toastState = rememberGiToastState()
        val practiceTrading = koinInject<PracticeTrading>()
        LaunchedEffect(practiceTrading) {
            practiceTrading.results.collect { result ->
                launch {
                    toastState.show(
                        message = result.text,
                        icon = if (result.isQueued) GiIcons.clock else GiIcons.checkCircle
                    )
                }
            }
        }
        LaunchedEffect(Unit) {
            parentViewModel.companyDetailAction.collect { action ->
                when (action) {
                    CompanyDetailAction.OnGoBack -> {
                        navController.navigateUp()
                    }

                    is CompanyDetailAction.OnNavigateToWebView -> {
                        platformActions.openUrl(action.url)
                    }

                    is CompanyDetailAction.OnCopy -> {
                        platformActions.copyToClipboard("", action.text)
                        launch {
                            toastState.show(
                                message = getString(Res.string.answer_copied),
                                icon = GiIcons.checkCircle
                            )
                        }
                    }

                    is CompanyDetailAction.OnShareText -> {
                        platformActions.shareText(action.text)
                    }

                    is CompanyDetailAction.OnOpenCompany -> {
                        navController.navigate(Screen.CompanyDetailScreen.createRoute(action.ticker))
                    }

                    CompanyDetailAction.OnOpenPracticePortfolio -> {
                        if (!navController.popBackStack(Screen.WatchlistTabScreen.route, inclusive = false)) {
                            navController.navigateToTabRoot(Screen.WatchlistTabScreen.route, Screen.HomeTabScreen.route)
                        }
                    }

                    CompanyDetailAction.OnGoToLogin -> {
                        navController.navigateClearingBackStack(AuthenticationRoutes.LOGIN)
                    }

                    is CompanyDetailAction.ShowToast -> {
                        launch { toastState.show(message = action.message) }
                    }

                    is CompanyDetailAction.OnShare -> {
                        val message = getString(Res.string.share_brief_text, action.name, action.ticker, action.id)
                        platformActions.shareText(message)
                    }

                    CompanyDetailAction.WatchlistAdded -> {
                        haptics.performHapticFeedback(GiHaptics.Confirm)
                        val message = getString(Res.string.added_to_watchlist_success)
                        val view = getString(Res.string.view)
                        launch {
                            val result = toastState.show(message = message, icon = GiIcons.check, actionText = view)
                            if (result == GiToastResult.ActionPerformed) {
                                navController.navigateToTab(Screen.WatchlistTabScreen.route, Screen.HomeTabScreen.route)
                            }
                        }
                    }

                    CompanyDetailAction.WatchlistAddFailed -> {
                        haptics.performHapticFeedback(GiHaptics.Reject)
                        launch { toastState.show(message = getString(Res.string.added_to_watchlist_error)) }
                    }

                    is CompanyDetailAction.WatchlistRemoved -> {
                        launch {
                            toastState.show(message = getString(Res.string.removed_from_watchlist, action.ticker))
                        }
                    }

                    is CompanyDetailAction.WatchlistRemoveFailed -> {
                        haptics.performHapticFeedback(GiHaptics.Reject)
                        launch {
                            toastState.show(
                                message = getString(Res.string.failed_to_remove_from_watchlist, action.ticker)
                            )
                        }
                    }
                }
            }
        }

        CompanyDetailScreen(
            modifier = Modifier,
            state = state.value,
            onEvent = parentViewModel::handleCompanyDetailEvent,
            onAction = parentViewModel::processCompanyDetailAction,
            toastState = toastState
        )
        AlertsQuestion(
            state = parentViewModel.alertsQuestion.collectAsState().value,
            onEvent = parentViewModel::onAlertsQuestionEvent
        )
    }

    composable(
        route = Screen.WebViewScreen.route,
        arguments = listOf(navArgument("url") { type = NavType.StringType })
    ) { navBackStackEntry ->
        val data = navBackStackEntry.savedStateHandle.get<String>("url") ?: ""
        WebViewScreen(url = data, onGoBack = {
            navController.navigateUp()
        })
    }
}
