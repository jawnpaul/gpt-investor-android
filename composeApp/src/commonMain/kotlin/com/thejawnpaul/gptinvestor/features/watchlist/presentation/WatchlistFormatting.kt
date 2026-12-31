package com.thejawnpaul.gptinvestor.features.watchlist.presentation

import com.thejawnpaul.gptinvestor.core.format.NumberStyle
import com.thejawnpaul.gptinvestor.core.format.currentNumberStyle
import kotlin.math.abs
import kotlin.math.roundToLong

internal fun formatPrice(price: Double, currencySymbol: String, style: NumberStyle = currentNumberStyle()): String {
    val cents = (abs(price) * 100).roundToLong()
    val sign = if (price < 0 && cents != 0L) "-" else ""
    return style.signed(sign, style.currency(style.minor(cents, 2), currencySymbol))
}
