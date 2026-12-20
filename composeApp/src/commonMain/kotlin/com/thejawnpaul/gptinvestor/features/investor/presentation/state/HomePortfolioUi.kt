package com.thejawnpaul.gptinvestor.features.investor.presentation.state

import com.thejawnpaul.gptinvestor.features.practice.domain.PortfolioSummary

sealed interface HomePortfolioUi {
    data object Loading : HomePortfolioUi
    data object Hidden : HomePortfolioUi
    data class Ready(val summary: PortfolioSummary) : HomePortfolioUi
}

fun homePortfolioUi(portfolio: PortfolioSummary?, refreshing: Boolean, canTradePractice: Boolean): HomePortfolioUi =
    when {
        portfolio != null -> HomePortfolioUi.Ready(portfolio)
        refreshing && canTradePractice -> HomePortfolioUi.Loading
        else -> HomePortfolioUi.Hidden
    }
