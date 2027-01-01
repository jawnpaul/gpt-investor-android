package com.thejawnpaul.gptinvestor.features.practice

object PracticeRoutes {
    const val FIND_STOCK = "practice_find_stock"
    const val HISTORY = "practice_history"
    const val LEADERBOARD = "practice_leaderboard"
    const val CHECK_IN = "practice_check_in/{ticker}?source={source}"
    const val CHECK_IN_SOURCE_LINK = "link"
    const val CHECK_IN_SOURCE_PORTFOLIO = "portfolio"

    fun checkIn(ticker: String, source: String) = "practice_check_in/$ticker?source=$source"
}
