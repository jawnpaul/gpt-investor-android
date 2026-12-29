package com.thejawnpaul.gptinvestor.core.format

import platform.Foundation.NSLocale
import platform.Foundation.NSNumberFormatter
import platform.Foundation.NSNumberFormatterCurrencyStyle
import platform.Foundation.NSNumberFormatterDecimalStyle
import platform.Foundation.NSNumberFormatterPercentStyle
import platform.Foundation.languageCode
import platform.Foundation.localeIdentifier

private var cached: Pair<String, NumberStyle>? = null

actual fun currentNumberStyle(): NumberStyle {
    val locale = appLocale()
    val id = locale.localeIdentifier
    cached?.let { (forLocale, style) -> if (forLocale == id) return style }
    return styleFor(locale).also { cached = id to it }
}

private fun styleFor(locale: NSLocale): NumberStyle {
    val decimal = NSNumberFormatter().apply {
        this.locale = locale
        numberStyle = NSNumberFormatterDecimalStyle
    }
    val currency = NSNumberFormatter().apply {
        this.locale = locale
        numberStyle = NSNumberFormatterCurrencyStyle
        currencySymbol = NumberStyle.CURRENCY_MARK
    }
    val percent = NSNumberFormatter().apply {
        this.locale = locale
        numberStyle = NSNumberFormatterPercentStyle
    }
    return NumberStyle(
        decimalSeparator = decimal.decimalSeparator.firstOrNull() ?: '.',
        groupingSeparator = decimal.groupingSeparator.firstOrNull() ?: ',',
        groupSize = decimal.groupingSize.toInt(),
        currencyBefore = currency.positivePrefix,
        currencyAfter = currency.positiveSuffix,
        percentBefore = percent.positivePrefix,
        percentAfter = percent.positiveSuffix,
        rightToLeft = locale.languageCode in RIGHT_TO_LEFT
    )
}
