package com.thejawnpaul.gptinvestor.features.practice.presentation.state

import com.thejawnpaul.gptinvestor.features.practice.domain.model.Holding
import com.thejawnpaul.gptinvestor.features.practice.domain.model.Money
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderFill
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderSide
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeOrder
import com.thejawnpaul.gptinvestor.features.practice.domain.model.TradeDetails
import kotlin.math.roundToLong

data class TradeDetailsUiState(val trade: TradeDetails, val canShare: Boolean)

internal fun Holding.toDetails() = TradeDetails(
    ticker = ticker,
    market = market,
    logoUrl = logoUrl,
    returnPct = gainPct,
    shares = shares,
    boughtPrice = listOfNotNull(costLocal, cost).firstOrNull { it.currency == price.currency }?.perShare(shares),
    price = price,
    boughtAt = boughtAt
)

internal fun PracticeOrder.toSaleDetails(): TradeDetails? {
    val fill = fill?.takeIf { side == OrderSide.Sell } ?: return null
    val gain = fill.gain ?: return null
    val cost = fill.total.amount - gain.amount
    if (cost <= 0) return null
    return TradeDetails(
        ticker = ticker,
        market = market,
        logoUrl = logoUrl,
        returnPct = gain.amount * 100.0 / cost,
        shares = fill.shares,
        boughtPrice = fill.costInPriceCurrency()?.perShare(fill.shares),
        price = fill.price,
        sale = TradeDetails.Sale(orderId = id, soldAt = fill.filledAt, gain = gain)
    )
}

private fun OrderFill.costInPriceCurrency(): Money? =
    listOf(totalLocal to gainLocal, total to gain).firstNotNullOfOrNull { (total, gain) ->
        if (total != null && gain != null && total.currency == price.currency) {
            Money(total.amount - gain.amount, total.currency)
        } else {
            null
        }
    }

private fun Money.perShare(shares: String): Money? =
    shares.toDoubleOrNull()?.takeIf { it > 0 }?.let { copy(amount = (amount / it).roundToLong()) }
