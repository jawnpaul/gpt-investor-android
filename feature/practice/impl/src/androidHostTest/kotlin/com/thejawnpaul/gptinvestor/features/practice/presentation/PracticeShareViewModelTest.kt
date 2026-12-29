package com.thejawnpaul.gptinvestor.features.practice.presentation

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardPeriod
import com.thejawnpaul.gptinvestor.features.practice.domain.model.ShareCard
import com.thejawnpaul.gptinvestor.features.practice.domain.model.ShareRequest
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.PracticeShareUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.EVENT_PRACTICE_SHARED
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeShareAction
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeShareEvent
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeShareViewModel
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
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
class PracticeShareViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repository = FakePracticeRepository()
    private val analyticsLogger: AnalyticsLogger = mockk(relaxed = true)
    private val png = byteArrayOf(1, 2, 3)
    private val results = ShareRequest(ShareCard.Results(LeaderboardPeriod.Week), "portfolio")

    @Before
    fun setUp() = Dispatchers.setMain(testDispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = PracticeShareViewModel(repository, analyticsLogger)

    @Test
    fun `should show the server's image and share it on confirm`() = runTest(testDispatcher) {
        repository.shareCardResult = { Either.Right(png) }
        val vm = viewModel()

        vm.actions.test {
            vm.handleEvent(PracticeShareEvent.Open(results))
            assertThat(vm.state.value).isEqualTo(PracticeShareUi.Loading)
            advanceUntilIdle()
            assertThat((vm.state.value as PracticeShareUi.Ready).image).isEqualTo(png)
            verify(exactly = 0) { analyticsLogger.logEvent(any(), any()) }

            vm.handleEvent(PracticeShareEvent.Confirm)
            assertThat((awaitItem() as PracticeShareAction.ShareImage).png).isEqualTo(png)
        }
        assertThat(vm.state.value).isNull()
        assertThat(repository.shareCardRequests).containsExactly(results.card)
        verify(exactly = 1) {
            analyticsLogger.logEvent(
                EVENT_PRACTICE_SHARED,
                mapOf("kind" to "results", "period" to "week", "source" to "portfolio")
            )
        }
    }

    @Test
    fun `should load again after a failure`() = runTest(testDispatcher) {
        repository.shareCardResult = { Either.Left(Failure.NetworkConnection) }
        val vm = viewModel()
        vm.handleEvent(PracticeShareEvent.Open(results))
        advanceUntilIdle()
        assertThat(vm.state.value).isEqualTo(PracticeShareUi.Failed)

        repository.shareCardResult = { Either.Right(png) }
        vm.handleEvent(PracticeShareEvent.Retry)
        advanceUntilIdle()
        assertThat(vm.state.value).isInstanceOf(PracticeShareUi.Ready::class.java)
    }

    @Test
    fun `should drop a download when the sheet is closed`() = runTest(testDispatcher) {
        val answer = CompletableDeferred<Either<Failure, ByteArray>>()
        repository.shareCardResult = { answer.await() }
        val vm = viewModel()
        vm.handleEvent(PracticeShareEvent.Open(results))
        advanceUntilIdle()

        vm.handleEvent(PracticeShareEvent.Dismiss)
        answer.complete(Either.Right(png))
        advanceUntilIdle()
        assertThat(vm.state.value).isNull()
    }

    @Test
    fun `should ignore a second tap while the sheet is open`() = runTest(testDispatcher) {
        val vm = viewModel()
        repeat(2) { vm.handleEvent(PracticeShareEvent.Open(results)) }
        advanceUntilIdle()

        assertThat(repository.shareCardRequests).hasSize(1)
    }
}
