package com.thejawnpaul.gptinvestor.features.practice.presentation

import com.thejawnpaul.gptinvestor.core.format.appLocale
import kotlin.time.Instant
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDateFormatterNoStyle
import platform.Foundation.NSDateFormatterShortStyle
import platform.Foundation.NSNumber
import platform.Foundation.NSNumberFormatter
import platform.Foundation.NSNumberFormatterOrdinalStyle
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.localizedStringForCountryCode

internal actual fun formatClock(at: Instant): String = NSDateFormatter().apply {
    locale = appLocale()
    dateStyle = NSDateFormatterNoStyle
    timeStyle = NSDateFormatterShortStyle
}.stringFromDate(at.toNSDate()).keepTogether()

internal actual fun formatWeekday(at: Instant): String = formatTemplate(at, "EEEE")

actual fun formatDayMonth(at: Instant): String = formatTemplate(at, "dMMM")

actual fun formatMonth(at: Instant, withYear: Boolean): String =
    formatTemplate(at, if (withYear) "LLLLyyyy" else "LLLL")

actual fun formatOrdinal(number: Int): String = NSNumberFormatter().apply {
    locale = appLocale()
    numberStyle = NSNumberFormatterOrdinalStyle
}.stringFromNumber(NSNumber(int = number)) ?: number.toString()

actual fun countryName(code: String): String? = appLocale().localizedStringForCountryCode(code)

private fun formatTemplate(at: Instant, template: String): String = NSDateFormatter().apply {
    locale = appLocale()
    setLocalizedDateFormatFromTemplate(template)
}.stringFromDate(at.toNSDate())

private fun Instant.toNSDate(): NSDate = NSDate.dateWithTimeIntervalSince1970(epochSeconds.toDouble())
