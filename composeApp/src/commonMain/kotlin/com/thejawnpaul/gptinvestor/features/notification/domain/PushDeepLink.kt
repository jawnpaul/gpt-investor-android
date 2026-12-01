package com.thejawnpaul.gptinvestor.features.notification.domain

fun pushDeepLink(inboxMessageId: String?, deepLink: String?): String? = when {
    !inboxMessageId.isNullOrBlank() -> "app://gpt-investor/inbox_message_screen/$inboxMessageId"
    !deepLink.isNullOrBlank() -> deepLink
    else -> null
}
