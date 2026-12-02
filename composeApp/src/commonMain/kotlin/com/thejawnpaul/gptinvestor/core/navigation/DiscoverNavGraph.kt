package com.thejawnpaul.gptinvestor.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.paging.compose.collectAsLazyPagingItems
import com.thejawnpaul.gptinvestor.features.breakdown.presentation.ui.BreakdownScreen
import com.thejawnpaul.gptinvestor.features.breakdown.presentation.viewmodel.BreakdownAction
import com.thejawnpaul.gptinvestor.features.breakdown.presentation.viewmodel.BreakdownViewModel
import com.thejawnpaul.gptinvestor.features.discover.DiscoverScreen
import com.thejawnpaul.gptinvestor.features.discover.DiscoverViewModel
import com.thejawnpaul.gptinvestor.features.discover.DiscoveryAction
import com.thejawnpaul.gptinvestor.features.discover.DiscoveryEvent
import com.thejawnpaul.gptinvestor.features.discover.DiscoveryScreenState
import com.thejawnpaul.gptinvestor.features.news.presentation.NewsFeedEvent
import com.thejawnpaul.gptinvestor.features.news.presentation.NewsFeedViewModel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import org.koin.compose.viewmodel.koinViewModel

fun NavGraphBuilder.discoverNavGraph(navController: NavHostController) {
    composable(route = Screen.BreakdownScreen.route) {
        BreakdownDestination(navController)
    }

    composable(route = Screen.DiscoverTabScreen.route) {
        val viewModel = koinViewModel<DiscoverViewModel>()
        val state = viewModel.discoveryScreenState.collectAsState()
        val scope = rememberCoroutineScope()
        LaunchedEffect(Unit) {
            viewModel.actions.onEach { action ->
                when (action) {
                    is DiscoveryAction.OnNavigateToCompanyDetail -> {
                        navController.navigate(Screen.CompanyDetailScreen.createRoute(action.ticker))
                    }

                    DiscoveryAction.OnGoBack -> {
                        navController.navigateUp()
                    }

                    is DiscoveryAction.OnGoToPickDetail -> {
                        navController.navigate(
                            route = Screen.TopPickDetailScreen.createRoute(topPickId = action.id)
                        )
                    }

                    DiscoveryAction.OnGoToLogin -> {
                        navController.navigateClearingBackStack(Screen.LoginScreen.route)
                    }

                    DiscoveryAction.OnGoToSearch -> {
                        navController.navigate(route = Screen.SearchScreen.route)
                    }

                    is DiscoveryAction.OnGoToTidbitDetail -> {
                        navController.navigate(route = Screen.TidbitDetailScreen.createRoute(tidbitId = action.id))
                    }

                    DiscoveryAction.OnGoToBrowse -> {
                        navController.navigate(Screen.BrowseStocksScreen.createRoute())
                    }

                    DiscoveryAction.OnGoToAllTopPicks -> {
                        navController.navigate(Screen.AllTopPicksScreen.route)
                    }

                    DiscoveryAction.OnGoToBreakdown -> {
                        navController.navigate(Screen.BreakdownScreen.route)
                    }
                }
            }.launchIn(scope)
        }

        DiscoverTabsDestination(
            navController = navController,
            isGuest = false,
            picksState = state.value,
            onPicksEvent = viewModel::handleEvent
        )
    }
}

@Composable
private fun BreakdownDestination(navController: NavHostController) {
    val viewModel = koinViewModel<BreakdownViewModel>()
    val state by viewModel.state.collectAsState()
    LaunchedEffect(Unit) {
        viewModel.actions.collect { action ->
            when (action) {
                BreakdownAction.GoBack -> navController.navigateUp()
                BreakdownAction.GoToLogin -> navController.navigateClearingBackStack(Screen.LoginScreen.route)
            }
        }
    }
    BreakdownScreen(state = state, onEvent = viewModel::handleEvent)
}

@Composable
internal fun DiscoverTabsDestination(
    navController: NavHostController,
    isGuest: Boolean,
    picksState: DiscoveryScreenState,
    onPicksEvent: (DiscoveryEvent) -> Unit
) {
    val newsViewModel = koinViewModel<NewsFeedViewModel>()
    val newsState by newsViewModel.state.collectAsState()
    val stories = newsViewModel.stories.collectAsLazyPagingItems()

    LaunchedEffect(Unit) {
        newsViewModel.actions.collect { handleNewsFeedAction(it, navController, isGuest) }
    }
    LaunchedEffect(newsState.latestPublishedAt) { newsViewModel.handleEvent(NewsFeedEvent.MarkSeen) }

    DiscoverScreen(
        isGuestSession = isGuest,
        picksState = picksState,
        onPicksEvent = onPicksEvent,
        newsState = newsState,
        stories = stories,
        onNewsEvent = newsViewModel::handleEvent,
        onSeeAllNews = { navController.navigate(Screen.NewsFeedScreen.createRoute(isGuest)) }
    )
}
