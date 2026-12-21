package com.thejawnpaul.gptinvestor.features.digest.presentation

import com.thejawnpaul.gptinvestor.core.format.NumberStyle
import com.thejawnpaul.gptinvestor.core.format.currentNumberStyle
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

enum class DigestSentiment { POSITIVE, NEUTRAL, NEGATIVE }

/** Maps the API's `sentiment`; null for older backends that don't send it, so no badge is shown. */
internal fun digestSentimentOf(value: String?): DigestSentiment? = when (value?.lowercase()) {
    "positive" -> DigestSentiment.POSITIVE
    "neutral" -> DigestSentiment.NEUTRAL
    "negative" -> DigestSentiment.NEGATIVE
    else -> null
}

private val DAY_NAMES = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
private val MONTH_NAMES = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

/** "2026-10-09" (the trading day a brief covers) -> "Fri 9 Oct". */
internal fun formatMarketDate(marketDate: String?): String? {
    val date = marketDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return null
    return "${DAY_NAMES[date.dayOfWeek.ordinal]} ${date.day} ${MONTH_NAMES[date.month.ordinal]}"
}

/** ISO-8601 UTC instant -> local "Sat 19:01"; null when missing or in the old RFC 1123 format. */
internal fun formatUpdatedAt(generatedAt: String?, timeZone: TimeZone): String? {
    val instant = generatedAt?.let { runCatching { Instant.parse(it) }.getOrNull() } ?: return null
    val local = instant.toLocalDateTime(timeZone)
    val time = "${local.hour.toString().padStart(2, '0')}:${local.minute.toString().padStart(2, '0')}"
    return "${DAY_NAMES[local.dayOfWeek.ordinal]} $time"
}

/** 1.5 -> "+1.5%", -1.11 -> "-1.1%", 0.0 -> "0.0%". */
internal fun formatPriceChange(percent: Double, style: NumberStyle = currentNumberStyle()): String {
    val tenths = (percent * 10).roundToInt()
    val sign = when {
        tenths > 0 -> "+"
        tenths < 0 -> "-"
        else -> ""
    }
    return sign + style.percent(style.minor(abs(tenths).toLong(), 1))
}

/** ["TSLA"] -> "TSLA", ["TSLA", "MOH"] -> "TSLA & MOH", ["A", "B", "C"] -> "A, B & C". */
internal fun formatTickerList(tickers: List<String>): String = when (tickers.size) {
    0 -> ""
    1 -> tickers.first()
    else -> tickers.dropLast(1).joinToString(", ") + " & " + tickers.last()
}
