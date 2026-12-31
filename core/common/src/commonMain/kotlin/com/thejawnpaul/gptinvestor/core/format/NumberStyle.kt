package com.thejawnpaul.gptinvestor.core.format

import kotlin.math.abs
import kotlin.math.roundToLong

data class NumberStyle(
    val decimalSeparator: Char,
    val groupingSeparator: Char,
    val groupSize: Int,
    val currencyBefore: String,
    val currencyAfter: String,
    val percentBefore: String,
    val percentAfter: String,
    val rightToLeft: Boolean = false
) {
    fun signed(sign: String, number: String): String = if (sign.isEmpty()) number else leftToRight(sign + number)

    fun leftToRight(text: String): String = if (rightToLeft) "\u2066$text\u2069" else text

    val symbolAfterNumber: Boolean get() = CURRENCY_MARK in currencyAfter

    fun group(digits: String): String {
        if (groupSize <= 0 || digits.length <= groupSize) return digits
        return digits.reversed().chunked(groupSize).joinToString(groupingSeparator.toString()).reversed()
    }

    fun number(whole: String, fraction: String = ""): String =
        if (fraction.isEmpty()) group(whole) else group(whole) + decimalSeparator + fraction

    fun localize(english: String): String {
        val sign = english.takeWhile { it == '-' || it == '−' || it == '+' }
        val digits = english.drop(sign.length)
        return sign + number(digits.substringBefore('.'), digits.substringAfter('.', ""))
    }

    fun fixed(value: Double, places: Int): String {
        if (!value.isFinite()) return value.toString()
        val factor = POWERS[places]
        val scaled = (abs(value) * factor).roundToLong()
        return number((scaled / factor).toString(), fraction(scaled % factor, places))
    }

    fun minor(amount: Long, places: Int): String {
        val factor = POWERS[places]
        val absolute = abs(amount)
        return number((absolute / factor).toString(), fraction(absolute % factor, places))
    }

    fun currency(number: String, symbol: String): String = currencyPrefix(symbol) + number + currencySuffix(symbol)

    fun currencyPrefix(symbol: String): String {
        val prefix = currencyBefore.replace(CURRENCY_MARK, symbol)
        return if (prefix.lastOrNull()?.isLetter() == true) "$prefix$NO_BREAK_SPACE" else prefix
    }

    fun currencySuffix(symbol: String): String {
        val suffix = currencyAfter.replace(CURRENCY_MARK, symbol)
        return if (suffix.firstOrNull()?.isLetter() == true) "$NO_BREAK_SPACE$suffix" else suffix
    }

    fun percent(number: String): String = percentBefore + number + percentAfter

    private fun fraction(value: Long, places: Int): String = if (places ==
        0
    ) {
        ""
    } else {
        value.toString().padStart(places, '0')
    }

    companion object {
        const val CURRENCY_MARK = "¤"
        private const val NO_BREAK_SPACE = '\u00a0'
        private val POWERS = longArrayOf(1, 10, 100, 1_000, 10_000, 100_000, 1_000_000)

        val English = NumberStyle(
            decimalSeparator = '.',
            groupingSeparator = ',',
            groupSize = 3,
            currencyBefore = CURRENCY_MARK,
            currencyAfter = "",
            percentBefore = "",
            percentAfter = "%"
        )
    }
}

expect fun currentNumberStyle(): NumberStyle
