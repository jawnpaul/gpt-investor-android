package com.thejawnpaul.gptinvestor.features.investor.presentation.state

import com.thejawnpaul.gptinvestor.features.digest.presentation.ui.DailyDigestStatus
import com.thejawnpaul.gptinvestor.features.digest.presentation.ui.DailyDigestView

data class HomeStockTile(val ticker: String, val name: String?, val priceChange: Double?)

fun DailyDigestView.homeTiles(): List<HomeStockTile> = when (status) {
    DailyDigestStatus.READY -> stocks.map { HomeStockTile(it.ticker, it.name, it.priceChange) } +
        lockedStocks.map { HomeStockTile(it.ticker, it.name, it.priceChange) }
    DailyDigestStatus.PENDING -> trackedTickers.map { HomeStockTile(it, null, null) }
    DailyDigestStatus.EMPTY -> emptyList()
}

fun DailyDigestView.homeTickers(): Set<String> =
    (homeTiles().map { it.ticker } + trackedTickers).map { it.uppercase() }.toSet()
