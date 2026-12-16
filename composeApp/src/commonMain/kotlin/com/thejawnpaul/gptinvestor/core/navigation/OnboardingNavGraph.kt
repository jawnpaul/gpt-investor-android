package com.thejawnpaul.gptinvestor.core.navigation

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.thejawnpaul.gptinvestor.features.authentication.AuthenticationRoutes
import com.thejawnpaul.gptinvestor.features.onboarding.presentation.OnboardingScreen
import com.thejawnpaul.gptinvestor.features.onboarding.presentation.viewmodel.OnboardingAction
import com.thejawnpaul.gptinvestor.features.onboarding.presentation.viewmodel.OnboardingViewModel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import org.koin.compose.viewmodel.koinViewModel

fun NavGraphBuilder.onboardingNavGraph(navController: NavHostController) {
    composable(Screen.OnboardingScreen.route) {
        val viewModel = koinViewModel<OnboardingViewModel>()
        val state = viewModel.uiState.collectAsState()
        val scope = rememberCoroutineScope()
        LaunchedEffect(Unit) {
            viewModel.actions.onEach { action ->
                when (action) {
                    OnboardingAction.NavigateToHome -> {
                        navController.navigateClearingBackStack(Screen.HomeTabScreen.route)
                    }

                    OnboardingAction.NavigateToSignUp -> {
                        navController.navigateClearingBackStack(AuthenticationRoutes.SIGN_UP)
                    }
                }
            }.launchIn(scope)
        }
        OnboardingScreen(
            state = state.value,
            searchResults = viewModel.searchResults,
            onSkip = viewModel::onSkip,
            onSelectStock = viewModel::onStockSelected,
            onSearchQueryChange = viewModel::onSearchQueryChanged,
            onBackToStockSelection = viewModel::onBackToStockSelection,
            onRetryBrief = viewModel::onRetryBrief,
            onFinish = viewModel::onFinish
        )
    }
}
