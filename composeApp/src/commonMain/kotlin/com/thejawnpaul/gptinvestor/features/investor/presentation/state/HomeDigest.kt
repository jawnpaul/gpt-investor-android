package com.thejawnpaul.gptinvestor.features.investor.presentation.state

import com.thejawnpaul.gptinvestor.features.digest.data.remote.model.RecommendedDigestCompany
import com.thejawnpaul.gptinvestor.features.digest.presentation.ui.DailyDigestStatus
import com.thejawnpaul.gptinvestor.features.digest.presentation.ui.DailyDigestView

const val HOME_STOCK_COLUMNS = 3

data class HomeStockTile(val ticker: String, val name: String?, val priceChange: Double?)

sealed interface DigestCardUi {
    data object Loading : DigestCardUi
    data object Error : DigestCardUi
    data object Empty : DigestCardUi
    data class Pending(val nextTime: String?, val isPremium: Boolean, val canNotify: Boolean) : DigestCardUi
    data class Ready(val isStale: Boolean, val singleStockName: String?, val stockCount: Int) : DigestCardUi
}

data class LockedStocksUi(val summary: String?)

data class SuggestedStockUi(val stock: RecommendedDigestCompany, val isAdding: Boolean, val isAdded: Boolean)

sealed interface HomeStockItem {
    val key: String

    data class Stock(val tile: HomeStockTile) : HomeStockItem {
        override val key: String get() = tile.ticker
    }

    data object Add : HomeStockItem {
        override val key: String = "add"
    }
}

sealed interface HomeStocksUi {
    data object Loading : HomeStocksUi
    data object Hidden : HomeStocksUi
    data class Suggestions(val stocks: List<SuggestedStockUi>) : HomeStocksUi
    data class YourStocks(val items: List<HomeStockItem>, val locked: LockedStocksUi?) : HomeStocksUi
}

data class HomeDigestUi(val card: DigestCardUi = DigestCardUi.Loading, val stocks: HomeStocksUi = HomeStocksUi.Loading)

fun DailyDigestView.homeTiles(): List<HomeStockTile> = when (status) {
    DailyDigestStatus.READY -> stocks.map { HomeStockTile(it.ticker, it.name, it.priceChange) } +
        lockedStocks.map { HomeStockTile(it.ticker, it.name, it.priceChange) }
    DailyDigestStatus.PENDING -> trackedTickers.map { HomeStockTile(it, null, null) }
    DailyDigestStatus.EMPTY -> emptyList()
}

fun DailyDigestView.homeTickers(): Set<String> =
    (homeTiles().map { it.ticker } + trackedTickers).map { it.uppercase() }.toSet()

fun DailyDigestView.toHomeDigestUi(notificationsOn: Boolean): HomeDigestUi = HomeDigestUi(
    card = toDigestCardUi(notificationsOn),
    stocks = toHomeStocksUi()
)

private fun DailyDigestView.toDigestCardUi(notificationsOn: Boolean): DigestCardUi = when {
    loading -> DigestCardUi.Loading
    error -> DigestCardUi.Error
    status == DailyDigestStatus.EMPTY -> DigestCardUi.Empty
    status == DailyDigestStatus.PENDING -> DigestCardUi.Pending(
        nextTime = nextDigestLabel,
        isPremium = isPremium,
        canNotify = !isPremium && !notificationsOn
    )
    else -> {
        val tiles = homeTiles()
        DigestCardUi.Ready(
            isStale = isStale,
            singleStockName = tiles.singleOrNull()?.let { it.name ?: it.ticker },
            stockCount = maxOf(tiles.size, stocks.size + lockedStocksCount)
        )
    }
}

private fun DailyDigestView.toHomeStocksUi(): HomeStocksUi = when {
    loading -> HomeStocksUi.Loading
    error -> HomeStocksUi.Hidden
    status == DailyDigestStatus.EMPTY -> if (suggestedStocks.isEmpty()) {
        HomeStocksUi.Hidden
    } else {
        HomeStocksUi.Suggestions(
            suggestedStocks.take(HOME_STOCK_COLUMNS).map {
                SuggestedStockUi(stock = it, isAdding = it.ticker in addingTickers, isAdded = it.ticker in addedTickers)
            }
        )
    }
    else -> {
        val tiles = homeTiles()
        if (tiles.isEmpty()) {
            HomeStocksUi.Hidden
        } else {
            HomeStocksUi.YourStocks(
                items = tiles.map { HomeStockItem.Stock(it) } + listOfNotNull(HomeStockItem.Add.takeIf { canAddStock }),
                locked = LockedStocksUi(lockedStocksSummary).takeIf {
                    status == DailyDigestStatus.READY && lockedStocksCount > 0
                }
            )
        }
    }
}
