package com.thejawnpaul.gptinvestor.features.practice.presentation

import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.features.practice.domain.model.CirclesOption
import com.thejawnpaul.gptinvestor.features.practice.domain.model.CirclesQuestion
import com.thejawnpaul.gptinvestor.features.practice.presentation.FakePracticeRepository.Companion.account
import com.thejawnpaul.gptinvestor.features.practice.presentation.FakePracticeRepository.Companion.holding
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.CirclesSheetUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.TradeNotice
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.CirclesQuestionEvent
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.CirclesQuestionViewModel
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.EVENT_CIRCLE_INTEREST_DISMISSED
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.EVENT_CIRCLE_INTEREST_SHOWN
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.EVENT_CIRCLE_INTEREST_TAPPED
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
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
class CirclesQuestionViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repository = FakePracticeRepository()
    private val analyticsLogger: AnalyticsLogger = mockk(relaxed = true)
    private val question =
        CirclesQuestion(listOf(CirclesOption("friends", "Friends"), CirclesOption("family", "Family")))

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository.account.value = account(holdings = listOf(holding("JNJ", "2"))).copy(circlesQuestion = question)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.start(): CirclesQuestionViewModel {
        val vm = CirclesQuestionViewModel(repository, analyticsLogger)
        backgroundScope.launch { vm.state.collect { } }
        advanceUntilIdle()
        return vm
    }

    private fun TestScope.send(vm: CirclesQuestionViewModel, event: CirclesQuestionEvent) {
        vm.handleEvent(event)
        advanceUntilIdle()
    }

    private fun verifyLogged(event: String, times: Int) =
        verify(exactly = times) { analyticsLogger.logEvent(event, emptyMap()) }

    @Test
    fun `should show the card only while the server asks`() = runTest(testDispatcher) {
        val vm = start()
        assertThat(vm.state.value.showCard).isTrue()

        repository.account.value = account(holdings = listOf(holding("JNJ", "2")))
        advanceUntilIdle()

        assertThat(vm.state.value.showCard).isFalse()
    }

    @Test
    fun `should save on tap, thank them and remove the card`() = runTest(testDispatcher) {
        val vm = start()
        send(vm, CirclesQuestionEvent.Open)
        assertThat(vm.state.value.sheet).isEqualTo(CirclesSheetUi.Question(question.options))

        send(vm, CirclesQuestionEvent.Choose("family"))

        assertThat(repository.circlesAnswers).containsExactly("family")
        assertThat(vm.state.value.sheet).isEqualTo(CirclesSheetUi.Thanks)
        assertThat(vm.state.value.showCard).isFalse()

        send(vm, CirclesQuestionEvent.Dismiss)

        assertThat(repository.circlesAnswers).hasSize(1)
        assertThat(vm.state.value.sheet).isNull()
        verifyLogged(EVENT_CIRCLE_INTEREST_TAPPED, times = 1)
        verifyLogged(EVENT_CIRCLE_INTEREST_DISMISSED, times = 0)
    }

    @Test
    fun `should keep the card and send nothing when closed without an answer`() = runTest(testDispatcher) {
        val vm = start()
        send(vm, CirclesQuestionEvent.Open)
        send(vm, CirclesQuestionEvent.Dismiss)

        assertThat(repository.circlesAnswers).isEmpty()
        assertThat(vm.state.value.showCard).isTrue()
        verifyLogged(EVENT_CIRCLE_INTEREST_DISMISSED, times = 1)
    }

    @Test
    fun `should say why saving failed and let them pick again`() = runTest(testDispatcher) {
        repository.circlesResult = { Either.Left(Failure.NetworkConnection) }
        val vm = start()
        send(vm, CirclesQuestionEvent.Open)
        send(vm, CirclesQuestionEvent.Choose("friends"))

        assertThat(vm.state.value.sheet)
            .isEqualTo(CirclesSheetUi.Question(question.options, notice = TradeNotice.Offline))
        assertThat(vm.state.value.showCard).isTrue()

        repository.circlesResult = { Either.Right(Unit) }
        send(vm, CirclesQuestionEvent.Choose("friends"))

        assertThat(vm.state.value.sheet).isEqualTo(CirclesSheetUi.Thanks)
    }

    @Test
    fun `should ignore other taps while saving and stay closed if dismissed`() = runTest(testDispatcher) {
        val reply = CompletableDeferred<Either<Failure, Unit>>()
        repository.circlesResult = { reply.await() }
        val vm = start()
        send(vm, CirclesQuestionEvent.Open)
        send(vm, CirclesQuestionEvent.Choose("friends"))
        send(vm, CirclesQuestionEvent.Choose("family"))
        assertThat((vm.state.value.sheet as CirclesSheetUi.Question).savingId).isEqualTo("friends")

        send(vm, CirclesQuestionEvent.Dismiss)
        reply.complete(Either.Right(Unit))
        advanceUntilIdle()

        assertThat(repository.circlesAnswers).containsExactly("friends")
        assertThat(vm.state.value.sheet).isNull()
        verifyLogged(EVENT_CIRCLE_INTEREST_DISMISSED, times = 0)
    }

    @Test
    fun `should pick up the same save when reopened, and say if it failed`() = runTest(testDispatcher) {
        val reply = CompletableDeferred<Either<Failure, Unit>>()
        repository.circlesResult = { reply.await() }
        val vm = start()
        send(vm, CirclesQuestionEvent.Open)
        send(vm, CirclesQuestionEvent.Choose("friends"))
        send(vm, CirclesQuestionEvent.Dismiss)
        send(vm, CirclesQuestionEvent.Open)
        send(vm, CirclesQuestionEvent.Choose("family"))
        assertThat((vm.state.value.sheet as CirclesSheetUi.Question).savingId).isEqualTo("friends")

        send(vm, CirclesQuestionEvent.Dismiss)
        reply.complete(Either.Left(Failure.ServerError))
        advanceUntilIdle()
        assertThat(vm.state.value.sheet).isNull()
        send(vm, CirclesQuestionEvent.Open)

        assertThat(repository.circlesAnswers).containsExactly("friends")
        assertThat(vm.state.value.sheet)
            .isEqualTo(CirclesSheetUi.Question(question.options, notice = TradeNotice.Failed))
    }

    @Test
    fun `should count the card as shown once`() = runTest(testDispatcher) {
        val vm = start()
        send(vm, CirclesQuestionEvent.CardShown)
        send(vm, CirclesQuestionEvent.CardShown)

        verifyLogged(EVENT_CIRCLE_INTEREST_SHOWN, times = 1)
    }

    @Test
    fun `should close when the account goes away`() = runTest(testDispatcher) {
        val vm = start()
        send(vm, CirclesQuestionEvent.Open)
        repository.account.value = null
        advanceUntilIdle()

        assertThat(vm.state.value.sheet).isNull()
    }
}
