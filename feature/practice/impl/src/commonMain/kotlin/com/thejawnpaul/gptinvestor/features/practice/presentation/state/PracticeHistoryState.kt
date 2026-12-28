package com.thejawnpaul.gptinvestor.features.practice.presentation.state

import com.thejawnpaul.gptinvestor.features.practice.domain.model.Money
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderSide
import com.thejawnpaul.gptinvestor.features.practice.domain.model.TradeDetails
import kotlin.time.Instant

enum class HistoryFilter(val side: OrderSide?) { All(null), Buys(OrderSide.Buy), Sells(OrderSide.Sell) }

data class PracticeHistoryUiState(
    val filter: HistoryFilter = HistoryFilter.All,
    val summary: HistorySummaryUi? = null,
    val openedFilters: List<HistoryFilter> = listOf(HistoryFilter.All)
)

data class HistorySummaryUi(val filter: HistoryFilter, val trades: Int, val gainFromSales: Money?)

sealed interface HistoryItem {
    val key: String

    data class Month(val at: Instant, val withYear: Boolean, override val key: String) : HistoryItem

    data class Trade(
        val id: String,
        val ticker: String,
        val name: String,
        val logoUrl: String?,
        val side: OrderSide,
        val filledAt: Instant,
        val filledToday: Boolean,
        val shares: String,
        val price: Money,
        val total: Money,
        val gain: Money?,
        val sale: TradeDetails? = null
    ) : HistoryItem {
        override val key: String = id
    }

    data class AccountOpened(val at: Instant, val cash: Money) : HistoryItem {
        override val key: String = "account_opened"
    }
}
