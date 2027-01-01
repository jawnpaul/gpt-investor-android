package com.thejawnpaul.gptinvestor.features.practice.presentation

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.features.practice.domain.model.CheckInReminder
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardPeriod
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardStanding
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderRequest
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderStatus
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PlacedOrder
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeFailure
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeSuggestion
import com.thejawnpaul.gptinvestor.features.practice.domain.model.SuggestionReason
import com.thejawnpaul.gptinvestor.features.practice.presentation.FakePracticeRepository.Companion.account
import com.thejawnpaul.gptinvestor.features.practice.presentation.FakePracticeRepository.Companion.holding
import com.thejawnpaul.gptinvestor.features.practice.presentation.FakePracticeRepository.Companion.order
import com.thejawnpaul.gptinvestor.features.practice.presentation.FakePracticeRepository.Companion.usd
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.CheckInRowUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.PortfolioContent
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticePortfolioAction
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticePortfolioEvent
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticePortfolioViewModel
import io.mockk.mockk
import io.mockk.verify
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PracticePortfolioViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repository = FakePracticeRepository()
    private val analyticsLogger: AnalyticsLogger = mockk(relaxed = true)

    private val waitingBuy = order(OrderRequest.Buy("MSFT", 50_000), OrderStatus.Queued)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.openPortfolio(): PracticePortfolioViewModel {
        val vm = PracticePortfolioViewModel(repository, analyticsLogger)
        backgroundScope.launch { vm.state.collect { } }
        vm.handleEvent(PracticePortfolioEvent.Refresh)
        advanceUntilIdle()
        return vm
    }

    private val PracticePortfolioViewModel.portfolio: PortfolioContent.Portfolio
        get() = state.value.content as PortfolioContent.Portfolio

    @Test
    fun `should list holdings by value, biggest first, with cash and waiting orders`() = runTest(testDispatcher) {
        repository.account.value = account(
            cash = 400_000,
            holdings = listOf(
                holding("JNJ", "2").copy(value = usd(30_000)),
                holding("AAPL", "7.31").copy(value = usd(249_667))
            ),
            openOrders = listOf(waitingBuy)
        )

        val vm = openPortfolio()

        assertThat(vm.portfolio.holdings.map { it.ticker }).containsExactly("AAPL", "JNJ").inOrder()
        assertThat(vm.portfolio.cash).isEqualTo(usd(400_000))
        assertThat(vm.portfolio.waitingOrders.single().amount).isEqualTo(usd(50_000))
        assertThat(vm.portfolio.waitingOrders.single().canCancel).isTrue()
    }

    @Test
    fun `should show a waiting check-in only for a stock still held`() = runTest(testDispatcher) {
        val waiting = CheckInReminder("JNJ", "Johnson & Johnson")
        repository.account.value = account(holdings = listOf(holding("JNJ", "2"))).copy(checkIn = waiting)
        val vm = openPortfolio()
        assertThat(vm.portfolio.checkIn).isEqualTo(CheckInRowUi("JNJ", "Johnson & Johnson", hasReason = false))

        repository.account.value = account(holdings = listOf(holding("AAPL", "1"))).copy(checkIn = waiting)
        advanceUntilIdle()

        assertThat(vm.portfolio.checkIn).isNull()
    }

    @Test
    fun `should show this week's leaderboard rank once the user is ranked`() = runTest(testDispatcher) {
        repository.account.value = account(holdings = listOf(holding("AAPL", "1")))
        repository.standingResult = { period ->
            Either.Right(LeaderboardStanding(period, 3_480, null, true, 214, 7048, 6.42, "NG", null))
        }

        val vm = openPortfolio()

        assertThat(vm.portfolio.leaderboardRank).isEqualTo(214)
        assertThat(repository.standingRequests).containsExactly(LeaderboardPeriod.Week)
    }

    @Test
    fun `should load the rank again once a trade changes the trade count`() = runTest(testDispatcher) {
        repository.account.value = account(holdings = listOf(holding("AAPL", "1"))).copy(tradeCount = 0)
        repository.standingResult = { period ->
            Either.Right(LeaderboardStanding(period, 3_480, null, false, null, 7048, null, "NG", null))
        }
        val vm = openPortfolio()

        repository.standingResult = { period ->
            Either.Right(LeaderboardStanding(period, 3_480, null, true, 214, 7048, 6.42, "NG", null))
        }
        repository.account.value = repository.account.value?.copy(tradeCount = 1)
        advanceUntilIdle()

        assertThat(vm.portfolio.leaderboardRank).isEqualTo(214)
    }

    @Test
    fun `should leave the rank off before the user's first trade fills`() = runTest(testDispatcher) {
        repository.account.value = account(holdings = listOf(holding("AAPL", "1")))
        repository.standingResult = { period ->
            Either.Right(LeaderboardStanding(period, 3_480, null, false, null, 7048, null, "NG", null))
        }

        val vm = openPortfolio()

        assertThat(vm.portfolio.leaderboardRank).isNull()
    }

    @Test
    fun `should show stocks to practise with when nothing is held or waiting`() = runTest(testDispatcher) {
        repository.suggestionsResult = Either.Right(
            listOf(PracticeSuggestion("NVDA", "Nvidia", "US", null, usd(17_698), 1.68, SuggestionReason.Watchlist))
        )

        val vm = openPortfolio()

        val empty = vm.state.value.content as PortfolioContent.Empty
        assertThat(empty.cash).isEqualTo(usd(1_000_000))
        assertThat(empty.suggestions.map { it.ticker }).containsExactly("NVDA")
    }

    @Test
    fun `should show the error and load again on retry when there is no account yet`() = runTest(testDispatcher) {
        repository.account.value = null
        repository.refreshFailure = Failure.NetworkConnection
        val vm = openPortfolio()
        assertThat(vm.state.value.content).isEqualTo(PortfolioContent.Error)

        repository.refreshFailure = null
        repository.account.value = account(holdings = listOf(holding("AAPL", "1")))
        vm.handleEvent(PracticePortfolioEvent.Retry)
        advanceUntilIdle()

        assertThat(vm.state.value.content).isInstanceOf(PortfolioContent.Portfolio::class.java)
    }

    @Test
    fun `should keep showing the last portfolio when a refresh fails`() = runTest(testDispatcher) {
        repository.account.value = account(holdings = listOf(holding("AAPL", "1")))
        repository.refreshFailure = Failure.NetworkConnection

        val vm = openPortfolio()

        assertThat(vm.state.value.content).isInstanceOf(PortfolioContent.Portfolio::class.java)
    }

    @Test
    fun `should not offer to cancel an order past its cancel time`() = runTest(testDispatcher) {
        repository.account.value = account(
            openOrders = listOf(waitingBuy.copy(cancellableUntil = Clock.System.now() - 1.minutes))
        )

        val vm = openPortfolio()

        assertThat(vm.portfolio.waitingOrders.single().canCancel).isFalse()
    }

    @Test
    fun `should cancel the order, close the sheet and log it`() = runTest(testDispatcher) {
        repository.account.value = account(openOrders = listOf(waitingBuy))
        repository.cancelResult = {
            repository.account.value = account()
            Either.Right(PlacedOrder(order = waitingBuy.copy(status = OrderStatus.Cancelled), account = account()))
        }
        val vm = openPortfolio()

        vm.handleEvent(PracticePortfolioEvent.OpenWaitingOrder(waitingBuy.id))
        advanceUntilIdle()
        assertThat(vm.state.value.cancelSheet?.order?.id).isEqualTo(waitingBuy.id)

        vm.actions.test {
            vm.handleEvent(PracticePortfolioEvent.ConfirmCancel)
            advanceUntilIdle()
            assertThat(awaitItem()).isEqualTo(PracticePortfolioAction.Cancelled)
        }
        assertThat(repository.cancelled).containsExactly(waitingBuy.id)
        assertThat(vm.state.value.cancelSheet).isNull()
        verify {
            analyticsLogger.logEvent(
                "practice-order-cancelled",
                mapOf("ticker" to "MSFT", "market" to "US", "side" to "buy")
            )
        }
    }

    @Test
    fun `should say it is too late and reload when the order already went through`() = runTest(testDispatcher) {
        repository.account.value = account(openOrders = listOf(waitingBuy))
        repository.cancelResult = { Either.Left(PracticeFailure.NotCancellable(null)) }
        val vm = openPortfolio()
        val refreshesBefore = repository.refreshCount

        vm.handleEvent(PracticePortfolioEvent.OpenWaitingOrder(waitingBuy.id))
        vm.actions.test {
            vm.handleEvent(PracticePortfolioEvent.ConfirmCancel)
            advanceUntilIdle()
            assertThat(awaitItem()).isEqualTo(PracticePortfolioAction.AlreadyFilled)
        }
        assertThat(repository.refreshCount).isGreaterThan(refreshesBefore)
    }

    @Test
    fun `should report a failed cancel and keep the order`() = runTest(testDispatcher) {
        repository.account.value = account(openOrders = listOf(waitingBuy))
        val vm = openPortfolio()

        vm.handleEvent(PracticePortfolioEvent.OpenWaitingOrder(waitingBuy.id))
        vm.actions.test {
            vm.handleEvent(PracticePortfolioEvent.ConfirmCancel)
            advanceUntilIdle()
            assertThat(awaitItem()).isEqualTo(PracticePortfolioAction.CancelFailed)
        }
        assertThat(vm.portfolio.waitingOrders).hasSize(1)
    }

    @Test
    fun `should load stocks to practise with once the last waiting order is cancelled`() = runTest(testDispatcher) {
        repository.account.value = account(openOrders = listOf(waitingBuy))
        repository.suggestionsResult = Either.Right(
            listOf(PracticeSuggestion("NVDA", "Nvidia", "US", null, usd(17_698), 1.68, SuggestionReason.Watchlist))
        )
        repository.cancelResult = {
            repository.account.value = account()
            Either.Right(PlacedOrder(order = waitingBuy.copy(status = OrderStatus.Cancelled), account = account()))
        }
        val vm = openPortfolio()

        vm.handleEvent(PracticePortfolioEvent.OpenWaitingOrder(waitingBuy.id))
        vm.handleEvent(PracticePortfolioEvent.ConfirmCancel)
        advanceUntilIdle()

        val empty = vm.state.value.content as PortfolioContent.Empty
        assertThat(empty.suggestions.map { it.ticker }).containsExactly("NVDA")
    }
}
