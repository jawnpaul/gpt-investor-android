package com.thejawnpaul.gptinvestor.features.practice.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.thejawnpaul.gptinvestor.features.practice.domain.model.Money
import com.thejawnpaul.gptinvestor.practice.api.Res
import com.thejawnpaul.gptinvestor.practice.api.practice_when_day
import com.thejawnpaul.gptinvestor.practice.api.practice_when_today
import com.thejawnpaul.gptinvestor.practice.api.practice_when_tomorrow
import kotlin.math.abs
import kotlin.math.roundToLong
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

fun formatMoney(money: Money, dropWholeCents: Boolean = false): String {
    val minor = abs(money.amount)
    val whole = group((minor / 100).toString())
    val cents = (minor % 100).toString().padStart(2, '0')
    val sign = if (money.amount < 0) "−" else ""
    val number = if (dropWholeCents && minor % 100 == 0L) whole else "$whole.$cents"
    return "$sign${currencySymbol(money.currency)}$number"
}

fun currencySymbol(currency: String): String = when (currency.uppercase()) {
    "USD" -> "$"
    "NGN" -> "₦"
    else -> "${currency.uppercase()} "
}

fun formatShares(shares: String): String {
    val parts = shares.trim().split('.')
    val whole = parts[0].trimStart('0').ifEmpty { "0" }
    val fraction = parts.getOrNull(1).orEmpty()
    val places = if (whole == "0" && fraction.take(2).all { it == '0' } && fraction.any { it != '0' }) 4 else 2
    val kept = fraction.take(places).trimEnd('0')
    return if (kept.isEmpty()) group(whole) else "${group(whole)}.$kept"
}

fun formatPercent(percent: Double): String {
    val hundredths = (abs(percent) * 100).roundToLong()
    val sign = when {
        hundredths == 0L -> ""
        percent < 0 -> "−"
        else -> "+"
    }
    return "$sign${hundredths / 100}.${(hundredths % 100).toString().padStart(2, '0')}%"
}

fun formatCount(count: Int): String = group(count.toString())

fun isFlat(percent: Double): Boolean = (abs(percent) * 100).roundToLong() == 0L

@Composable
fun fillTimeText(at: Instant): String {
    val time = remember(at) { FillTime(fillDay(at), formatClock(at), formatWeekday(at)) }
    return when (time.day) {
        FillDay.Today -> stringResource(Res.string.practice_when_today, time.clock)
        FillDay.Tomorrow -> stringResource(Res.string.practice_when_tomorrow, time.clock)
        FillDay.Later -> stringResource(Res.string.practice_when_day, time.weekday, time.clock)
    }
}

suspend fun fillTimeString(at: Instant): String = when (fillDay(at)) {
    FillDay.Today -> getString(Res.string.practice_when_today, formatClock(at))
    FillDay.Tomorrow -> getString(Res.string.practice_when_tomorrow, formatClock(at))
    FillDay.Later -> getString(Res.string.practice_when_day, formatWeekday(at), formatClock(at))
}

private data class FillTime(val day: FillDay, val clock: String, val weekday: String)

private enum class FillDay { Today, Tomorrow, Later }

private fun fillDay(at: Instant): FillDay {
    val zone = TimeZone.currentSystemDefault()
    val today = Clock.System.now().toLocalDateTime(zone).date
    return when (today.daysUntil(at.toLocalDateTime(zone).date)) {
        0 -> FillDay.Today
        1 -> FillDay.Tomorrow
        else -> FillDay.Later
    }
}

internal expect fun formatClock(at: Instant): String

internal expect fun formatWeekday(at: Instant): String

expect fun formatDayMonth(at: Instant): String

expect fun formatMonth(at: Instant, withYear: Boolean): String

expect fun formatOrdinal(number: Int): String

expect fun countryName(code: String): String?

private fun group(digits: String): String = digits.reversed().chunked(3).joinToString(",").reversed()
