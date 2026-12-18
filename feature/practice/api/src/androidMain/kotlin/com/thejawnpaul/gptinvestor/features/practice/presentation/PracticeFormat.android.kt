package com.thejawnpaul.gptinvestor.features.practice.presentation

import android.text.format.DateFormat.getBestDateTimePattern
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.time.Instant

internal actual fun formatClock(at: Instant): String =
    DateFormat.getTimeInstance(DateFormat.SHORT, Locale.getDefault()).format(Date(at.toEpochMilliseconds()))

internal actual fun formatWeekday(at: Instant): String =
    SimpleDateFormat("EEEE", Locale.getDefault()).format(Date(at.toEpochMilliseconds()))

actual fun formatDayMonth(at: Instant): String = formatSkeleton(at, "dMMM")

actual fun formatMonth(at: Instant, withYear: Boolean): String =
    formatSkeleton(at, if (withYear) "LLLLyyyy" else "LLLL")

private fun formatSkeleton(at: Instant, skeleton: String): String {
    val locale = Locale.getDefault()
    return SimpleDateFormat(getBestDateTimePattern(locale, skeleton), locale).format(Date(at.toEpochMilliseconds()))
}
