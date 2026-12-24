package com.thejawnpaul.gptinvestor.features.history.presentation.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.thejawnpaul.gptinvestor.features.company.presentation.ui.GptInvestorBottomSheet
import com.thejawnpaul.gptinvestor.features.conversation.domain.model.StructuredConversation
import com.thejawnpaul.gptinvestor.features.conversation.presentation.ui.RateLimitBottomSheet
import com.thejawnpaul.gptinvestor.features.conversation.presentation.ui.StructuredConversationScreen
import com.thejawnpaul.gptinvestor.features.conversation.presentation.ui.conversationTitle
import com.thejawnpaul.gptinvestor.features.history.presentation.state.HistoryConversationView
import com.thejawnpaul.gptinvestor.features.history.presentation.viewmodel.HistoryDetailAction
import com.thejawnpaul.gptinvestor.features.history.presentation.viewmodel.HistoryDetailEvent
import com.thejawnpaul.gptinvestor.features.investor.presentation.ui.WaitlistBottomSheetContent
import com.thejawnpaul.gptinvestor.theme.components.GiToastState

@Composable
fun HistoryDetailScreen(
    state: HistoryConversationView,
    onEvent: (HistoryDetailEvent) -> Unit,
    onAction: (HistoryDetailAction) -> Unit,
    toastState: GiToastState,
    onUpgradeFromRateLimit: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        if (state.showRateLimitBottomSheet) {
            RateLimitBottomSheet(
                onDismiss = { onEvent(HistoryDetailEvent.ShowRateLimitBottomSheet(showBottomSheet = false)) },
                onUpgrade = onUpgradeFromRateLimit
            )
        }

        if (state.showWaitListBottomSheet) {
            GptInvestorBottomSheet(modifier = Modifier, onDismiss = {
                onEvent(HistoryDetailEvent.UpgradeModel(showBottomSheet = false))
            }) {
                WaitlistBottomSheetContent(
                    modifier = Modifier,
                    options = state.waitlistAvailableOptions,
                    selectedOptions = state.selectedWaitlistOptions,
                    onSelectOption = {
                        onEvent(HistoryDetailEvent.SelectWaitlistOption(it))
                    },
                    onJoinWaitList = {
                        onEvent(HistoryDetailEvent.JoinWaitlist)
                    },
                    onDismiss = {
                        onEvent(HistoryDetailEvent.UpgradeModel(showBottomSheet = false))
                    }
                )
            }
        }

        val structured = state.conversation as? StructuredConversation
        if (structured != null || state.pendingQuery != null) {
            StructuredConversationScreen(
                title = conversationTitle(structured, state.pendingQuery),
                messages = structured?.messageList.orEmpty(),
                pendingQuery = state.pendingQuery,
                isAnswering = state.loading,
                inputQuery = state.query,
                suggestions = structured?.suggestedPrompts.orEmpty(),
                showSignInBanner = state.showSignInBanner,
                canGiveFeedback = state.canGiveFeedback,
                onNavigateUp = { onAction(HistoryDetailAction.OnGoBack) },
                onOpenHistory = { onEvent(HistoryDetailEvent.GoToHistory) },
                onInputQueryChange = { onEvent(HistoryDetailEvent.UpdateInputQuery(it)) },
                onSendClick = { onEvent(HistoryDetailEvent.GetInputResponse) },
                onStopClick = { onEvent(HistoryDetailEvent.StopAnswering) },
                onSuggestionClick = { onEvent(HistoryDetailEvent.ClickSuggestedPrompt(it)) },
                onCopy = { onEvent(HistoryDetailEvent.CopyToClipboard(it)) },
                onShare = { onEvent(HistoryDetailEvent.ShareAnswer(it)) },
                onClickFeedback = { messageId, status, reason ->
                    onEvent(HistoryDetailEvent.SendFeedback(messageId, status, reason))
                },
                onRetry = { onEvent(HistoryDetailEvent.RetryAnswer(it)) },
                onOpenCompany = { onEvent(HistoryDetailEvent.OpenCompany(it)) },
                onSignInClick = { onEvent(HistoryDetailEvent.GoToLogin) },
                offlineAnswerIds = state.offlineAnswerIds,
                sectionCards = state.sectionCards,
                onSectionEvent = { onEvent(HistoryDetailEvent.SectionCards(it)) },
                toastState = toastState
            )
        }
    }
}
