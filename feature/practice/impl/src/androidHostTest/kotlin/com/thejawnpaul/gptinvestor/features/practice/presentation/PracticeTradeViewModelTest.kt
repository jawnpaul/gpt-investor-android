package com.thejawnpaul.gptinvestor.features.practice.presentation

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.features.practice.domain.TradeRequest
import com.thejawnpaul.gptinvestor.features.practice.domain.model.Money
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderRequest
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderStatus
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PlacedOrder
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeAccess
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeFailure
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeReason
import com.thejawnpaul.gptinvestor.features.practice.domain.model.RealMoneyAsk
import com.thejawnpaul.gptinvestor.features.practice.domain.model.RealMoneyMarket
import com.thejawnpaul.gptinvestor.features.practice.presentation.FakePracticeRepository.Companion.account
import com.thejawnpaul.gptinvestor.features.practice.presentation.FakePracticeRepository.Companion.filled
import com.thejawnpaul.gptinvestor.features.practice.presentation.FakePracticeRepository.Companion.holding
import com.thejawnpaul.gptinvestor.features.practice.presentation.FakePracticeRepository.Companion.order
import com.thejawnpaul.gptinvestor.features.practice.presentation.FakePracticeRepository.Companion.preview
import com.thejawnpaul.gptinvestor.features.practice.presentation.FakePracticeRepository.Companion.usMarket
import com.thejawnpaul.gptinvestor.features.practice.presentation.FakePracticeRepository.Companion.usd
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.ClosedLine
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.RealMoneyPrompt
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.TradeAvailable
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.TradeButtonLabel
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.TradeHint
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.TradeNotice
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.TradeOutcome
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.TradeSheetUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.TradeSide
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.EVENT_PRACTICE_ORDER_PLACED
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.EVENT_PRACTICE_TRADE_FAILED
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeTradeAction
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeTradeEvent
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeTradeViewModel
import io.mockk.mockk
import io.mockk.verify
import java.util.Locale
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PracticeTradeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repository = FakePracticeRepository()
    private val analyticsLogger: AnalyticsLogger = mockk(relaxed = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.openSheet(): PracticeTradeViewModel {
        val vm = PracticeTradeViewModel(repository, analyticsLogger)
        backgroundScope.launch { vm.state.collect { } }
        vm.handleEvent(PracticeTradeEvent.Open(TradeRequest("JNJ", "US", "company")))
        advanceUntilIdle()
        return vm
    }

    private fun TestScope.openSheetOnSell(): PracticeTradeViewModel {
        val vm = openSheet()
        vm.handleEvent(PracticeTradeEvent.SelectSide(TradeSide.Sell))
        advanceUntilIdle()
        return vm
    }

    private val PracticeTradeViewModel.sheet: TradeSheetUi get() = requireNotNull(state.value.sheet)

    private fun TestScope.type(vm: PracticeTradeViewModel, value: String) {
        vm.handleEvent(PracticeTradeEvent.InputChanged(value))
        advanceUntilIdle()
    }

    @Test
    fun `should open on Buy with only one side when the stock isn't held`() = runTest(testDispatcher) {
        val vm = openSheet()

        assertThat(vm.sheet.side).isEqualTo(TradeSide.Buy)
        assertThat(vm.sheet.canSwitchSide).isFalse()
        assertThat(vm.sheet.button).isEqualTo(TradeButtonLabel.EnterAmount)
        assertThat(vm.sheet.canSubmit).isFalse()
    }

    @Test
    fun `should open on Buy with both sides when the stock is held`() = runTest(testDispatcher) {
        repository.account.value = account(holdings = listOf(holding("JNJ", "5.9512")))
        val vm = openSheet()

        assertThat(vm.sheet.side).isEqualTo(TradeSide.Buy)
        assertThat(vm.sheet.canSwitchSide).isTrue()
    }

    @Test
    fun `should not open for a market the server doesn't list`() = runTest(testDispatcher) {
        val vm = PracticeTradeViewModel(repository, analyticsLogger)
        backgroundScope.launch { vm.state.collect { } }

        vm.handleEvent(PracticeTradeEvent.Open(TradeRequest("DANGCEM", "NG", "company")))
        advanceUntilIdle()

        assertThat(vm.state.value.sheet).isNull()
    }

    @Test
    fun `should wait for typing to pause before asking the server for a preview`() = runTest(testDispatcher) {
        val vm = openSheet()

        vm.handleEvent(PracticeTradeEvent.InputChanged("5"))
        advanceTimeBy(100)
        vm.handleEvent(PracticeTradeEvent.InputChanged("50"))
        advanceTimeBy(100)
        vm.handleEvent(PracticeTradeEvent.InputChanged("500"))
        advanceUntilIdle()

        assertThat(repository.previews).containsExactly(OrderRequest.Buy("JNJ", 50_000))
        assertThat(vm.sheet.hint).isEqualTo(TradeHint.BuyEstimate("1.99", usd(25_120)))
        assertThat(vm.sheet.button).isEqualTo(TradeButtonLabel.Buy(usd(50_000), "JNJ"))
        assertThat(vm.sheet.canSubmit).isTrue()
    }

    @Test
    fun `should not allow placing until the preview for the typed amount is back`() = runTest(testDispatcher) {
        val vm = openSheet()

        vm.handleEvent(PracticeTradeEvent.InputChanged("500"))
        advanceTimeBy(100)

        assertThat(vm.sheet.canSubmit).isFalse()
    }

    @Test
    fun `should say when a queued order fills in a line above the button, not in it`() = runTest(testDispatcher) {
        repository.previewResult = { Either.Right(preview(it, queued = true)) }
        val vm = openSheet()

        type(vm, "500")

        val fillsAt = requireNotNull(preview(OrderRequest.Buy("JNJ", 50_000), queued = true).fillsAt)
        assertThat(vm.sheet.hint).isEqualTo(TradeHint.BuyEstimate("1.99", usd(25_120)))
        assertThat(vm.sheet.button).isEqualTo(TradeButtonLabel.Buy(usd(50_000), "JNJ"))
        assertThat(vm.sheet.closed).isEqualTo(ClosedLine(TradeSide.Buy, atClose = false, day = fillsAt, time = fillsAt))
    }

    @Test
    fun `should show no closed line while the market is open`() = runTest(testDispatcher) {
        val vm = openSheet()

        type(vm, "500")

        assertThat(vm.sheet.closed).isNull()
    }

    @Test
    fun `should show the next opening time before an amount is typed when the US market is closed`() =
        runTest(testDispatcher) {
            val opens = Instant.fromEpochSeconds(1_800_000_000)
            repository.access.value = PracticeAccess(
                isOn = true,
                markets = listOf(usMarket.copy(isOpen = false, nextOpen = opens))
            )
            val vm = openSheet()

            assertThat(vm.sheet.hint).isEqualTo(TradeHint.None)
            assertThat(vm.sheet.closed).isEqualTo(ClosedLine(TradeSide.Buy, atClose = false, day = opens, time = opens))
        }

    @Test
    fun `should drop the closed line once the quote says the order fills now`() = runTest(testDispatcher) {
        val opens = Instant.fromEpochSeconds(1_800_000_000)
        repository.access.value = PracticeAccess(
            isOn = true,
            markets = listOf(usMarket.copy(isOpen = false, nextOpen = opens))
        )
        val vm = openSheet()

        type(vm, "500")

        assertThat(vm.sheet.closed).isNull()
    }

    @Test
    fun `should keep the queued fill time while the next quote loads`() = runTest(testDispatcher) {
        repository.previewResult = { Either.Right(preview(it, queued = true)) }
        val vm = openSheet()
        type(vm, "500")
        val fillsAt = requireNotNull(preview(OrderRequest.Buy("JNJ", 50_000), queued = true).fillsAt)

        vm.handleEvent(PracticeTradeEvent.InputChanged("600"))
        advanceTimeBy(100)

        assertThat(vm.sheet.closed).isEqualTo(ClosedLine(TradeSide.Buy, atClose = false, day = fillsAt, time = fillsAt))
    }

    @Test
    fun `should say NGX fills at the close and leave the time out until the quote is back`() = runTest(testDispatcher) {
        val opens = Instant.fromEpochSeconds(1_800_000_000)
        repository.access.value = PracticeAccess(
            isOn = true,
            markets = listOf(usMarket.copy(market = "NG", isOpen = false, nextOpen = opens, fillsAtClose = true))
        )
        val vm = PracticeTradeViewModel(repository, analyticsLogger)
        backgroundScope.launch { vm.state.collect { } }
        vm.handleEvent(PracticeTradeEvent.Open(TradeRequest("MTNN", "NG", "company")))
        advanceUntilIdle()

        assertThat(vm.sheet.closed).isEqualTo(ClosedLine(TradeSide.Buy, atClose = true, day = opens, time = null))
    }

    @Test
    fun `should flag the amount and block placing when the server says it's more than the cash`() =
        runTest(testDispatcher) {
            repository.previewResult = { Either.Left(PracticeFailure.InsufficientCash(usd(1_000))) }
            val vm = openSheet()

            type(vm, "5000")

            assertThat(vm.sheet.overLimit).isTrue()
            assertThat(vm.sheet.hint).isEqualTo(TradeHint.OverLimit)
            assertThat(vm.sheet.canSubmit).isFalse()
        }

    @Test
    fun `should show the server's minimum when the amount is below it`() = runTest(testDispatcher) {
        repository.previewResult = { Either.Left(PracticeFailure.BelowMinimum(usd(100), null)) }
        val vm = openSheet()

        type(vm, "0.5")

        assertThat(vm.sheet.hint).isEqualTo(TradeHint.BelowMinimum(usd(100)))
        assertThat(vm.sheet.canSubmit).isFalse()
    }

    @Test
    fun `should say it's offline when the preview can't reach the server and still allow placing`() =
        runTest(testDispatcher) {
            repository.previewResult = { Either.Left(Failure.NetworkConnection) }
            val vm = openSheet()

            type(vm, "500")

            assertThat(vm.sheet.notice).isEqualTo(TradeNotice.Offline)
            assertThat(vm.sheet.canSubmit).isTrue()
        }

    @Test
    fun `should close and report what was bought when the order fills`() = runTest(testDispatcher) {
        val vm = openSheet()
        type(vm, "500")

        vm.actions.test {
            vm.handleEvent(PracticeTradeEvent.Submit)
            advanceUntilIdle()

            assertThat(awaitItem()).isEqualTo(PracticeTradeAction.Done(TradeOutcome.Bought("1.990445", "JNJ")))
        }
        assertThat(vm.state.value.sheet).isNull()
        verify {
            analyticsLogger.logEvent(
                EVENT_PRACTICE_ORDER_PLACED,
                mapOf(
                    "ticker" to "JNJ",
                    "market" to "US",
                    "side" to "buy",
                    "status" to "filled",
                    "source" to "company",
                    "first_trade" to true,
                    "amount_usd" to 500.0
                )
            )
        }
    }

    @Test
    fun `should report a queued order with when it fills`() = runTest(testDispatcher) {
        repository.placeResult = { Either.Right(PlacedOrder(order(it, OrderStatus.Queued), null)) }
        val vm = openSheet()
        type(vm, "500")

        vm.actions.test {
            vm.handleEvent(PracticeTradeEvent.Submit)
            advanceUntilIdle()

            val fillsAt = order(OrderRequest.Buy("JNJ", 50_000), OrderStatus.Queued).fillsAt
            assertThat(awaitItem()).isEqualTo(PracticeTradeAction.Done(TradeOutcome.Queued(TradeSide.Buy, fillsAt)))
        }
    }

    @Test
    fun `should reuse the idempotency key when retrying the same order`() = runTest(testDispatcher) {
        repository.placeResult = { Either.Left(Failure.NetworkConnection) }
        val vm = openSheet()
        type(vm, "500")

        vm.handleEvent(PracticeTradeEvent.Submit)
        advanceUntilIdle()
        assertThat(vm.sheet.notice).isEqualTo(TradeNotice.Offline)
        assertThat(vm.sheet.placing).isFalse()

        vm.handleEvent(PracticeTradeEvent.Submit)
        advanceUntilIdle()

        assertThat(repository.placed).hasSize(2)
        assertThat(repository.placed[0].key).isEqualTo(repository.placed[1].key)
    }

    private val dividends = PracticeReason("dividends", "Dividends")
    private val growth = PracticeReason("growth", "Long-term growth")

    private fun offerReasons() = repository.access.update { it.copy(buyReasons = listOf(dividends, growth)) }

    private val PracticeTradeViewModel.pickedReasons get() = sheet.reasons.filter { it.selected }.map { it.id }

    @Test
    fun `should send the picked reason without asking for another preview`() = runTest(testDispatcher) {
        offerReasons()
        repository.placeResult = { request ->
            Either.Right(filled(request).let { it.copy(order = it.order.copy(reason = growth)) })
        }
        val vm = openSheet()
        type(vm, "500")

        vm.handleEvent(PracticeTradeEvent.ToggleReason("dividends"))
        vm.handleEvent(PracticeTradeEvent.ToggleReason("growth"))
        advanceUntilIdle()
        assertThat(vm.pickedReasons).containsExactly("growth")
        assertThat(vm.sheet.canSubmit).isTrue()

        vm.handleEvent(PracticeTradeEvent.Submit)
        advanceUntilIdle()

        assertThat(repository.previews).containsExactly(OrderRequest.Buy("JNJ", 50_000))
        assertThat(repository.placed.single().request).isEqualTo(OrderRequest.Buy("JNJ", 50_000, "growth"))
        verify {
            analyticsLogger.logEvent(EVENT_PRACTICE_ORDER_PLACED, match { it["reason_id"] == "growth" })
        }
    }

    @Test
    fun `should buy without a reason when the picked one is tapped again`() = runTest(testDispatcher) {
        offerReasons()
        val vm = openSheet()
        type(vm, "500")
        vm.handleEvent(PracticeTradeEvent.ToggleReason("dividends"))
        vm.handleEvent(PracticeTradeEvent.ToggleReason("dividends"))
        advanceUntilIdle()

        assertThat(vm.pickedReasons).isEmpty()
        vm.handleEvent(PracticeTradeEvent.Submit)
        advanceUntilIdle()
        assertThat(repository.placed.single().request).isEqualTo(OrderRequest.Buy("JNJ", 50_000))
    }

    @Test
    fun `should not ask why when selling`() = runTest(testDispatcher) {
        offerReasons()
        repository.account.value = account(holdings = listOf(holding("JNJ", "5")))
        val vm = openSheet()
        assertThat(vm.sheet.reasons).hasSize(2)

        vm.handleEvent(PracticeTradeEvent.SelectSide(TradeSide.Sell))
        advanceUntilIdle()

        assertThat(vm.sheet.reasons).isEmpty()
    }

    @Test
    fun `should not ask again when the shares or a waiting buy already have a reason`() = runTest(testDispatcher) {
        offerReasons()
        repository.account.value = account(holdings = listOf(holding("JNJ", "5").copy(reason = dividends)))
        assertThat(openSheet().sheet.reasons).isEmpty()

        val waiting = order(OrderRequest.Buy("JNJ", 50_000), OrderStatus.Queued).copy(reason = dividends)
        repository.account.value = account(openOrders = listOf(waiting))
        assertThat(openSheet().sheet.reasons).isEmpty()
    }

    @Test
    fun `should stop asking when the refreshed account already has a reason`() = runTest(testDispatcher) {
        offerReasons()
        val vm = openSheet()
        type(vm, "500")
        vm.handleEvent(PracticeTradeEvent.ToggleReason("growth"))
        advanceUntilIdle()

        repository.account.value = account(holdings = listOf(holding("JNJ", "5").copy(reason = dividends)))
        advanceUntilIdle()
        assertThat(vm.sheet.reasons).isEmpty()

        vm.handleEvent(PracticeTradeEvent.Submit)
        advanceUntilIdle()
        assertThat(repository.placed.single().request).isEqualTo(OrderRequest.Buy("JNJ", 50_000))
    }

    @Test
    fun `should keep the same key when only the reason changes after a failed buy`() = runTest(testDispatcher) {
        offerReasons()
        repository.placeResult = { Either.Left(Failure.NetworkConnection) }
        val vm = openSheet()
        type(vm, "500")
        vm.handleEvent(PracticeTradeEvent.Submit)
        advanceUntilIdle()

        vm.handleEvent(PracticeTradeEvent.ToggleReason("dividends"))
        vm.handleEvent(PracticeTradeEvent.Submit)
        advanceUntilIdle()

        assertThat(repository.placed[0].key).isEqualTo(repository.placed[1].key)
    }

    @Test
    fun `should use a new idempotency key once the order changes`() = runTest(testDispatcher) {
        repository.placeResult = { Either.Left(Failure.ServerError) }
        val vm = openSheet()
        type(vm, "500")
        vm.handleEvent(PracticeTradeEvent.Submit)
        advanceUntilIdle()

        type(vm, "100")
        vm.handleEvent(PracticeTradeEvent.Submit)
        advanceUntilIdle()

        assertThat(repository.placed.map { it.request })
            .containsExactly(OrderRequest.Buy("JNJ", 50_000), OrderRequest.Buy("JNJ", 10_000))
        assertThat(repository.placed[0].key).isNotEqualTo(repository.placed[1].key)
    }

    @Test
    fun `should say nothing was bought when the order fails`() = runTest(testDispatcher) {
        repository.placeResult = { Either.Left(Failure.ServerError) }
        val vm = openSheet()
        type(vm, "500")

        vm.handleEvent(PracticeTradeEvent.Submit)
        advanceUntilIdle()

        assertThat(vm.sheet.notice).isEqualTo(TradeNotice.Failed)
        verify {
            analyticsLogger.logEvent(
                EVENT_PRACTICE_TRADE_FAILED,
                mapOf("ticker" to "JNJ", "market" to "US", "side" to "buy", "reason" to "server_error")
            )
        }
    }

    @Test
    fun `should sell every share when the shown amount is typed`() = runTest(testDispatcher) {
        repository.account.value = account(holdings = listOf(holding("JNJ", "5.9512")))
        val vm = openSheetOnSell()

        type(vm, "5.95")

        assertThat(repository.previews).containsExactly(OrderRequest.Sell("JNJ", "5.9512"))
        assertThat(vm.sheet.button).isEqualTo(TradeButtonLabel.Sell("5.95", "JNJ"))
    }

    @Test
    fun `should sell every share when the shown amount is typed on a German phone`() = runTest(testDispatcher) {
        val before = Locale.getDefault()
        Locale.setDefault(Locale.GERMANY)
        try {
            repository.account.value = account(holdings = listOf(holding("JNJ", "1200.5")))
            val vm = openSheetOnSell()

            type(vm, "1200,5")

            assertThat(repository.previews).containsExactly(OrderRequest.Sell("JNJ", "1200.5"))
        } finally {
            Locale.setDefault(before)
        }
    }

    @Test
    fun `should keep what was typed on each side when switching sides`() = runTest(testDispatcher) {
        repository.account.value = account(holdings = listOf(holding("JNJ", "2")))
        val vm = openSheetOnSell()
        type(vm, "1")

        vm.handleEvent(PracticeTradeEvent.SelectSide(TradeSide.Buy))
        advanceUntilIdle()

        assertThat(vm.sheet.side).isEqualTo(TradeSide.Buy)
        assertThat(vm.sheet.input).isEmpty()
        assertThat(vm.sheet.hint).isEqualTo(TradeHint.PerShare(usd(25_000)))

        type(vm, "50")
        vm.handleEvent(PracticeTradeEvent.SelectSide(TradeSide.Sell))
        advanceUntilIdle()

        assertThat(vm.sheet.input).isEqualTo("1")
        assertThat(repository.previews.last()).isEqualTo(OrderRequest.Sell("JNJ", "1"))

        vm.handleEvent(PracticeTradeEvent.SelectSide(TradeSide.Buy))
        advanceUntilIdle()

        assertThat(vm.sheet.input).isEqualTo("50")
        assertThat(repository.previews.last()).isEqualTo(OrderRequest.Buy("JNJ", 5_000))
    }

    @Test
    fun `should offer quick amounts and grey out the ones above the cash`() = runTest(testDispatcher) {
        repository.account.value = account(cash = 20_000)
        val vm = openSheet()

        val quick = vm.sheet.quickAmounts
        assertThat(quick.map { it.amount }).containsExactly(usd(5_000), usd(10_000), usd(50_000), usd(20_000))
        assertThat(quick.map { it.enabled }).containsExactly(true, true, false, true)
        assertThat(quick.last().isMax).isTrue()
        assertThat(quick.last().input).isEqualTo("200")
    }

    @Test
    fun `should mark the quick amount that matches what was typed`() = runTest(testDispatcher) {
        val vm = openSheet()

        type(vm, "100")

        assertThat(vm.sheet.quickAmounts.filter { it.selected }.map { it.amount }).containsExactly(Money(10_000, "USD"))
    }

    @Test
    fun `should use a new key after the server returns the order as failed`() = runTest(testDispatcher) {
        repository.placeResult = { Either.Right(PlacedOrder(order(it, OrderStatus.Failed), null)) }
        val vm = openSheet()
        type(vm, "500")

        vm.handleEvent(PracticeTradeEvent.Submit)
        advanceUntilIdle()
        assertThat(vm.sheet.notice).isEqualTo(TradeNotice.Failed)
        vm.handleEvent(PracticeTradeEvent.Submit)
        advanceUntilIdle()

        assertThat(repository.placed[0].key).isNotEqualTo(repository.placed[1].key)
    }

    @Test
    fun `should report an accepted order whose details can't be read as placed`() = runTest(testDispatcher) {
        repository.placeResult = { Either.Left(Failure.DataError) }
        val vm = openSheet()
        type(vm, "500")

        vm.actions.test {
            vm.handleEvent(PracticeTradeEvent.Submit)
            advanceUntilIdle()

            assertThat(awaitItem()).isEqualTo(PracticeTradeAction.Done(TradeOutcome.Placed))
        }
    }

    @Test
    fun `should report a filled order without fill details as placed`() = runTest(testDispatcher) {
        repository.placeResult = { Either.Right(PlacedOrder(order(it, OrderStatus.Filled), null)) }
        val vm = openSheet()
        type(vm, "500")

        vm.actions.test {
            vm.handleEvent(PracticeTradeEvent.Submit)
            advanceUntilIdle()

            assertThat(awaitItem()).isEqualTo(PracticeTradeAction.Done(TradeOutcome.Placed))
        }
    }

    @Test
    fun `should leave out shares set aside for queued sells`() = runTest(testDispatcher) {
        val held = holding("JNJ", "10").copy(heldShares = "4")
        repository.account.value = account(holdings = listOf(held))
        val vm = openSheetOnSell()

        assertThat(vm.sheet.available).isEqualTo(TradeAvailable.Shares("6"))
        type(vm, "6")
        assertThat(repository.previews).containsExactly(OrderRequest.Sell("JNJ", "6"))
    }

    @Test
    fun `should keep the preview when the account changes while it loads`() = runTest(testDispatcher) {
        repository.account.value = account(holdings = listOf(holding("JNJ", "2.5")))
        val vm = openSheetOnSell()

        vm.handleEvent(PracticeTradeEvent.InputChanged("2.5"))
        repository.account.value = account(holdings = listOf(holding("JNJ", "3")))
        advanceUntilIdle()

        assertThat(vm.sheet.canSubmit).isTrue()
    }

    @Test
    fun `should pass on the real money question with the finished trade`() = runTest(testDispatcher) {
        val ask = RealMoneyAsk(listOf(RealMoneyMarket("other", "Somewhere else", emptyList())))
        repository.placeResult = { Either.Right(filled(it).copy(realMoneyAsk = ask)) }
        val vm = openSheet()
        type(vm, "500")

        vm.actions.test {
            vm.handleEvent(PracticeTradeEvent.Submit)
            advanceUntilIdle()

            assertThat((awaitItem() as PracticeTradeAction.Done).realMoney).isEqualTo(RealMoneyPrompt("o1", ask))
        }
    }
}
