package com.thejawnpaul.gptinvestor.features.notification

object NotificationRoutes {
    const val INBOX = "inbox_screen"
    const val INBOX_MESSAGE = "inbox_message_screen/{messageId}"

    fun inboxMessage(messageId: String) = "inbox_message_screen/$messageId"
}
