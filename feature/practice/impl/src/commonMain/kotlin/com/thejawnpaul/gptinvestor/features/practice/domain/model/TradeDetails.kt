package com.thejawnpaul.gptinvestor.features.practice.domain.model

import kotlin.time.Instant

data class TradeDetails(
    val ticker: String,
    val market: String,
    val logoUrl: String?,
    val returnPct: Double,
    val shares: String,
    val boughtPrice: Money?,
    val price: Money,
    val boughtAt: Instant? = null,
    val sale: Sale? = null
) {
    data class Sale(val orderId: String, val soldAt: Instant?, val gain: Money)

    val shareCard: ShareCard
        get() = sale?.let { ShareCard.Sale(it.orderId, ticker) } ?: ShareCard.Holding(ticker)

    val pricedOutsideDollars: Boolean get() = price.currency != RETURN_CURRENCY

    private companion object {
        const val RETURN_CURRENCY = "USD"
    }
}

sealed interface DetailsRequest {
    val source: String

    data class Holding(val ticker: String, override val source: String) : DetailsRequest

    data class Sale(val details: TradeDetails, override val source: String) : DetailsRequest
}

sealed interface ShareCard {
    data class Holding(val ticker: String) : ShareCard

    data class Sale(val orderId: String, val ticker: String) : ShareCard

    data class Results(val period: LeaderboardPeriod) : ShareCard
}

data class ShareRequest(val card: ShareCard, val source: String)
