package com.thejawnpaul.gptinvestor.features.settings.presentation.state

data class SettingsView(
    val deleteAccount: String? = null,
    val isPremium: Boolean = false,
    val digestDeliveryHour: Int? = null,
    val digestDeliveryHourLabel: String? = null,
    val isDigestDeliveryHourDefault: Boolean = false,
    val showDeleteDialog: Boolean = false,
    val showTimePicker: Boolean = false,
    val messages: Map<MessageSetting, MessageSwitch> = MessageSetting.entries.associateWith { MessageSwitch() },
    val messagesLoadFailed: Boolean = false
) {
    val messageSaveFailed: Boolean get() = messages.values.any { it.saveFailed }
}

data class MessageSwitch(val checked: Boolean = false, val enabled: Boolean = false, val saveFailed: Boolean = false)

enum class MessageSetting(val analyticsName: String) {
    PUSH_NEWS("notif_push_marketing"),
    PUSH_REMINDERS("notif_push_reminder"),
    EMAIL_NEWS("notif_email_marketing"),
    EMAIL_REMINDERS("notif_email_reminder")
}
