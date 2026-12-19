package com.thejawnpaul.gptinvestor.features.practice.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.thejawnpaul.gptinvestor.core.format.NumberStyle
import com.thejawnpaul.gptinvestor.core.format.currentNumberStyle
import com.thejawnpaul.gptinvestor.features.practice.domain.model.Money
import com.thejawnpaul.gptinvestor.practice.api.Res
import com.thejawnpaul.gptinvestor.practice.api.practice_day_named
import com.thejawnpaul.gptinvestor.practice.api.practice_day_today
import com.thejawnpaul.gptinvestor.practice.api.practice_day_tomorrow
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

fun formatMoney(money: Money, dropWholeCents: Boolean = false, style: NumberStyle = currentNumberStyle()): String {
    val minor = abs(money.amount)
    val sign = if (money.amount < 0) "−" else ""
    val number = if (dropWholeCents &&
        minor % 100 == 0L
    ) {
        style.group((minor / 100).toString())
    } else {
        style.minor(minor, 2)
    }
    return sign + style.currency(number, currencySymbol(money.currency))
}

fun currencySymbol(currency: String): String = when (currency.uppercase()) {
    "USD" -> "$"
    "NGN" -> "₦"
    else -> currency.uppercase()
}

fun formatShares(shares: String, style: NumberStyle = currentNumberStyle()): String {
    val parts = shares.trim().split('.')
    val whole = parts[0].trimStart('0').ifEmpty { "0" }
    val fraction = parts.getOrNull(1).orEmpty()
    val places = if (whole == "0" && fraction.take(2).all { it == '0' } && fraction.any { it != '0' }) 4 else 2
    val kept = fraction.take(places).trimEnd('0')
    return style.number(whole, kept)
}

fun formatPercent(percent: Double, style: NumberStyle = currentNumberStyle()): String {
    val hundredths = (abs(percent) * 100).roundToLong()
    val sign = when {
        hundredths == 0L -> ""
        percent < 0 -> "−"
        else -> "+"
    }
    return sign + style.percent(style.minor(hundredths, 2))
}

fun formatCount(count: Int, style: NumberStyle = currentNumberStyle()): String = style.group(count.toString())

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

/** The fill day as a possessive, in the phone's own time: "today’s", "tomorrow’s" or "Monday’s". */
@Composable
fun fillDayPossessive(at: Instant): String {
    val day = remember(at) { fillDay(at) }
    val weekday = remember(at) { formatWeekday(at) }
    return when (day) {
        FillDay.Today -> stringResource(Res.string.practice_day_today)
        FillDay.Tomorrow -> stringResource(Res.string.practice_day_tomorrow)
        FillDay.Later -> stringResource(Res.string.practice_day_named, weekday)
    }
}

/** The fill time of day in the phone's own time and format, e.g. "3:30 PM". */
@Composable
fun fillClockText(at: Instant): String = remember(at) { formatClock(at) }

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

// "4:00 PM" never breaks between the time and AM/PM (large text left "PM" alone on a line).
internal fun String.keepTogether(): String = replace(' ', '\u00A0')

internal expect fun formatWeekday(at: Instant): String

expect fun formatDayMonth(at: Instant): String

expect fun formatMonth(at: Instant, withYear: Boolean): String

expect fun formatOrdinal(number: Int): String

expect fun countryName(code: String): String?
