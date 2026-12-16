package com.thejawnpaul.gptinvestor.core.navigation

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.thejawnpaul.gptinvestor.Res
import com.thejawnpaul.gptinvestor.core.platform.NotificationPermissionController
import com.thejawnpaul.gptinvestor.core.platform.PlatformActions
import com.thejawnpaul.gptinvestor.core.utility.LegalUrls
import com.thejawnpaul.gptinvestor.features.authentication.AuthenticationRoutes
import com.thejawnpaul.gptinvestor.features.profile.presentation.ui.ProfileScreen
import com.thejawnpaul.gptinvestor.features.profile.presentation.viewmodel.ProfileAction
import com.thejawnpaul.gptinvestor.features.profile.presentation.viewmodel.ProfileEvent
import com.thejawnpaul.gptinvestor.features.profile.presentation.viewmodel.ProfileViewModel
import com.thejawnpaul.gptinvestor.notifications_turn_on_in_settings
import com.thejawnpaul.gptinvestor.settings
import com.thejawnpaul.gptinvestor.theme.components.GiIcons
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import org.jetbrains.compose.resources.getString
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

fun NavGraphBuilder.profileNavGraph(navController: NavHostController, platformActions: PlatformActions) {
    composable(Screen.ProfileTabScreen.route) {
        val viewModel: ProfileViewModel = koinViewModel()
        val state by viewModel.state.collectAsState()
        val scope = rememberCoroutineScope()

        LaunchedEffect(Unit) {
            viewModel.actions.onEach { action ->
                when (action) {
                    ProfileAction.NavigateToAppearance -> {
                    }
                    ProfileAction.NavigateToHistory -> {
                        navController.navigate(
                            route = Screen.HistoryTabScreen.route
                        )
                    }
                    ProfileAction.NavigateToWatchlist -> {
                        navController.navigateToTab(Screen.WatchlistTabScreen.route, Screen.HomeTabScreen.route)
                    }
                    ProfileAction.ShowNotificationSettingsHint -> {
                        platformActions.showMessage(
                            message = getString(Res.string.notifications_turn_on_in_settings),
                            icon = GiIcons.bell,
                            actionText = getString(Res.string.settings),
                            onAction = platformActions::openNotificationSettings
                        )
                    }
                    ProfileAction.NavigateToPrivacy -> {
                        platformActions.openUrl(LegalUrls.PRIVACY_POLICY)
                    }
                    ProfileAction.NavigateToSavedPicks -> {
                        navController.navigate(
                            route = Screen.SavedTopPicksScreen.route
                        )
                    }
                    ProfileAction.NavigateToSavedTidbits -> {
                        navController.navigate(
                            route = Screen.SavedTidbitScreen.route
                        )
                    }
                    ProfileAction.NavigateToUpgrade -> {
                    }

                    ProfileAction.NavigateToSettings -> {
                        navController.navigate(route = Screen.SettingsScreen.route)
                    }

                    ProfileAction.NavigateToSignUp -> {
                        navController.navigateClearingBackStack(AuthenticationRoutes.SIGN_UP)
                    }

                    ProfileAction.NavigateToLogin -> {
                        navController.navigateClearingBackStack(AuthenticationRoutes.LOGIN)
                    }

                    is ProfileAction.ShowToast -> {
                    }
                }
            }.launchIn(scope)
        }

        LifecycleStartEffect(viewModel) {
            viewModel.handleEvent(ProfileEvent.ScreenShown)
            onStopOrDispose { }
        }
        val notificationPermissionController: NotificationPermissionController = koinInject()
        notificationPermissionController.RequestPermissionIfNeeded(
            shouldRequest = state.requestNotificationPermission,
            onGrant = { viewModel.handleEvent(ProfileEvent.NotificationPermissionGranted) },
            onDeny = { viewModel.handleEvent(ProfileEvent.NotificationPermissionDenied) }
        )

        ProfileScreen(
            state = state,
            onEvent = viewModel::handleEvent
        )
    }
}
