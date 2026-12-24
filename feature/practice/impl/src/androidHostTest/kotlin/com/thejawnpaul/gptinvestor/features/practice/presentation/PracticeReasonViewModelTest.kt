package com.thejawnpaul.gptinvestor.features.practice.presentation

import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeFailure
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeReason
import com.thejawnpaul.gptinvestor.features.practice.presentation.FakePracticeRepository.Companion.account
import com.thejawnpaul.gptinvestor.features.practice.presentation.FakePracticeRepository.Companion.holding
import com.thejawnpaul.gptinvestor.features.practice.presentation.FakePracticeRepository.SavedReason
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.TradeNotice
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.EVENT_PRACTICE_REASON_SAVED
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeReasonEvent
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeReasonViewModel
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.update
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
class PracticeReasonViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repository = FakePracticeRepository()
    private val analyticsLogger: AnalyticsLogger = mockk(relaxed = true)
    private val dividends = PracticeReason("dividends", "Dividends")
    private val growth = PracticeReason("growth", "Long-term growth")

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository.access.update { it.copy(buyReasons = listOf(dividends, growth)) }
        repository.account.value = account(holdings = listOf(holding("JNJ", "2").copy(reason = dividends)))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.open(ticker: String = "JNJ"): PracticeReasonViewModel {
        val vm = PracticeReasonViewModel(repository, analyticsLogger)
        backgroundScope.launch { vm.state.collect { } }
        send(vm, PracticeReasonEvent.Open(ticker))
        return vm
    }

    private fun TestScope.send(vm: PracticeReasonViewModel, event: PracticeReasonEvent) {
        vm.handleEvent(event)
        advanceUntilIdle()
    }

    private val PracticeReasonViewModel.sheet get() = requireNotNull(state.value.sheet)

    private val PracticeReasonViewModel.picked get() = sheet.reasons.filter { it.selected }.map { it.id }

    @Test
    fun `should open on the saved reason with nothing to save`() = runTest(testDispatcher) {
        val vm = open()

        assertThat(vm.picked).containsExactly("dividends")
        assertThat(vm.sheet.canSave).isFalse()
    }

    @Test
    fun `should not open for a stock that isn't held`() = runTest(testDispatcher) {
        assertThat(open("AAPL").state.value.sheet).isNull()
    }

    @Test
    fun `should save another reason and close`() = runTest(testDispatcher) {
        val vm = open()
        send(vm, PracticeReasonEvent.Toggle("growth"))
        assertThat(vm.sheet.canSave).isTrue()

        send(vm, PracticeReasonEvent.Save)

        assertThat(repository.savedReasons).containsExactly(SavedReason("JNJ", "growth"))
        assertThat(vm.state.value.sheet).isNull()
        verify {
            analyticsLogger.logEvent(EVENT_PRACTICE_REASON_SAVED, mapOf("ticker" to "JNJ", "reason_id" to "growth"))
        }
    }

    @Test
    fun `should clear the reason when the picked one is tapped again`() = runTest(testDispatcher) {
        val vm = open()
        send(vm, PracticeReasonEvent.Toggle("dividends"))
        send(vm, PracticeReasonEvent.Save)

        assertThat(repository.savedReasons).containsExactly(SavedReason("JNJ", null))
    }

    @Test
    fun `should close when the account goes away`() = runTest(testDispatcher) {
        val vm = open()
        repository.account.value = null
        advanceUntilIdle()

        assertThat(vm.state.value.sheet).isNull()
    }

    @Test
    fun `should close when the shares turn out to be sold`() = runTest(testDispatcher) {
        repository.reasonResult = Either.Left(PracticeFailure.NotFound)
        repository.refreshResult = { Either.Right(account().also { repository.account.value = it }) }
        val vm = open()
        send(vm, PracticeReasonEvent.Toggle("growth"))
        send(vm, PracticeReasonEvent.Save)

        assertThat(vm.state.value.sheet).isNull()
    }

    @Test
    fun `should keep the pick and say why when saving fails`() = runTest(testDispatcher) {
        repository.reasonResult = Either.Left(Failure.NetworkConnection)
        val vm = open()
        send(vm, PracticeReasonEvent.Toggle("growth"))
        send(vm, PracticeReasonEvent.Save)

        assertThat(vm.sheet.notice).isEqualTo(TradeNotice.Offline)
        assertThat(vm.picked).containsExactly("growth")
        assertThat(vm.sheet.canSave).isTrue()
        verify(exactly = 0) { analyticsLogger.logEvent(any(), any()) }
    }
}
