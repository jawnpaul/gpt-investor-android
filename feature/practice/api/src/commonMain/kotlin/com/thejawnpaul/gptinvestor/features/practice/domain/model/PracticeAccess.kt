package com.thejawnpaul.gptinvestor.features.practice.domain.model

data class PracticeAccess(
    val isOn: Boolean,
    val markets: List<PracticeMarket>,
    val startingCash: Money? = null,
    val buyReasons: List<PracticeReason> = emptyList(),
    val leaderboardHoldings: Boolean = false,
    val shareCards: Boolean = false
) {
    companion object {
        val Off = PracticeAccess(isOn = false, markets = emptyList())
    }
}
