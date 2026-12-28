package com.thejawnpaul.gptinvestor.features.news.presentation

import com.thejawnpaul.gptinvestor.core.format.currentDateWords
import kotlin.time.Instant
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

private const val ISO_DATE_LENGTH = 10

private fun Long.local(timeZone: TimeZone): LocalDateTime = Instant.fromEpochSeconds(this).toLocalDateTime(timeZone)

internal fun newsClock(epochSeconds: Long, timeZone: TimeZone = TimeZone.currentSystemDefault()): String {
    val local = epochSeconds.local(timeZone)
    return "${local.hour.toString().padStart(2, '0')}:${local.minute.toString().padStart(2, '0')}"
}

internal fun newsWeekday(epochSeconds: Long, timeZone: TimeZone = TimeZone.currentSystemDefault()): String =
    currentDateWords().shortDays[epochSeconds.local(timeZone).dayOfWeek.ordinal]

internal fun newsDayMonth(isoDate: String): String {
    if (isoDate.length < ISO_DATE_LENGTH) return isoDate
    val month = isoDate.substring(5, 7).toIntOrNull()?.takeIf { it in 1..12 } ?: return isoDate
    val day = isoDate.substring(8, 10).toIntOrNull() ?: return isoDate
    return currentDateWords().dayMonth(day, month - 1)
}

internal fun newsDayMonth(epochSeconds: Long, timeZone: TimeZone = TimeZone.currentSystemDefault()): String {
    val local = epochSeconds.local(timeZone)
    return currentDateWords().dayMonth(local.day, local.month.ordinal)
}
