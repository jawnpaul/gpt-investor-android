package com.thejawnpaul.gptinvestor.features.notification.data.remote

import com.thejawnpaul.gptinvestor.features.notification.domain.model.InboxKind
import com.thejawnpaul.gptinvestor.features.notification.domain.model.InboxMessage
import kotlin.time.Instant
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class InboxResponse(
    @SerialName("page") val page: Int = 1,
    @SerialName("page_size") val pageSize: Int = 0,
    @SerialName("unread_count") val unreadCount: Int = 0,
    @SerialName("items") val items: List<InboxMessageRemote> = emptyList()
)

@Serializable
internal data class InboxMessageRemote(
    @SerialName("id") val id: String,
    @SerialName("title") val title: String,
    @SerialName("body") val body: String,
    @SerialName("category") val category: String = "message",
    @SerialName("image_url") val imageUrl: String? = null,
    @SerialName("deep_link") val deepLink: String? = null,
    @SerialName("action_label") val actionLabel: String? = null,
    @SerialName("trend") val trend: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("is_read") val isRead: Boolean = false
)

@Serializable
internal data class InboxAckResponse(@SerialName("message") val message: String? = null)

@Serializable
internal data class InboxReadAllResponse(@SerialName("marked") val marked: Int = 0)

internal fun InboxMessageRemote.toDomain(): InboxMessage {
    val link = deepLink?.takeIf(String::isNotBlank)
    return InboxMessage(
        id = id,
        title = title,
        body = body,
        kind = when (category) {
            "update" -> InboxKind.Update
            "alert" -> InboxKind.Alert
            else -> InboxKind.Message
        },
        deepLink = link,
        actionLabel = actionLabel?.takeIf { link != null && it.isNotBlank() },
        imageUrl = imageUrl?.takeIf { it.startsWith("https://") },
        isDown = trend == "down",
        createdAt = createdAt?.let { runCatching { Instant.parse(it) }.getOrNull() },
        isRead = isRead
    )
}
