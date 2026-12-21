package com.thejawnpaul.gptinvestor.features.investor.presentation.state

import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.features.practice.domain.PortfolioSummary
import com.thejawnpaul.gptinvestor.features.practice.domain.model.Money
import org.junit.Test

class HomePortfolioTest {

    private val summary = PortfolioSummary(total = Money(1_000_000, "USD"), returnPct = 1.5, waitingOrder = null)

    @Test
    fun `should show skeleton while refreshing for a user who can practise`() {
        assertThat(homePortfolioUi(null, refreshing = true, canTradePractice = true))
            .isEqualTo(HomePortfolioUi.Loading)
    }

    @Test
    fun `should hide when the user cannot practise`() {
        assertThat(homePortfolioUi(null, refreshing = true, canTradePractice = false))
            .isEqualTo(HomePortfolioUi.Hidden)
    }

    @Test
    fun `should hide when refresh ends without a portfolio`() {
        assertThat(homePortfolioUi(null, refreshing = false, canTradePractice = true))
            .isEqualTo(HomePortfolioUi.Hidden)
    }

    @Test
    fun `should show the card once the portfolio is loaded`() {
        assertThat(homePortfolioUi(summary, refreshing = true, canTradePractice = true))
            .isEqualTo(HomePortfolioUi.Ready(summary))
    }
}
