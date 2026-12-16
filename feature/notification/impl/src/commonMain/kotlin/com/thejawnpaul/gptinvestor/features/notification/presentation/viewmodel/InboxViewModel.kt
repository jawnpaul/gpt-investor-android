package com.thejawnpaul.gptinvestor.features.notification.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.features.notification.domain.model.InboxMessage
import com.thejawnpaul.gptinvestor.features.notification.domain.repository.IInboxRepository
import com.thejawnpaul.gptinvestor.features.notification.domain.usecases.DeleteInboxMessageUseCase
import com.thejawnpaul.gptinvestor.features.notification.domain.usecases.LoadMoreInboxUseCase
import com.thejawnpaul.gptinvestor.features.notification.domain.usecases.MarkAllInboxReadUseCase
import com.thejawnpaul.gptinvestor.features.notification.domain.usecases.RefreshInboxUseCase
import com.thejawnpaul.gptinvestor.features.notification.presentation.state.InboxUiState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided

@KoinViewModel
internal class InboxViewModel(
    private val inboxRepository: IInboxRepository,
    private val refreshInbox: RefreshInboxUseCase,
    private val loadMoreInbox: LoadMoreInboxUseCase,
    private val markAllInboxRead: MarkAllInboxReadUseCase,
    private val deleteInboxMessage: DeleteInboxMessageUseCase,
    @Provided private val analyticsLogger: AnalyticsLogger
) : ViewModel() {

    private val loadState = MutableStateFlow(LoadState(isLoading = true))
    private val pendingDeletes = mutableSetOf<String>()

    val uiState = combine(loadState, inboxRepository.inbox) { load, inbox ->
        val messages = inbox?.messages.orEmpty()
        InboxUiState(
            isLoading = inbox == null && load.isLoading,
            hasError = inbox == null && load.hasError,
            newMessages = messages.filterNot { it.isRead },
            earlierMessages = messages.filter { it.isRead },
            unreadCount = inbox?.unreadCount ?: 0,
            hasMore = inbox?.hasMore == true && !load.loadMoreFailed,
            loadMoreKey = load.loadMoreCount
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = InboxUiState(isLoading = true)
    )

    private val _actions = MutableSharedFlow<InboxAction>()
    val actions = _actions.asSharedFlow()

    init {
        inboxRepository.deleteFailures.onEach { _actions.emit(InboxAction.ShowDeleteFailed) }.launchIn(viewModelScope)
        analyticsLogger.logEvent("inbox-opened", emptyMap())
        load()
    }

    fun onEvent(event: InboxEvent) {
        when (event) {
            InboxEvent.Retry -> load()

            InboxEvent.LoadMore -> {
                if (loadState.value.isLoadingMore) return
                loadState.update { it.copy(isLoadingMore = true) }
                loadMoreInbox(Unit) { result ->
                    loadState.update {
                        it.copy(
                            isLoadingMore = false,
                            loadMoreFailed = result is Either.Left,
                            loadMoreCount = it.loadMoreCount + 1
                        )
                    }
                }
            }

            InboxEvent.GoBack -> emit(InboxAction.GoBack)

            InboxEvent.MarkAllRead -> {
                analyticsLogger.logEvent("inbox-mark-all-read", emptyMap())
                markAllInboxRead(Unit)
            }

            is InboxEvent.OpenMessage -> {
                analyticsLogger.logEvent("inbox-message-opened", event.message.analyticsParams())
                emit(InboxAction.OpenMessage(event.message.id))
            }

            is InboxEvent.Delete -> {
                analyticsLogger.logEvent("inbox-message-deleted", event.message.analyticsParams())
                inboxRepository.hide(event.message.id)
                pendingDeletes += event.message.id
                emit(InboxAction.ShowDeleted(event.message.id))
            }

            is InboxEvent.UndoDelete -> {
                if (pendingDeletes.remove(event.id)) inboxRepository.unhide(event.id)
            }

            is InboxEvent.ConfirmDelete -> {
                if (pendingDeletes.remove(event.id)) {
                    deleteInboxMessage(event.id)
                }
            }
        }
    }

    override fun onCleared() {
        pendingDeletes.forEach { deleteInboxMessage(it) }
        pendingDeletes.clear()
        super.onCleared()
    }

    private fun load() {
        loadState.value = LoadState(isLoading = true)
        refreshInbox(Unit) { result ->
            loadState.update { it.copy(isLoading = false, hasError = result is Either.Left, loadMoreFailed = false) }
        }
    }

    private fun emit(action: InboxAction) {
        viewModelScope.launch { _actions.emit(action) }
    }

    private data class LoadState(
        val isLoading: Boolean = false,
        val hasError: Boolean = false,
        val isLoadingMore: Boolean = false,
        val loadMoreFailed: Boolean = false,
        val loadMoreCount: Int = 0
    )
}

internal fun InboxMessage.analyticsParams(): Map<String, Any> =
    mapOf("inbox_message_id" to id, "kind" to kind.name.lowercase())

internal sealed interface InboxEvent {
    data object Retry : InboxEvent
    data object LoadMore : InboxEvent
    data object GoBack : InboxEvent
    data object MarkAllRead : InboxEvent
    data class OpenMessage(val message: InboxMessage) : InboxEvent
    data class Delete(val message: InboxMessage) : InboxEvent
    data class UndoDelete(val id: String) : InboxEvent
    data class ConfirmDelete(val id: String) : InboxEvent
}

internal sealed interface InboxAction {
    data object GoBack : InboxAction
    data class OpenMessage(val id: String) : InboxAction
    data class ShowDeleted(val id: String) : InboxAction
    data object ShowDeleteFailed : InboxAction
}
