package com.thejawnpaul.gptinvestor.features.notification.presentation.model

import kotlin.time.Instant
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime

internal sealed interface InboxTime {
    data object Now : InboxTime
    data class Minutes(val value: Int) : InboxTime
    data class Hours(val value: Int) : InboxTime
    data object Yesterday : InboxTime
    data class Weekday(val day: DayOfWeek) : InboxTime
    data class Date(val day: Int, val month: Month) : InboxTime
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
        days < 7 -> InboxTime.Weekday(sent.dayOfWeek)
        else -> InboxTime.Date(sent.day, sent.month)
    }
}
