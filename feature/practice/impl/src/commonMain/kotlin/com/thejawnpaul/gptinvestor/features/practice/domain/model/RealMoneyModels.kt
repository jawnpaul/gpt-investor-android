package com.thejawnpaul.gptinvestor.features.practice.domain.model

data class RealMoneyAsk(val markets: List<RealMoneyMarket>)

data class RealMoneyMarket(
    val id: String,
    val name: String,
    val amounts: List<RealMoneyAmount>,
    val place: String? = null
) {
    val needsCountry: Boolean get() = id == ELSEWHERE

    private companion object {
        const val ELSEWHERE = "other"
    }
}

data class RealMoneyAmount(val id: String, val label: String)

data class RealMoneyCountry(
    val code: String,
    val name: String,
    val amounts: List<RealMoneyAmount>,
    val place: String? = null
)

data class RealMoneyAnswer(
    val wouldTrade: Boolean? = null,
    val market: String? = null,
    val country: String? = null,
    val amount: String? = null,
    val notify: Boolean? = null
) {
    operator fun plus(next: RealMoneyAnswer) = RealMoneyAnswer(
        wouldTrade = next.wouldTrade ?: wouldTrade,
        market = next.market ?: market,
        country = next.country ?: country,
        amount = next.amount ?: amount,
        notify = next.notify ?: notify
    )
}
