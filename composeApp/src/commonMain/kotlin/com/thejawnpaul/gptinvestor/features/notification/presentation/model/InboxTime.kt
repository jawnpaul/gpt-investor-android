package com.thejawnpaul.gptinvestor.features.notification.presentation.model

import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime

private val DAY_NAMES = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
private val MONTH_NAMES = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

sealed interface InboxTime {
    data object Now : InboxTime
    data class Minutes(val value: Int) : InboxTime
    data class Hours(val value: Int) : InboxTime
    data object Yesterday : InboxTime
    data class Date(val label: String) : InboxTime
}

internal fun inboxTimeOf(sentAt: Instant?, now: Instant, timeZone: TimeZone): InboxTime? {
    sentAt ?: return null
    val seconds = (now - sentAt).inWholeSeconds.coerceAtLeast(0)
    val sent = sentAt.toLocalDateTime(timeZone).date
    val days = sent.daysUntil(now.toLocalDateTime(timeZone).date)
    return when {
        seconds < 60 -> InboxTime.Now
        seconds < 3_600 -> InboxTime.Minutes((seconds / 60).toInt())
        days == 0 -> InboxTime.Hours((seconds / 3_600).toInt())
        days == 1 -> InboxTime.Yesterday
        days < 7 -> InboxTime.Date(DAY_NAMES[sent.dayOfWeek.ordinal])
        else -> InboxTime.Date("${sent.day} ${MONTH_NAMES[sent.month.ordinal]}")
    }
}
