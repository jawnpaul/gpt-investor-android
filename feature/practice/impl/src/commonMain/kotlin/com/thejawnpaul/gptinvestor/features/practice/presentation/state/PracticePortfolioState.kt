package com.thejawnpaul.gptinvestor.features.practice.presentation.state

import com.thejawnpaul.gptinvestor.features.practice.domain.model.Money
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderSide
import com.thejawnpaul.gptinvestor.features.practice.domain.model.SearchSectionKind
import kotlin.time.Instant

data class PracticePortfolioUiState(
    val content: PortfolioContent = PortfolioContent.Loading,
    val cancelSheet: CancelSheetUi? = null
)

sealed interface PortfolioContent {
    data object Loading : PortfolioContent

    data object Error : PortfolioContent

    data class Empty(val cash: Money, val suggestions: List<PortfolioStockUi>) : PortfolioContent

    data class Portfolio(
        val total: Money,
        val returnPct: Double,
        val cash: Money,
        val waitingOrders: List<WaitingOrderUi>,
        val holdings: List<PortfolioStockUi>,
        val tradeCount: Int?,
        val leaderboardRank: Int? = null,
        val canShare: Boolean = false,
        val checkIn: CheckInRowUi? = null
    ) : PortfolioContent
}

data class CheckInRowUi(val ticker: String, val name: String, val hasReason: Boolean)

data class PortfolioStockUi(
    val ticker: String,
    val name: String,
    val logoUrl: String?,
    val detail: StockDetail,
    val value: Money,
    val changePct: Double,
    val market: String? = null
)

sealed interface StockDetail {
    data class Shares(val shares: String) : StockDetail

    data class Ticker(val ticker: String) : StockDetail
}

data class WaitingOrderUi(
    val id: String,
    val ticker: String,
    val name: String,
    val logoUrl: String?,
    val side: OrderSide,
    val amount: Money?,
    val shares: String?,
    val fillsAt: Instant?,
    val canCancel: Boolean
)

data class CancelSheetUi(val order: WaitingOrderUi, val isCancelling: Boolean)

data class PracticeFindStockUiState(val query: String = "", val content: FindStockContent = FindStockContent.Loading)

sealed interface FindStockContent {
    data object Loading : FindStockContent

    data object Error : FindStockContent

    data object Prompt : FindStockContent

    data class NoResults(val query: String) : FindStockContent

    data class Sections(val sections: List<FindStockSectionUi>) : FindStockContent
}

data class FindStockSectionUi(val kind: SearchSectionKind, val stocks: List<PortfolioStockUi>)
