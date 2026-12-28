package com.thejawnpaul.gptinvestor.core.format

import java.text.DecimalFormat
import java.text.NumberFormat
import java.util.Locale

private var cached: Pair<Locale, NumberStyle>? = null

actual fun currentNumberStyle(): NumberStyle {
    val locale = Locale.getDefault(Locale.Category.FORMAT)
    cached?.let { (forLocale, style) -> if (forLocale == locale) return style }
    return styleFor(locale).also { cached = locale to it }
}

internal fun styleFor(locale: Locale): NumberStyle {
    val decimal = NumberFormat.getInstance(locale) as? DecimalFormat ?: return NumberStyle.English
    val symbols = decimal.decimalFormatSymbols
    val currency = (NumberFormat.getCurrencyInstance(locale) as? DecimalFormat)?.apply {
        decimalFormatSymbols = decimalFormatSymbols.apply { currencySymbol = NumberStyle.CURRENCY_MARK }
    }
    val percent = NumberFormat.getPercentInstance(locale) as? DecimalFormat
    return NumberStyle(
        decimalSeparator = symbols.decimalSeparator,
        groupingSeparator = symbols.groupingSeparator,
        groupSize = decimal.groupingSize,
        currencyBefore = currency?.positivePrefix ?: NumberStyle.English.currencyBefore,
        currencyAfter = currency?.positiveSuffix ?: NumberStyle.English.currencyAfter,
        percentBefore = percent?.positivePrefix ?: NumberStyle.English.percentBefore,
        percentAfter = percent?.positiveSuffix ?: NumberStyle.English.percentAfter,
        rightToLeft = locale.language in RIGHT_TO_LEFT
    )
}
