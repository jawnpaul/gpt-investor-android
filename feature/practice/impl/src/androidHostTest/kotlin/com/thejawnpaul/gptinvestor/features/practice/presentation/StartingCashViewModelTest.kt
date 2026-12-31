package com.thejawnpaul.gptinvestor.features.practice.presentation

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.features.practice.domain.TradeRequest
import com.thejawnpaul.gptinvestor.features.practice.domain.model.StartingCashChoice
import com.thejawnpaul.gptinvestor.features.practice.presentation.FakePracticeRepository.Companion.account
import com.thejawnpaul.gptinvestor.features.practice.presentation.FakePracticeRepository.Companion.usd
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.TradeNotice
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.nearest
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.EVENT_PRACTICE_CASH_PICKED
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.StartingCashEvent
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.StartingCashViewModel
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StartingCashViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repository = FakePracticeRepository()
    private val analyticsLogger: AnalyticsLogger = mockk(relaxed = true)
    private val request = TradeRequest("JNJ", "US", "company")
    private val choice = StartingCashChoice(
        min = usd(50_000),
        max = usd(1_000_000),
        step = usd(10_000),
        suggested = usd(100_000),
        quickPicks = listOf(usd(50_000), usd(1_000_000))
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository.account.value = account().copy(startingCashChoice = choice)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = StartingCashViewModel(repository, analyticsLogger)

    @Test
    fun `should go straight to the trade when there is nothing to pick`() = runTest(testDispatcher) {
        repository.account.value = account()
        val vm = viewModel()

        vm.trades.test {
            vm.handleEvent(StartingCashEvent.Open(request))
            assertThat(awaitItem()).isEqualTo(request)
        }
        assertThat(vm.state.value).isNull()
    }

    @Test
    fun `should save the picked amount once, then open the trade`() = runTest(testDispatcher) {
        val vm = viewModel()
        vm.handleEvent(StartingCashEvent.Open(request))
        advanceUntilIdle()
        assertThat(vm.state.value?.amount).isEqualTo(usd(100_000))

        vm.trades.test {
            vm.handleEvent(StartingCashEvent.Move(231_000))
            repeat(2) { vm.handleEvent(StartingCashEvent.Start) }
            assertThat(awaitItem()).isEqualTo(request)
        }

        assertThat(repository.pickedCash).containsExactly(usd(230_000))
        assertThat(vm.state.value).isNull()
        verify {
            analyticsLogger.logEvent(
                EVENT_PRACTICE_CASH_PICKED,
                mapOf("ticker" to "JNJ", "source" to "company", "amount_usd" to 2300.0)
            )
        }
    }

    @Test
    fun `should keep the sheet and say why when saving fails`() = runTest(testDispatcher) {
        val vm = viewModel()
        vm.handleEvent(StartingCashEvent.Open(request))
        advanceUntilIdle()

        repository.pickCashResult = Either.Left(Failure.NetworkConnection)
        vm.handleEvent(StartingCashEvent.Start)
        advanceUntilIdle()
        assertThat(vm.state.value?.notice).isEqualTo(TradeNotice.Offline)
        assertThat(vm.state.value?.saving).isFalse()

        repository.pickCashResult = Either.Left(Failure.ServerError)
        vm.handleEvent(StartingCashEvent.Start)
        advanceUntilIdle()
        assertThat(vm.state.value?.notice).isEqualTo(TradeNotice.Failed)
    }

    @Test
    fun `should carry on when the amount was already picked elsewhere`() = runTest(testDispatcher) {
        val vm = viewModel()
        vm.handleEvent(StartingCashEvent.Open(request))
        advanceUntilIdle()
        repository.pickCashResult = Either.Left(Failure.ServerError)
        repository.refreshResult = { Either.Right(account()) }

        vm.trades.test {
            vm.handleEvent(StartingCashEvent.Start)
            assertThat(awaitItem()).isEqualTo(request)
        }
    }

    @Test
    fun `should not open the trade when the sheet is closed`() = runTest(testDispatcher) {
        val vm = viewModel()
        vm.handleEvent(StartingCashEvent.Open(request))
        advanceUntilIdle()

        vm.trades.test {
            vm.handleEvent(StartingCashEvent.Dismiss)
            advanceUntilIdle()
            expectNoEvents()
        }
        assertThat(vm.state.value).isNull()
        assertThat(repository.pickedCash).isEmpty()
    }

    @Test
    fun `should not open the trade when the sheet is closed while saving`() = runTest(testDispatcher) {
        val vm = viewModel()
        vm.handleEvent(StartingCashEvent.Open(request))
        advanceUntilIdle()

        vm.trades.test {
            vm.handleEvent(StartingCashEvent.Start)
            vm.handleEvent(StartingCashEvent.Dismiss)
            assertThat(vm.state.value).isNull()
            advanceUntilIdle()
            expectNoEvents()
        }
        assertThat(repository.pickedCash).hasSize(1)
    }

    @Test
    fun `should not skip the choice when the account can't load`() = runTest(testDispatcher) {
        repository.account.value = null
        repository.refreshResult = { Either.Left(Failure.NetworkConnection) }
        val vm = viewModel()

        vm.trades.test {
            vm.handleEvent(StartingCashEvent.Open(request))
            advanceUntilIdle()
            expectNoEvents()
        }
        assertThat(vm.state.value).isNull()
    }

    @Test
    fun `should snap to whole steps inside the range`() {
        assertThat(choice.nearest(234_999)).isEqualTo(usd(230_000))
        assertThat(choice.nearest(235_000)).isEqualTo(usd(240_000))
        assertThat(choice.nearest(0)).isEqualTo(usd(50_000))
        assertThat(choice.nearest(9_000_000)).isEqualTo(usd(1_000_000))
    }
}
