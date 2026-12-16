package com.thejawnpaul.gptinvestor.features.notification.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.features.notification.domain.model.InboxMessage
import com.thejawnpaul.gptinvestor.features.notification.domain.repository.IInboxRepository
import com.thejawnpaul.gptinvestor.features.notification.domain.usecases.DeleteInboxMessageUseCase
import com.thejawnpaul.gptinvestor.features.notification.domain.usecases.MarkInboxMessageReadUseCase
import com.thejawnpaul.gptinvestor.features.notification.domain.usecases.RefreshInboxUseCase
import com.thejawnpaul.gptinvestor.features.notification.presentation.state.InboxMessageUiState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided

@KoinViewModel
internal class InboxMessageViewModel(
    savedStateHandle: SavedStateHandle,
    private val inboxRepository: IInboxRepository,
    private val refreshInbox: RefreshInboxUseCase,
    private val markInboxMessageRead: MarkInboxMessageReadUseCase,
    private val deleteInboxMessage: DeleteInboxMessageUseCase,
    @Provided private val analyticsLogger: AnalyticsLogger
) : ViewModel() {

    private val messageId: String = checkNotNull(savedStateHandle["messageId"])

    private val loadState = MutableStateFlow(LoadState(isLoading = true))
    private var shownMessage: InboxMessage? = null

    val uiState = combine(loadState, inboxRepository.inbox) { load, inbox ->
        val message = inbox?.messages?.firstOrNull { it.id == messageId } ?: shownMessage
        shownMessage = message
        InboxMessageUiState(
            message = message,
            isLoading = message == null && load.isLoading,
            hasError = message == null && load.hasError
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = InboxMessageUiState(isLoading = true)
    )

    private val _actions = MutableSharedFlow<InboxMessageAction>()
    val actions = _actions.asSharedFlow()

    init {
        viewModelScope.launch {
            val isCached = inboxRepository.inbox.first()?.messages?.any { it.id == messageId } == true
            if (isCached) {
                loadState.value = LoadState()
                markInboxMessageRead(messageId)
            } else {
                load()
            }
        }
    }

    fun onEvent(event: InboxMessageEvent) {
        when (event) {
            InboxMessageEvent.Retry -> load()

            InboxMessageEvent.GoBack -> emit(InboxMessageAction.GoBack)

            InboxMessageEvent.Delete -> {
                val message = shownMessage ?: return
                analyticsLogger.logEvent("inbox-message-deleted", message.analyticsParams())
                inboxRepository.hide(message.id)
                deleteInboxMessage(message.id)
                emit(InboxMessageAction.GoBack)
            }

            InboxMessageEvent.FollowLink -> {
                val message = shownMessage ?: return
                val link = message.deepLink ?: return
                analyticsLogger.logEvent("inbox-cta-tapped", message.analyticsParams())
                emit(InboxMessageAction.FollowLink(link))
            }
        }
    }

    private fun load() {
        loadState.value = LoadState(isLoading = true)
        refreshInbox(Unit) { result ->
            loadState.value = LoadState(hasError = result is Either.Left)
            if (result is Either.Right) markInboxMessageRead(messageId)
        }
    }

    private fun emit(action: InboxMessageAction) {
        viewModelScope.launch { _actions.emit(action) }
    }

    private data class LoadState(val isLoading: Boolean = false, val hasError: Boolean = false)
}

internal sealed interface InboxMessageEvent {
    data object Retry : InboxMessageEvent
    data object GoBack : InboxMessageEvent
    data object Delete : InboxMessageEvent
    data object FollowLink : InboxMessageEvent
}

internal sealed interface InboxMessageAction {
    data object GoBack : InboxMessageAction
    data class FollowLink(val deepLink: String) : InboxMessageAction
}
