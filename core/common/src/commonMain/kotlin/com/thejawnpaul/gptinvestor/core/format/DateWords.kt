package com.thejawnpaul.gptinvestor.core.format

data class DateWords(
    val days: List<String>,
    val shortDays: List<String>,
    val months: List<String>,
    val shortMonths: List<String>,
    val dayMark: String = ""
) {
    fun dayMonth(day: Int, month: Int, short: Boolean = true): String =
        "$day$dayMark ${(if (short) shortMonths else months)[month]}"

    companion object {
        val English = DateWords(
            days = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"),
            shortDays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"),
            months = listOf(
                "January",
                "February",
                "March",
                "April",
                "May",
                "June",
                "July",
                "August",
                "September",
                "October",
                "November",
                "December"
            ),
            shortMonths = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        )
    }
}

internal val TRANSLATED = setOf("de", "uk", "ur")

internal val RIGHT_TO_LEFT = setOf("ur")

internal fun dayMarkFor(language: String): String = if (language == "de") "." else ""

expect fun currentDateWords(): DateWords
