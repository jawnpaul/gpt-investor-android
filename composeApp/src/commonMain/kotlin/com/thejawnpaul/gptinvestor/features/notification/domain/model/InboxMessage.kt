package com.thejawnpaul.gptinvestor.features.notification.domain.model

import kotlin.time.Instant

enum class InboxKind { Update, Alert, Message }

data class InboxMessage(
    val id: String,
    val title: String,
    val body: String,
    val kind: InboxKind,
    val deepLink: String?,
    val actionLabel: String?,
    val imageUrl: String?,
    val isDown: Boolean,
    val createdAt: Instant?,
    val isRead: Boolean
)

data class Inbox(val messages: List<InboxMessage>, val unreadCount: Int, val hasMore: Boolean)
