package com.thejawnpaul.gptinvestor.features.practice.presentation.state

import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardPeriod

data class PracticeLeaderboardUiState(
    val period: LeaderboardPeriod = LeaderboardPeriod.Week,
    val you: LeaderboardYouUi = LeaderboardYouUi.Loading,
    val openedPeriods: List<LeaderboardPeriod> = listOf(LeaderboardPeriod.Week),
    val canOpenHoldings: Boolean = false,
    val canShare: Boolean = false,
    val holdings: InvestorHoldingsUi? = null
)

data class InvestorHoldingsUi(val investorNumber: Long, val isYou: Boolean, val content: InvestorHoldingsContent)

sealed interface InvestorHoldingsContent {
    data object Loading : InvestorHoldingsContent

    data object Failed : InvestorHoldingsContent

    data class Loaded(val stocks: List<InvestorStockUi>) : InvestorHoldingsContent
}

data class InvestorStockUi(
    val ticker: String,
    val name: String,
    val logoUrl: String?,
    val gainPct: Double,
    val reason: String?,
    val canAddReason: Boolean = false
)

sealed interface LeaderboardYouUi {
    data object Loading : LeaderboardYouUi

    data object Failed : LeaderboardYouUi

    data object Unranked : LeaderboardYouUi

    data class Ranked(val rank: Int, val players: Int, val returnPct: Double, val investorNumber: Long?) :
        LeaderboardYouUi
}

data class LeaderboardRowUi(
    val rank: Int,
    val investorNumber: Long,
    val countryCode: String?,
    val countryFlag: String? = null,
    val returnPct: Double,
    val isYou: Boolean
) {
    val key: Long = investorNumber
}
