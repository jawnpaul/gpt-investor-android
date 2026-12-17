package com.thejawnpaul.gptinvestor.features.practice.presentation

import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.time.Instant

internal actual fun formatClock(at: Instant): String =
    DateFormat.getTimeInstance(DateFormat.SHORT, Locale.getDefault()).format(Date(at.toEpochMilliseconds()))

internal actual fun formatWeekday(at: Instant): String =
    SimpleDateFormat("EEEE", Locale.getDefault()).format(Date(at.toEpochMilliseconds()))
