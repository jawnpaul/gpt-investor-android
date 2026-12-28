package com.thejawnpaul.gptinvestor.features.practice.domain

import com.thejawnpaul.gptinvestor.features.practice.domain.model.Money
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeReason
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow

interface PracticeTrading {

    fun stock(ticker: String, market: String): Flow<PracticeStock>

    suspend fun refresh()

    fun openTrade(request: TradeRequest)

    fun openReason(ticker: String, source: String)

    fun openHolding(ticker: String, source: String)

    val results: Flow<TradeMessage>

    val portfolio: Flow<PortfolioSummary?>

    val portfolioRequests: Flow<String>

    fun openPortfolio(source: String)
}

data class PortfolioSummary(val total: Money, val returnPct: Double, val waitingOrder: WaitingOrder?)

data class TradeMessage(val text: String, val isQueued: Boolean, val action: TradeMessageAction? = null)

sealed interface TradeMessageAction {
    data object ViewPortfolio : TradeMessageAction

    data class Share(val run: () -> Unit) : TradeMessageAction
}

data class TradeRequest(val ticker: String, val market: String, val source: String, val sell: Boolean = false)

data class PracticeStock(
    val canTrade: Boolean,
    val holding: HeldShares?,
    val waitingOrder: WaitingOrder?,
    val isNewPractiser: Boolean,
    val startingCash: Money? = null,
    val canPickStartingCash: Boolean = false
) {
    companion object {
        val None = PracticeStock(canTrade = false, holding = null, waitingOrder = null, isNewPractiser = false)
    }
}

data class HeldShares(
    val shares: String,
    val gainPct: Double,
    val value: Money? = null,
    val boughtAt: Instant? = null,
    val reason: PracticeReason? = null,
    val canGiveReason: Boolean = false
)

sealed interface WaitingOrder {
    val fillsAt: Instant?

    data class Buy(val amount: Money, override val fillsAt: Instant?) : WaitingOrder

    data class Sell(val shares: String, override val fillsAt: Instant?) : WaitingOrder
}
