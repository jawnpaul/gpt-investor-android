package com.thejawnpaul.gptinvestor.core.navigation

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.thejawnpaul.gptinvestor.Res
import com.thejawnpaul.gptinvestor.core.platform.PlatformActions
import com.thejawnpaul.gptinvestor.features.notification.presentation.ui.InboxMessageScreen
import com.thejawnpaul.gptinvestor.features.notification.presentation.ui.InboxScreen
import com.thejawnpaul.gptinvestor.features.notification.presentation.viewmodel.InboxAction
import com.thejawnpaul.gptinvestor.features.notification.presentation.viewmodel.InboxEvent
import com.thejawnpaul.gptinvestor.features.notification.presentation.viewmodel.InboxMessageAction
import com.thejawnpaul.gptinvestor.features.notification.presentation.viewmodel.InboxMessageViewModel
import com.thejawnpaul.gptinvestor.features.notification.presentation.viewmodel.InboxViewModel
import com.thejawnpaul.gptinvestor.getNavigationRouteFromDeepLink
import com.thejawnpaul.gptinvestor.inbox_delete_failed
import com.thejawnpaul.gptinvestor.inbox_deleted
import com.thejawnpaul.gptinvestor.theme.components.GiHaptics
import com.thejawnpaul.gptinvestor.theme.components.GiIcons
import com.thejawnpaul.gptinvestor.theme.components.GiToastResult
import com.thejawnpaul.gptinvestor.theme.components.rememberGiToastState
import com.thejawnpaul.gptinvestor.undo
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.koin.compose.viewmodel.koinViewModel

fun NavGraphBuilder.notificationNavGraph(navController: NavHostController, platformActions: PlatformActions) {
    composable(route = Screen.InboxScreen.route) {
        val viewModel = koinViewModel<InboxViewModel>()
        val state by viewModel.uiState.collectAsState()
        val toastState = rememberGiToastState()
        val haptics = LocalHapticFeedback.current
        LaunchedEffect(Unit) {
            viewModel.actions.onEach { action ->
                when (action) {
                    InboxAction.GoBack -> navController.popBackStack()

                    is InboxAction.OpenMessage -> navController.navigate(
                        Screen.InboxMessageScreen.createRoute(action.id)
                    )

                    is InboxAction.ShowDeleted -> launch {
                        haptics.performHapticFeedback(GiHaptics.Confirm)
                        var undone = false
                        try {
                            undone = toastState.show(
                                message = getString(Res.string.inbox_deleted),
                                icon = GiIcons.trash,
                                actionText = getString(Res.string.undo)
                            ) == GiToastResult.ActionPerformed
                        } finally {
                            viewModel.onEvent(
                                if (undone) InboxEvent.UndoDelete(action.id) else InboxEvent.ConfirmDelete(action.id)
                            )
                        }
                    }

                    InboxAction.ShowDeleteFailed -> launch {
                        haptics.performHapticFeedback(GiHaptics.Reject)
                        toastState.show(message = getString(Res.string.inbox_delete_failed))
                    }
                }
            }.launchIn(this)
        }
        InboxScreen(state = state, onEvent = viewModel::onEvent, toastState = toastState, modifier = Modifier)
    }

    composable(
        route = Screen.InboxMessageScreen.route,
        arguments = listOf(navArgument("messageId") { type = NavType.StringType })
    ) {
        val viewModel = koinViewModel<InboxMessageViewModel>()
        val state by viewModel.uiState.collectAsState()
        LaunchedEffect(Unit) {
            viewModel.actions.onEach { action ->
                when (action) {
                    InboxMessageAction.GoBack -> {
                        if (!navController.popBackStack()) navController.navigate(Screen.InboxScreen.route)
                    }

                    is InboxMessageAction.FollowLink -> if (action.deepLink.startsWith("http")) {
                        platformActions.openUrl(action.deepLink)
                    } else {
                        val route = getNavigationRouteFromDeepLink(action.deepLink, isGuest = false)
                        if (isBottomTabRoute(route)) {
                            navController.navigateToTab(route, Screen.HomeTabScreen.route)
                        } else {
                            navController.navigate(route)
                        }
                    }
                }
            }.launchIn(this)
        }
        InboxMessageScreen(state = state, onEvent = viewModel::onEvent, modifier = Modifier)
    }
}
