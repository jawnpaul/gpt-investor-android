package com.thejawnpaul.gptinvestor.features.practice.domain

import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderRequest
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderStatus
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeAccess
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeReason
import com.thejawnpaul.gptinvestor.features.practice.presentation.FakePracticeRepository
import com.thejawnpaul.gptinvestor.features.practice.presentation.FakePracticeRepository.Companion.account
import com.thejawnpaul.gptinvestor.features.practice.presentation.FakePracticeRepository.Companion.holding
import com.thejawnpaul.gptinvestor.features.practice.presentation.FakePracticeRepository.Companion.order
import com.thejawnpaul.gptinvestor.features.practice.presentation.FakePracticeRepository.Companion.usMarket
import com.thejawnpaul.gptinvestor.features.practice.presentation.FakePracticeRepository.Companion.usd
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Test

class PracticeTradingServiceTest {

    private val on = PracticeAccess(isOn = true, markets = listOf(usMarket))

    @Test
    fun `should allow trading a stock whose market the server lists`() {
        val stock = practiceStock("JNJ", "US", on, account())

        assertThat(stock.canTrade).isTrue()
        assertThat(stock.isNewPractiser).isTrue()
    }

    @Test
    fun `should not allow trading when practice is off or the market is missing`() {
        assertThat(practiceStock("JNJ", "US", PracticeAccess.Off, account())).isEqualTo(PracticeStock.None)
        assertThat(practiceStock("DANGCEM", "NG", on, account())).isEqualTo(PracticeStock.None)
    }

    @Test
    fun `should allow trading without an account so guests see the pill, but never call them new practisers`() {
        val stock = practiceStock("JNJ", "US", on, null)

        assertThat(stock.canTrade).isTrue()
        assertThat(stock.isNewPractiser).isFalse()
    }

    @Test
    fun `should show the holding and a waiting buy for the stock`() {
        val queued = order(OrderRequest.Buy("JNJ", 50_000), OrderStatus.Queued)
        val account = account(holdings = listOf(holding("jnj", "2.5"))).copy(openOrders = listOf(queued))

        val stock = practiceStock("JNJ", "US", on, account)

        assertThat(stock.holding).isEqualTo(HeldShares("2.5", 11.1, value = usd(50_000)))
        assertThat(stock.waitingOrder).isEqualTo(WaitingOrder.Buy(usd(50_000), queued.fillsAt))
        assertThat(stock.isNewPractiser).isFalse()
    }

    @Test
    fun `should offer to change the reason only when the server has reasons`() {
        val dividends = PracticeReason("dividends", "Dividends")
        val account = account(holdings = listOf(holding("JNJ", "2").copy(reason = dividends)))

        val offered = practiceStock("JNJ", "US", on.copy(buyReasons = listOf(dividends)), account).holding

        assertThat(offered?.reason).isEqualTo(dividends)
        assertThat(offered?.canGiveReason).isTrue()
        assertThat(practiceStock("JNJ", "US", on, account).holding?.canGiveReason).isFalse()
    }

    @Test
    fun `should count holdings in other stocks as having practised`() {
        val stock = practiceStock("JNJ", "US", on, account(holdings = listOf(holding("AAPL", "1"))))

        assertThat(stock.holding).isNull()
        assertThat(stock.isNewPractiser).isFalse()
    }

    @Test
    fun `should hold a trade result until a screen collects it, and deliver it once`() = runTest {
        val service = PracticeTradingService(FakePracticeRepository())
        val message = TradeMessage("Practice buy: 0.15 AAPL", isQueued = false)

        service.report(message)

        assertThat(service.results.first()).isEqualTo(message)
        assertThat(withTimeoutOrNull(100) { service.results.first() }).isNull()
    }

    @Test
    fun `should sum up the portfolio for Home with the first waiting order`() {
        val queued = order(OrderRequest.Buy("JNJ", 50_000), OrderStatus.Queued)
        val filled = order(OrderRequest.Buy("AAPL", 10_000), OrderStatus.Filled)

        val summary = portfolioSummary(account(cash = 950_000, openOrders = listOf(filled, queued)))

        assertThat(summary).isEqualTo(
            PortfolioSummary(
                total = usd(950_000),
                returnPct = 0.0,
                waitingOrder = WaitingOrder.Buy(usd(50_000), queued.fillsAt)
            )
        )
    }

    @Test
    fun `should give Home no portfolio when practice is off or there is no account`() = runTest {
        val repository = FakePracticeRepository()
        val service = PracticeTradingService(repository)
        assertThat(service.portfolio.first()).isNotNull()

        repository.access.value = PracticeAccess.Off
        assertThat(service.portfolio.first()).isNull()

        repository.access.value = on
        repository.account.value = null
        assertThat(service.portfolio.first()).isNull()
    }

    @Test
    fun `should keep the latest open-portfolio request until the Watchlist collects it`() = runTest {
        val service = PracticeTradingService(FakePracticeRepository())

        service.openPortfolio("company")
        service.openPortfolio("home_card")

        assertThat(service.portfolioRequests.first()).isEqualTo("home_card")
        assertThat(withTimeoutOrNull(100) { service.portfolioRequests.first() }).isNull()
    }
}
