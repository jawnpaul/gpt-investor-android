package com.thejawnpaul.gptinvestor.features.practice.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.features.practice.domain.model.Benchmark
import com.thejawnpaul.gptinvestor.features.practice.domain.model.CheckIn
import com.thejawnpaul.gptinvestor.features.practice.domain.model.CheckInAnswer
import com.thejawnpaul.gptinvestor.features.practice.domain.model.CheckInStatus
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeFailure
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeReason
import com.thejawnpaul.gptinvestor.features.practice.presentation.FakePracticeRepository.Companion.account
import com.thejawnpaul.gptinvestor.features.practice.presentation.FakePracticeRepository.Companion.holding
import com.thejawnpaul.gptinvestor.features.practice.presentation.FakePracticeRepository.Companion.usd
import com.thejawnpaul.gptinvestor.features.practice.presentation.FakePracticeRepository.SavedCheckIn
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.CheckInStep
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.PracticeCheckInUiState
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.TradeNotice
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.EVENT_PRACTICE_CHECK_IN_ANSWERED
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeCheckInAction
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeCheckInEvent
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeCheckInViewModel
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PracticeCheckInViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repository = FakePracticeRepository()
    private val analyticsLogger: AnalyticsLogger = mockk(relaxed = true)
    private val dividends = PracticeReason("dividends", "Dividends")
    private val growth = PracticeReason("growth", "Long-term growth")
    private val due = CheckIn(
        ticker = "JNJ",
        name = "Johnson & Johnson",
        market = "US",
        status = CheckInStatus.Due,
        value = usd(51_625),
        gainPct = 3.25,
        benchmark = Benchmark("S&P 500", 1.9),
        reason = dividends,
        answer = null
    )
    private val actions = mutableListOf<PracticeCheckInAction>()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository.access.update { it.copy(buyReasons = listOf(dividends, growth)) }
        repository.checkInAnswerResult = { saved ->
            val reason = listOf(dividends, growth).firstOrNull { it.id == saved.reasonId } ?: due.reason
            Either.Right(due.copy(status = CheckInStatus.Answered, answer = saved.answer, reason = reason))
        }
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.open(result: Either<Failure, CheckIn> = Either.Right(due)): PracticeCheckInViewModel {
        repository.checkInResult = { result }
        val handle = SavedStateHandle(mapOf("ticker" to "JNJ", "source" to "portfolio"))
        val vm = PracticeCheckInViewModel(handle, repository, analyticsLogger)
        backgroundScope.launch { vm.state.collect { } }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.actions.collect { actions += it } }
        advanceUntilIdle()
        return vm
    }

    private fun TestScope.send(vm: PracticeCheckInViewModel, event: PracticeCheckInEvent) {
        vm.handleEvent(event)
        advanceUntilIdle()
    }

    private val PracticeCheckInViewModel.review get() = state.value as PracticeCheckInUiState.Review

    private val PracticeCheckInViewModel.question get() = review.step as CheckInStep.Question

    @Test
    fun `should ask whether the reason is still true`() = runTest(testDispatcher) {
        val vm = open()

        assertThat(vm.review.reason).isEqualTo("Dividends")
        assertThat(vm.review.performance.benchmark).isEqualTo(Benchmark("S&P 500", 1.9))
        assertThat(vm.review.performance.returnInDollars).isFalse()
        assertThat(vm.question).isEqualTo(CheckInStep.Question(null, enabled = true, showDownNote = false))
    }

    @Test
    fun `should not end the title with two full stops`() = runTest(testDispatcher) {
        assertThat(open(Either.Right(due.copy(name = "Apple Inc."))).review.name).isEqualTo("Apple Inc")
    }

    @Test
    fun `should explain a down month but not a flat one`() = runTest(testDispatcher) {
        assertThat(open(Either.Right(due.copy(gainPct = -6.8))).question.showDownNote).isTrue()
        assertThat(open(Either.Right(due.copy(gainPct = -0.001))).question.showDownNote).isFalse()
    }

    @Test
    fun `should say returns are in dollars for a stock priced in another currency`() = runTest(testDispatcher) {
        val vm = open(Either.Right(due.copy(market = "NG", benchmark = null)))

        assertThat(vm.review.performance.returnInDollars).isTrue()
        assertThat(vm.review.performance.benchmark).isNull()
    }

    @Test
    fun `should thank for still true only once it's saved`() = runTest(testDispatcher) {
        val reply = CompletableDeferred<Either<Failure, CheckIn>>()
        repository.checkInAnswerResult = { reply.await() }
        val vm = open()

        send(vm, PracticeCheckInEvent.Answer(CheckInAnswer.StillTrue))
        send(vm, PracticeCheckInEvent.Answer(CheckInAnswer.NotSure))
        assertThat(vm.question.enabled).isFalse()
        assertThat(vm.question.selected).isEqualTo(CheckInAnswer.StillTrue)

        reply.complete(Either.Right(due.copy(status = CheckInStatus.Answered, answer = CheckInAnswer.StillTrue)))
        advanceUntilIdle()

        assertThat(vm.review.step).isEqualTo(CheckInStep.StillTrue)
        assertThat(repository.checkInAnswers).containsExactly(SavedCheckIn("JNJ", CheckInAnswer.StillTrue, null))
        verify {
            analyticsLogger.logEvent(
                EVENT_PRACTICE_CHECK_IN_ANSWERED,
                mapOf(
                    "ticker" to "JNJ",
                    "source" to "portfolio",
                    "answer" to "still_true",
                    "reason_id" to "dividends"
                )
            )
        }
    }

    @Test
    fun `should save not sure, then ask what changed`() = runTest(testDispatcher) {
        val vm = open()

        send(vm, PracticeCheckInEvent.Answer(CheckInAnswer.NotSure))

        assertThat(repository.checkInAnswers).containsExactly(SavedCheckIn("JNJ", CheckInAnswer.NotSure, null))
        assertThat(actions).containsExactly(PracticeCheckInAction.AskWhatChanged("JNJ", "Johnson & Johnson"))
        assertThat(vm.question.selected).isEqualTo(CheckInAnswer.NotSure)
    }

    @Test
    fun `should keep the question when an answer isn't saved`() = runTest(testDispatcher) {
        repository.checkInAnswerResult = { Either.Left(Failure.NetworkConnection) }
        val vm = open()

        send(vm, PracticeCheckInEvent.Answer(CheckInAnswer.NotSure))

        assertThat(vm.review.notice).isEqualTo(TradeNotice.Offline)
        assertThat(vm.question).isEqualTo(CheckInStep.Question(null, enabled = true, showDownNote = false))
        assertThat(actions).containsExactly(PracticeCheckInAction.SaveFailed)
    }

    @Test
    fun `should save a changed reason and close once`() = runTest(testDispatcher) {
        val vm = open()
        send(vm, PracticeCheckInEvent.Answer(CheckInAnswer.Changed))
        assertThat(repository.checkInAnswers).isEmpty()

        val newReason = vm.state.value as PracticeCheckInUiState.NewReason
        assertThat(newReason.picker.reasons.map { it.id }).containsExactly("growth")
        assertThat(newReason.picker.canSave).isFalse()

        send(vm, PracticeCheckInEvent.ToggleReason("growth"))
        send(vm, PracticeCheckInEvent.SaveReason)
        send(vm, PracticeCheckInEvent.Done)

        assertThat(repository.checkInAnswers).containsExactly(SavedCheckIn("JNJ", CheckInAnswer.Changed, "growth"))
        assertThat(actions).containsExactly(PracticeCheckInAction.ReasonSaved)
    }

    @Test
    fun `should go back from the new reason to the question`() = runTest(testDispatcher) {
        val vm = open()
        send(vm, PracticeCheckInEvent.Answer(CheckInAnswer.Changed))
        assertThat(vm.state.value).isInstanceOf(PracticeCheckInUiState.NewReason::class.java)

        send(vm, PracticeCheckInEvent.Back)
        assertThat(vm.question.selected).isNull()
        assertThat(actions).isEmpty()

        send(vm, PracticeCheckInEvent.Back)
        assertThat(actions).containsExactly(PracticeCheckInAction.GoBack)
    }

    @Test
    fun `should ask for a reason when none was given`() = runTest(testDispatcher) {
        val vm = open(Either.Right(due.copy(reason = null)))
        assertThat(vm.review.reason).isNull()

        send(vm, PracticeCheckInEvent.ToggleReason("growth"))
        send(vm, PracticeCheckInEvent.SaveReason)

        assertThat(repository.checkInAnswers)
            .containsExactly(SavedCheckIn("JNJ", CheckInAnswer.ReasonGiven, "growth"))
        assertThat(actions).containsExactly(PracticeCheckInAction.ReasonSaved)
    }

    @Test
    fun `should show an answered check-in without asking again`() = runTest(testDispatcher) {
        val answered = due.copy(status = CheckInStatus.Answered, answer = CheckInAnswer.Changed, reason = growth)

        assertThat(open(Either.Right(answered)).review.step).isEqualTo(CheckInStep.Saved)
    }

    @Test
    fun `should not open anything else while an answer is saving`() = runTest(testDispatcher) {
        val reply = CompletableDeferred<Either<Failure, CheckIn>>()
        repository.checkInAnswerResult = { reply.await() }
        val vm = open()

        send(vm, PracticeCheckInEvent.Answer(CheckInAnswer.NotSure))
        send(vm, PracticeCheckInEvent.AskWhatChanged)
        send(vm, PracticeCheckInEvent.OpenCompany)
        assertThat(actions).isEmpty()

        reply.complete(Either.Right(due.copy(status = CheckInStatus.Answered, answer = CheckInAnswer.NotSure)))
        advanceUntilIdle()

        assertThat(actions).containsExactly(PracticeCheckInAction.AskWhatChanged("JNJ", "Johnson & Johnson"))
    }

    @Test
    fun `should finish saving after leaving, without opening chat`() = runTest(testDispatcher) {
        val reply = CompletableDeferred<Either<Failure, CheckIn>>()
        repository.checkInAnswerResult = { reply.await() }
        val vm = open()
        send(vm, PracticeCheckInEvent.Answer(CheckInAnswer.NotSure))

        send(vm, PracticeCheckInEvent.Back)
        vm.viewModelScope.cancel()
        reply.complete(Either.Right(due.copy(status = CheckInStatus.Answered, answer = CheckInAnswer.NotSure)))
        advanceUntilIdle()

        assertThat(actions).containsExactly(PracticeCheckInAction.GoBack)
        verify { analyticsLogger.logEvent(EVENT_PRACTICE_CHECK_IN_ANSWERED, any()) }
    }

    @Test
    fun `should need the list of reasons only to pick one`() = runTest(testDispatcher) {
        repository.access.update { it.copy(buyReasons = emptyList()) }
        val vm = open()

        send(vm, PracticeCheckInEvent.Answer(CheckInAnswer.Changed))
        assertThat(vm.question.enabled).isTrue()
        assertThat(vm.review.notice).isEqualTo(TradeNotice.Failed)

        send(vm, PracticeCheckInEvent.Answer(CheckInAnswer.StillTrue))
        assertThat(vm.review.step).isEqualTo(CheckInStep.StillTrue)
        assertThat(open(Either.Right(due.copy(reason = null))).state.value).isEqualTo(PracticeCheckInUiState.Error)
    }

    @Test
    fun `should show a reason changed on the company page`() = runTest(testDispatcher) {
        repository.account.value = account(holdings = listOf(holding("JNJ", "2").copy(reason = dividends)))
        val vm = open()
        send(vm, PracticeCheckInEvent.Answer(CheckInAnswer.Changed))

        repository.account.value = account(holdings = listOf(holding("JNJ", "2").copy(reason = growth)))
        advanceUntilIdle()

        assertThat(vm.review.reason).isEqualTo("Long-term growth")
    }

    @Test
    fun `should open the company when there's no check-in to answer`() = runTest(testDispatcher) {
        open(Either.Right(due.copy(status = CheckInStatus.Upcoming)))
        open(Either.Left(PracticeFailure.NotFound))

        assertThat(actions).containsExactly(
            PracticeCheckInAction.NoCheckIn("JNJ"),
            PracticeCheckInAction.NoCheckIn("JNJ")
        )
    }

    @Test
    fun `should load again after an error`() = runTest(testDispatcher) {
        val vm = open(Either.Left(Failure.NetworkConnection))
        assertThat(vm.state.value).isEqualTo(PracticeCheckInUiState.Error)

        repository.checkInResult = { Either.Right(due) }
        send(vm, PracticeCheckInEvent.Retry)

        assertThat(vm.review.name).isEqualTo("Johnson & Johnson")
    }
}
