package com.thejawnpaul.gptinvestor.features.notification.presentation.state

import com.thejawnpaul.gptinvestor.features.notification.domain.model.InboxMessage

internal data class InboxUiState(
    val isLoading: Boolean = false,
    val hasError: Boolean = false,
    val newMessages: List<InboxMessage> = emptyList(),
    val earlierMessages: List<InboxMessage> = emptyList(),
    val unreadCount: Int = 0,
    val hasMore: Boolean = false,
    val loadMoreKey: Int = 0
) {
    val isEmpty: Boolean get() = newMessages.isEmpty() && earlierMessages.isEmpty()
    val canMarkAllRead: Boolean get() = unreadCount > 0
}

internal data class InboxMessageUiState(
    val message: InboxMessage? = null,
    val isLoading: Boolean = false,
    val hasError: Boolean = false
)
