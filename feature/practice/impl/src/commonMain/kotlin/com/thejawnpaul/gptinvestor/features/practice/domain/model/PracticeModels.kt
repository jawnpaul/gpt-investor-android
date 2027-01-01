package com.thejawnpaul.gptinvestor.features.practice.domain.model

import kotlin.time.Instant

data class PracticeAccount(
    val openedAt: Instant?,
    val startingCash: Money,
    val cash: Money,
    val heldCash: Money,
    val valuation: Valuation,
    val holdings: List<Holding>,
    val openOrders: List<PracticeOrder>,
    val tradeCount: Int? = null,
    val circlesQuestion: CirclesQuestion? = null,
    val startingCashChoice: StartingCashChoice? = null,
    val checkIn: CheckInReminder? = null
)

data class StartingCashChoice(
    val min: Money,
    val max: Money,
    val step: Money,
    val suggested: Money,
    val quickPicks: List<Money>
)

data class CirclesQuestion(val options: List<CirclesOption>)

data class CirclesOption(val id: String, val label: String)

data class Valuation(
    val total: Money,
    val gain: Money,
    val returnPct: Double,
    val rate: ExchangeRate?,
    val asOf: Instant?
)

data class Holding(
    val ticker: String,
    val name: String,
    val market: String,
    val logoUrl: String?,
    val shares: String,
    val heldShares: String,
    val price: Money,
    val priceAsOf: Instant?,
    val value: Money,
    val valueLocal: Money?,
    val cost: Money,
    val costLocal: Money?,
    val gain: Money,
    val gainPct: Double,
    val reason: PracticeReason? = null,
    val boughtAt: Instant? = null
)

data class ExchangeRate(val nairaPerDollar: String, val asOf: Instant?)

data class ExchangeRates(val buy: ExchangeRate, val sell: ExchangeRate)

enum class OrderSide {
    Buy,
    Sell
}

enum class OrderStatus {
    Filled,
    Queued,
    Cancelled,
    Failed
}

data class PracticeOrder(
    val id: String,
    val ticker: String,
    val market: String,
    val name: String,
    val logoUrl: String?,
    val side: OrderSide,
    val status: OrderStatus,
    val amount: Money?,
    val sharesRequested: String?,
    val createdAt: Instant?,
    val fillsAt: Instant?,
    val cancellableUntil: Instant?,
    val fill: OrderFill?,
    val failure: OrderFailure?,
    val reason: PracticeReason? = null
)

data class OrderFill(
    val filledAt: Instant?,
    val shares: String,
    val price: Money,
    val rate: ExchangeRate?,
    val total: Money,
    val totalLocal: Money?,
    val leftOver: Money?,
    val gain: Money?,
    val gainLocal: Money?
)

data class OrderFailure(val code: String, val message: String?, val minimum: Money?, val sharePrice: Money?)

sealed interface OrderRequest {
    val ticker: String

    data class Buy(override val ticker: String, val amount: Long, val reasonId: String? = null) : OrderRequest

    data class Sell(override val ticker: String, val shares: String) : OrderRequest
}

data class OrderPreview(
    val ticker: String,
    val market: String,
    val side: OrderSide,
    val shares: String,
    val price: Money,
    val rate: ExchangeRate?,
    val total: Money,
    val totalLocal: Money?,
    val leftOver: Money?,
    val queued: Boolean,
    val estimate: Boolean,
    val fillsAt: Instant?,
    val cancellableUntil: Instant?
)

data class PlacedOrder(val order: PracticeOrder, val account: PracticeAccount?, val realMoneyAsk: RealMoneyAsk? = null)

data class InvestorHolding(
    val ticker: String,
    val name: String,
    val logoUrl: String?,
    val gainPct: Double,
    val reason: PracticeReason?
)

data class TradesPage(val trades: List<PracticeOrder>, val nextCursor: String?, val summary: TradesSummary? = null)

data class TradesSummary(val trades: Int, val gainFromSales: Money?)

enum class LeaderboardPeriod(val key: String) {
    Week("week"),
    All("all")
}

data class LeaderboardEntry(
    val rank: Int,
    val investorNumber: Long,
    val returnPct: Double,
    val countryCode: String?,
    val countryFlag: String?
)

data class LeaderboardPage(
    val period: LeaderboardPeriod,
    val players: Int,
    val asOf: Instant?,
    val page: Int,
    val hasMore: Boolean,
    val entries: List<LeaderboardEntry>
)

data class LeaderboardStanding(
    val period: LeaderboardPeriod,
    val players: Int,
    val asOf: Instant?,
    val ranked: Boolean,
    val rank: Int?,
    val investorNumber: Long?,
    val returnPct: Double?,
    val countryCode: String?,
    val countryFlag: String?
)

enum class SuggestionReason {
    Watchlist,
    Suggested
}

data class PracticeSuggestion(
    val ticker: String,
    val name: String,
    val market: String,
    val logoUrl: String?,
    val price: Money,
    val changePct: Double,
    val reason: SuggestionReason
)

data class PracticeStockQuote(
    val ticker: String,
    val name: String,
    val market: String,
    val logoUrl: String?,
    val price: Money,
    val changePct: Double
)

enum class SearchSectionKind {
    Watchlist,
    MostPractised,
    Results
}

data class StockSearchSection(val kind: SearchSectionKind, val stocks: List<PracticeStockQuote>)
