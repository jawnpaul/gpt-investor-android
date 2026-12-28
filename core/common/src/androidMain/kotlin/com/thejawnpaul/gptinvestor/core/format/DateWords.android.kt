package com.thejawnpaul.gptinvestor.core.format

import java.text.DateFormatSymbols
import java.util.Calendar
import java.util.Locale

private const val MONTHS_IN_YEAR = 12

actual fun currentDateWords(): DateWords = dateWordsFor(Locale.getDefault())

internal fun dateWordsFor(locale: Locale): DateWords {
    if (locale.language !in TRANSLATED) return DateWords.English
    val symbols = DateFormatSymbols.getInstance(locale)
    val week = (Calendar.MONDAY..Calendar.SATURDAY) + Calendar.SUNDAY
    return DateWords(
        days = week.map { symbols.weekdays[it] },
        shortDays = week.map { symbols.shortWeekdays[it] },
        months = symbols.months.take(MONTHS_IN_YEAR),
        shortMonths = symbols.shortMonths.take(MONTHS_IN_YEAR),
        dayMark = dayMarkFor(locale.language)
    )
}
