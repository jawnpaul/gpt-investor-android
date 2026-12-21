package com.thejawnpaul.gptinvestor.features.practice.presentation

import android.icu.text.MessageFormat
import android.text.format.DateFormat.getBestDateTimePattern
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.time.Instant

internal actual fun formatClock(at: Instant): String = DateFormat.getTimeInstance(
    DateFormat.SHORT,
    Locale.getDefault()
).format(Date(at.toEpochMilliseconds())).keepTogether()

internal actual fun formatWeekday(at: Instant): String =
    SimpleDateFormat("EEEE", Locale.getDefault()).format(Date(at.toEpochMilliseconds()))

actual fun formatDayMonth(at: Instant): String = formatSkeleton(at, "dMMM")

actual fun formatMonth(at: Instant, withYear: Boolean): String =
    formatSkeleton(at, if (withYear) "LLLLyyyy" else "LLLL")

actual fun formatOrdinal(number: Int): String =
    MessageFormat("{0,ordinal}", Locale.getDefault()).format(arrayOf<Any>(number))

actual fun countryName(code: String): String? = Locale("", code).getDisplayCountry(Locale.getDefault())
    .takeIf { it.isNotBlank() && !it.equals(code, ignoreCase = true) }

private fun formatSkeleton(at: Instant, skeleton: String): String {
    val locale = Locale.getDefault()
    return SimpleDateFormat(getBestDateTimePattern(locale, skeleton), locale).format(Date(at.toEpochMilliseconds()))
}
