package com.thejawnpaul.gptinvestor.core.format

import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale
import platform.Foundation.preferredLanguages

actual fun currentDateWords(): DateWords {
    val tag = NSLocale.preferredLanguages.firstOrNull() as? String ?: return DateWords.English
    val language = tag.substringBefore('-')
    if (language !in TRANSLATED) return DateWords.English
    val formatter = NSDateFormatter().apply { locale = NSLocale(localeIdentifier = tag) }
    return DateWords(
        days = formatter.weekdaySymbols.mondayFirst(),
        shortDays = formatter.shortWeekdaySymbols.mondayFirst(),
        months = formatter.monthSymbols.map { it.toString() },
        shortMonths = formatter.shortMonthSymbols.map { it.toString() },
        dayMark = dayMarkFor(language)
    )
}

private fun List<*>.mondayFirst(): List<String> = (drop(1) + take(1)).map { it.toString() }
