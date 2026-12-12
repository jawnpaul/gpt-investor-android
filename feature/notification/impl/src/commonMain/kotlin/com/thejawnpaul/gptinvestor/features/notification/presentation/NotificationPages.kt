package com.thejawnpaul.gptinvestor.features.notification.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.thejawnpaul.gptinvestor.core.navigation.Navigator
import com.thejawnpaul.gptinvestor.core.navigation.Page
import com.thejawnpaul.gptinvestor.core.navigation.PageProvider
import com.thejawnpaul.gptinvestor.features.notification.NotificationRoutes
import com.thejawnpaul.gptinvestor.features.notification.presentation.ui.InboxMessageScreen
import com.thejawnpaul.gptinvestor.features.notification.presentation.ui.InboxScreen
import com.thejawnpaul.gptinvestor.features.notification.presentation.viewmodel.InboxAction
import com.thejawnpaul.gptinvestor.features.notification.presentation.viewmodel.InboxEvent
import com.thejawnpaul.gptinvestor.features.notification.presentation.viewmodel.InboxMessageAction
import com.thejawnpaul.gptinvestor.features.notification.presentation.viewmodel.InboxMessageViewModel
import com.thejawnpaul.gptinvestor.features.notification.presentation.viewmodel.InboxViewModel
import com.thejawnpaul.gptinvestor.notification.Res
import com.thejawnpaul.gptinvestor.notification.inbox_delete_failed
import com.thejawnpaul.gptinvestor.notification.inbox_deleted
import com.thejawnpaul.gptinvestor.theme.Res as GiRes
import com.thejawnpaul.gptinvestor.theme.components.GiHaptics
import com.thejawnpaul.gptinvestor.theme.components.GiIcons
import com.thejawnpaul.gptinvestor.theme.components.GiToastResult
import com.thejawnpaul.gptinvestor.theme.components.rememberGiToastState
import com.thejawnpaul.gptinvestor.theme.undo
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.Single

@Single(binds = [PageProvider::class])
internal class NotificationPages : PageProvider {
    override val pages = listOf(
        Page(route = NotificationRoutes.INBOX) { InboxPage(navigator) },
        Page(
            route = NotificationRoutes.INBOX_MESSAGE,
            arguments = listOf(navArgument("messageId") { type = NavType.StringType })
        ) { InboxMessagePage(navigator) }
    )
}

@Composable
private fun InboxPage(navigator: Navigator) {
    val viewModel = koinViewModel<InboxViewModel>()
    val state by viewModel.uiState.collectAsState()
    val toastState = rememberGiToastState()
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(Unit) {
        viewModel.actions.onEach { action ->
            when (action) {
                InboxAction.GoBack -> navigator.popBackStack()

                is InboxAction.OpenMessage -> navigator.navigate(NotificationRoutes.inboxMessage(action.id))

                is InboxAction.ShowDeleted -> launch {
                    haptics.performHapticFeedback(GiHaptics.Confirm)
                    var undone = false
                    try {
                        undone = toastState.show(
                            message = getString(Res.string.inbox_deleted),
                            icon = GiIcons.trash,
                            actionText = getString(GiRes.string.undo)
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

@Composable
private fun InboxMessagePage(navigator: Navigator) {
    val viewModel = koinViewModel<InboxMessageViewModel>()
    val state by viewModel.uiState.collectAsState()
    LaunchedEffect(Unit) {
        viewModel.actions.onEach { action ->
            when (action) {
                InboxMessageAction.GoBack -> {
                    if (!navigator.popBackStack()) navigator.navigate(NotificationRoutes.INBOX)
                }

                is InboxMessageAction.FollowLink -> navigator.openLink(action.deepLink)
            }
        }.launchIn(this)
    }
    InboxMessageScreen(state = state, onEvent = viewModel::onEvent, modifier = Modifier)
}
