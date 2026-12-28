package com.thejawnpaul.gptinvestor.features.practice.presentation

import androidx.paging.testing.asSnapshot
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.features.practice.domain.model.DetailsRequest
import com.thejawnpaul.gptinvestor.features.practice.domain.model.Money
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderFill
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderSide
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderStatus
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeOrder
import com.thejawnpaul.gptinvestor.features.practice.domain.model.TradesPage
import com.thejawnpaul.gptinvestor.features.practice.domain.model.TradesSummary
import com.thejawnpaul.gptinvestor.features.practice.presentation.FakePracticeRepository.Companion.account
import com.thejawnpaul.gptinvestor.features.practice.presentation.FakePracticeRepository.Companion.holding
import com.thejawnpaul.gptinvestor.features.practice.presentation.FakePracticeRepository.Companion.usd
import com.thejawnpaul.gptinvestor.features.practice.presentation.FakePracticeRepository.TradeRequest
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.HistoryFilter
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.HistoryItem
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.HistorySummaryUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.toSaleDetails
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeHistoryAction
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeHistoryEvent
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeHistoryViewModel
import io.mockk.mockk
import io.mockk.verify
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PracticeHistoryViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repository = FakePracticeRepository()
    private val analyticsLogger: AnalyticsLogger = mockk(relaxed = true)
    private val zone = TimeZone.currentSystemDefault()
    private val thisYear = Clock.System.now().toLocalDateTime(zone).year
    private val opened = at(thisYear - 1, 10, 10)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository.account.value = account().copy(openedAt = opened)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `should group trades by month and end All with the account opening`() = runTest(testDispatcher) {
        val nov = trade("s1", OrderSide.Sell, at(thisYear - 1, 11, 18), gain = usd(7_930))
        val novBuy = trade("b1", OrderSide.Buy, at(thisYear - 1, 11, 12))
        val oct = trade("b2", OrderSide.Buy, at(thisYear - 1, 10, 21))
        repository.tradesResult = { _, _ -> Either.Right(TradesPage(listOf(nov, novBuy, oct), nextCursor = null)) }

        val items = PracticeHistoryViewModel(
            repository,
            analyticsLogger
        ).trades.getValue(HistoryFilter.All).asSnapshot()

        assertThat(items.map { it.key }).containsExactly(
            "month_s1",
            "s1",
            "b1",
            "month_b2",
            "b2",
            "account_opened"
        ).inOrder()
        assertThat((items.first() as HistoryItem.Month).withYear).isTrue()
        assertThat((items[1] as HistoryItem.Trade).gain).isEqualTo(usd(7_930))
        assertThat(items.last()).isEqualTo(HistoryItem.AccountOpened(at = opened, cash = usd(1_000_000)))
    }

    @Test
    fun `should leave the year off months of this year and mark trades filled today`() = runTest(testDispatcher) {
        val now = Clock.System.now()
        repository.tradesResult = { _, _ -> Either.Right(TradesPage(listOf(trade("b1", OrderSide.Buy, now)), null)) }

        val items = PracticeHistoryViewModel(
            repository,
            analyticsLogger
        ).trades.getValue(HistoryFilter.All).asSnapshot()

        assertThat((items.first() as HistoryItem.Month).withYear).isFalse()
        assertThat((items[1] as HistoryItem.Trade).filledToday).isTrue()
    }

    @Test
    fun `should load the next page with the cursor and keep one header per month`() = runTest(testDispatcher) {
        repository.tradesResult = { _, cursor ->
            Either.Right(
                if (cursor == null) {
                    TradesPage(listOf(trade("b1", OrderSide.Buy, at(thisYear - 1, 11, 12))), nextCursor = "c2")
                } else {
                    TradesPage(listOf(trade("b2", OrderSide.Buy, at(thisYear - 1, 11, 5))), nextCursor = null)
                }
            )
        }

        val items = PracticeHistoryViewModel(
            repository,
            analyticsLogger
        ).trades.getValue(HistoryFilter.All).asSnapshot()

        assertThat(items.map { it.key })
            .containsExactly("month_b1", "b1", "b2", "month_account_opened", "account_opened")
            .inOrder()
        assertThat(repository.tradeRequests).containsExactly(TradeRequest(null, null), TradeRequest(null, "c2"))
            .inOrder()
    }

    @Test
    fun `should ask for buys only and leave out the account opening under Buys`() = runTest(testDispatcher) {
        repository.tradesResult = { _, _ ->
            Either.Right(TradesPage(listOf(trade("b1", OrderSide.Buy, at(thisYear - 1, 11, 12))), null))
        }
        val vm = PracticeHistoryViewModel(repository, analyticsLogger)

        val items = vm.trades.getValue(HistoryFilter.Buys).asSnapshot()

        assertThat(items.map { it.key }).containsExactly("month_b1", "b1").inOrder()
        assertThat(repository.tradeRequests.last()).isEqualTo(TradeRequest(OrderSide.Buy, null))
    }

    @Test
    fun `should show the totals the first page sent for the selected filter`() = runTest(testDispatcher) {
        repository.tradesResult = { side, _ ->
            val summary = if (side == OrderSide.Sell) {
                TradesSummary(trades = 2, gainFromSales = usd(7_930))
            } else {
                TradesSummary(trades = 7, gainFromSales = usd(7_930))
            }
            Either.Right(TradesPage(emptyList(), nextCursor = null, summary = summary))
        }
        val vm = PracticeHistoryViewModel(repository, analyticsLogger)

        vm.state.test {
            assertThat(awaitItem().summary).isNull()
            vm.trades.getValue(HistoryFilter.All).asSnapshot()
            assertThat(awaitItem().summary).isEqualTo(HistorySummaryUi(HistoryFilter.All, 7, usd(7_930)))

            vm.handleEvent(PracticeHistoryEvent.SelectFilter(HistoryFilter.Sells))
            val switched = awaitItem()
            assertThat(switched.filter).isEqualTo(HistoryFilter.Sells)
            assertThat(switched.summary).isNull()
            vm.trades.getValue(HistoryFilter.Sells).asSnapshot()
            assertThat(awaitItem().summary).isEqualTo(HistorySummaryUi(HistoryFilter.Sells, 2, usd(7_930)))
        }
    }

    @Test
    fun `should give a month that comes back out of order its own header`() = runTest(testDispatcher) {
        val trades = listOf(
            trade("b1", OrderSide.Buy, at(thisYear - 1, 11, 12)),
            trade("b2", OrderSide.Buy, at(thisYear - 1, 10, 21)),
            trade("b3", OrderSide.Buy, at(thisYear - 1, 11, 2))
        )
        repository.tradesResult = { _, _ -> Either.Right(TradesPage(trades, null)) }

        val keys = PracticeHistoryViewModel(
            repository,
            analyticsLogger
        ).trades.getValue(HistoryFilter.All).asSnapshot().map {
            it.key
        }

        assertThat(keys).containsNoDuplicates()
        assertThat(keys.filter { it.startsWith("month_") })
            .containsExactly("month_b1", "month_b2", "month_b3", "month_account_opened")
            .inOrder()
    }

    @Test
    fun `should load the account for the opening row when it is not loaded yet`() = runTest(testDispatcher) {
        val loaded = repository.account.value
        repository.account.value = null
        repository.refreshResult = { Either.Right(checkNotNull(loaded)) }
        repository.tradesResult = { _, _ ->
            Either.Right(TradesPage(listOf(trade("b1", OrderSide.Buy, at(thisYear - 1, 11, 12))), null))
        }

        val items = PracticeHistoryViewModel(
            repository,
            analyticsLogger
        ).trades.getValue(HistoryFilter.All).asSnapshot()

        assertThat(items.last()).isEqualTo(HistoryItem.AccountOpened(at = opened, cash = usd(1_000_000)))
    }

    @Test
    fun `should show a filter's loaded totals the moment it is selected`() = runTest(testDispatcher) {
        repository.tradesResult = { _, _ ->
            Either.Right(TradesPage(emptyList(), nextCursor = null, summary = TradesSummary(5, null)))
        }
        val vm = PracticeHistoryViewModel(repository, analyticsLogger)
        vm.trades.getValue(HistoryFilter.Buys).asSnapshot()

        vm.state.test {
            awaitItem()
            vm.handleEvent(PracticeHistoryEvent.SelectFilter(HistoryFilter.Buys))
            assertThat(awaitItem().summary).isEqualTo(HistorySummaryUi(HistoryFilter.Buys, 5, null))
        }
        assertThat(repository.tradeRequests).containsExactly(TradeRequest(OrderSide.Buy, null))
    }

    @Test
    fun `should only open a filter's trades once it is selected`() = runTest(testDispatcher) {
        val vm = PracticeHistoryViewModel(repository, analyticsLogger)

        vm.state.test {
            assertThat(awaitItem().openedFilters).containsExactly(HistoryFilter.All)
            vm.handleEvent(PracticeHistoryEvent.SelectFilter(HistoryFilter.Sells))
            assertThat(awaitItem().openedFilters).containsExactly(HistoryFilter.All, HistoryFilter.Sells).inOrder()
            vm.handleEvent(PracticeHistoryEvent.SelectFilter(HistoryFilter.Buys))
            assertThat(awaitItem().openedFilters)
                .containsExactly(HistoryFilter.All, HistoryFilter.Buys, HistoryFilter.Sells).inOrder()
        }
        assertThat(repository.tradeRequests).isEmpty()
    }

    @Test
    fun `should reload the trades after a trade is placed`() = runTest(testDispatcher) {
        repository.account.value = repository.account.value?.copy(tradeCount = 1)
        repository.tradesResult = { _, _ -> Either.Right(TradesPage(emptyList(), nextCursor = null)) }
        val vm = PracticeHistoryViewModel(repository, analyticsLogger)
        vm.trades.getValue(HistoryFilter.All).asSnapshot()

        repository.account.value = repository.account.value?.copy(tradeCount = 2)
        advanceUntilIdle()
        vm.trades.getValue(HistoryFilter.All).asSnapshot()

        assertThat(repository.tradeRequests).hasSize(2)
    }

    @Test
    fun `should skip trades the server sent without a fill`() = runTest(testDispatcher) {
        val unfilled = trade("x", OrderSide.Buy, at(thisYear - 1, 11, 12)).copy(fill = null)
        repository.tradesResult = { _, _ ->
            Either.Right(TradesPage(listOf(unfilled, trade("b1", OrderSide.Buy, at(thisYear - 1, 11, 10))), null))
        }

        val items = PracticeHistoryViewModel(
            repository,
            analyticsLogger
        ).trades.getValue(HistoryFilter.All).asSnapshot()

        assertThat(items.map { it.key }).doesNotContain("x")
        assertThat(items.map { it.key }).contains("b1")
    }

    @Test
    fun `should open the result of a sale, the shares still held, or else the company`() = runTest(testDispatcher) {
        val sale = trade("s1", OrderSide.Sell, at(thisYear, 1, 18), gain = usd(7_930))
        val buy = trade("b1", OrderSide.Buy, at(thisYear, 1, 12))
        repository.tradesResult = { _, _ -> Either.Right(TradesPage(listOf(sale, buy), nextCursor = null)) }
        val vm = PracticeHistoryViewModel(repository, analyticsLogger)
        val rows = vm.trades.getValue(HistoryFilter.All).asSnapshot().filterIsInstance<HistoryItem.Trade>()

        vm.actions.test {
            vm.handleEvent(PracticeHistoryEvent.OpenTrade(rows[0]))
            assertThat(awaitItem()).isEqualTo(
                PracticeHistoryAction.OpenDetails(DetailsRequest.Sale(checkNotNull(sale.toSaleDetails()), "trades"))
            )

            vm.handleEvent(PracticeHistoryEvent.OpenTrade(rows[1]))
            assertThat(awaitItem()).isEqualTo(PracticeHistoryAction.OpenCompany("TSLA"))

            repository.account.value = account(holdings = listOf(holding("TSLA", "2")))
            vm.handleEvent(PracticeHistoryEvent.OpenTrade(rows[1]))
            assertThat(awaitItem())
                .isEqualTo(PracticeHistoryAction.OpenDetails(DetailsRequest.Holding("TSLA", "trades")))
        }
        verify { analyticsLogger.logEvent("practice-history-viewed", emptyMap()) }
    }

    private fun at(year: Int, month: Int, day: Int): Instant = LocalDateTime(year, month, day, 12, 0).toInstant(zone)

    private fun trade(id: String, side: OrderSide, filledAt: Instant, gain: Money? = null) = PracticeOrder(
        id = id,
        ticker = "TSLA",
        market = "US",
        name = "Tesla, Inc.",
        logoUrl = null,
        side = side,
        status = OrderStatus.Filled,
        amount = null,
        sharesRequested = null,
        createdAt = filledAt,
        fillsAt = null,
        cancellableUntil = null,
        fill = OrderFill(
            filledAt = filledAt,
            shares = "2",
            price = usd(28_965),
            rate = null,
            total = usd(57_930),
            totalLocal = null,
            leftOver = null,
            gain = gain,
            gainLocal = null
        ),
        failure = null
    )
}
