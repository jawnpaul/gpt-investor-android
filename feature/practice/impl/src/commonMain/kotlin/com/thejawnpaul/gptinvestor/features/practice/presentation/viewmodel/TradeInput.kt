package com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel

import com.thejawnpaul.gptinvestor.core.format.NumberStyle
import com.thejawnpaul.gptinvestor.core.format.currentNumberStyle

internal fun cleanNumberInput(raw: String, maxDecimals: Int, style: NumberStyle = currentNumberStyle()): String {
    if (style.decimalSeparator != '.') return keepNumber(raw.replace(style.decimalSeparator, '.'), maxDecimals)
    val lastComma = raw.lastIndexOf(',')
    val afterComma = if (lastComma >= 0) raw.length - lastComma - 1 else -1
    val beforeComma = if (lastComma >= 0) raw.substring(0, lastComma).filter { it.isDigit() } else ""
    val decimalComma = maxDecimals > 0 &&
        lastComma >= 0 &&
        '.' !in raw &&
        afterComma in 0..maxDecimals &&
        (afterComma != 3 || beforeComma.all { it == '0' }) &&
        raw.substring(lastComma + 1).all { it.isDigit() }
    val text = if (decimalComma) {
        raw.substring(0, lastComma).replace(",", "") + "." + raw.substring(lastComma + 1)
    } else {
        raw
    }
    return keepNumber(text, maxDecimals)
}

private fun keepNumber(text: String, maxDecimals: Int): String {
    val kept = StringBuilder()
    var dot = false
    var decimals = 0
    for (ch in text) {
        when {
            ch.isDigit() && (!dot || decimals < maxDecimals) -> {
                if (!dot && kept.toString() == "0") kept.setLength(0)
                kept.append(ch)
                if (dot) decimals++
            }
            ch == '.' && !dot && maxDecimals > 0 -> {
                dot = true
                kept.append(if (kept.isEmpty()) "0." else ".")
            }
        }
    }
    return kept.toString().take(MAX_INPUT_LENGTH)
}

internal fun String.toMinorUnits(): Long? {
    val whole = substringBefore('.').ifEmpty { "0" }
    val fraction = substringAfter('.', "").padEnd(2, '0').take(2)
    val value = "$whole$fraction".toLongOrNull() ?: return null
    return value.takeIf { it > 0 }
}

internal fun String.toShareCount(): String? {
    val trimmed = trimEnd('.')
    return trimmed.takeIf { it.isNotEmpty() && it.any { ch -> ch in '1'..'9' } }
}

internal fun Long.toInput(): String =
    if (this % 100 == 0L) (this / 100).toString() else "${this / 100}.${(this % 100).toString().padStart(2, '0')}"

internal fun String.toMicroShares(): Long? {
    val whole = substringBefore('.').ifEmpty { "0" }
    val fraction = substringAfter('.', "").padEnd(SHARE_PLACES, '0').take(SHARE_PLACES)
    return "$whole$fraction".toLongOrNull()
}

internal fun Long.toShareString(): String {
    val whole = this / MICROS_PER_SHARE
    val fraction = (this % MICROS_PER_SHARE).toString().padStart(SHARE_PLACES, '0').trimEnd('0')
    return if (fraction.isEmpty()) whole.toString() else "$whole.$fraction"
}

internal fun groupedInput(raw: String, style: NumberStyle): String {
    val grouped = style.group(raw.substringBefore('.'))
    return if ('.' in raw) "$grouped${style.decimalSeparator}${raw.substringAfter('.')}" else grouped
}

internal fun groupedOffset(raw: String, offset: Int, style: NumberStyle): Int {
    val whole = raw.substringBefore('.').length
    if (style.groupSize <= 0) return offset
    val separators = (1 until whole).count { (whole - it) % style.groupSize == 0 && it <= offset }
    return offset + separators
}

internal fun rawOffset(raw: String, offset: Int, style: NumberStyle): Int =
    (raw.length downTo 0).first { groupedOffset(raw, it, style) <= offset }

private const val MAX_INPUT_LENGTH = 12
private const val SHARE_PLACES = 6
private const val MICROS_PER_SHARE = 1_000_000L
