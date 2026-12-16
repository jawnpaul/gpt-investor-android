package com.thejawnpaul.gptinvestor.features.onboarding.presentation.viewmodel

import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.core.session.SessionKind
import com.thejawnpaul.gptinvestor.features.company.data.repository.CompanyRepository
import com.thejawnpaul.gptinvestor.features.company.domain.model.CompanyBrief
import com.thejawnpaul.gptinvestor.features.company.domain.usecases.GetCompanyBriefUseCase
import com.thejawnpaul.gptinvestor.features.onboarding.domain.repository.IOnboardingRepository
import com.thejawnpaul.gptinvestor.features.onboarding.presentation.state.BriefView
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelBriefTest {

    private val testDispatcher = StandardTestDispatcher()
    private val getCompanyBriefUseCase: GetCompanyBriefUseCase = mockk()
    private val analyticsLogger: AnalyticsLogger = mockk(relaxed = true)
    private val onboardingRepository: IOnboardingRepository = mockk()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        coEvery { onboardingRepository.savePickedStock(any()) } returns Either.Right(Unit)
        coEvery { onboardingRepository.fetchSuggestions() } returns Either.Left(Failure.NetworkConnection)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = OnboardingViewModel(
        getCompanyBriefUseCase = getCompanyBriefUseCase,
        companyRepository = mockk<CompanyRepository>(relaxed = true),
        sessionKindProvider = mockk { every { sessionKind } returns flowOf(SessionKind.Onboarding) },
        onboardingRepository = onboardingRepository,
        analyticsLogger = analyticsLogger
    )

    private fun stubBrief(result: Either<Failure, CompanyBrief>) {
        every { getCompanyBriefUseCase(any(), any()) } answers {
            secondArg<(Either<Failure, CompanyBrief>) -> Unit>()(result)
            Job()
        }
    }

    @Test
    fun `guest limit shows the limit reached state`() = runTest(testDispatcher) {
        stubBrief(Either.Left(Failure.SessionQuotaReached))
        val vm = viewModel()

        vm.onStockSelected("TSLA", "Tesla", "suggested", null)
        advanceUntilIdle()

        assertThat(vm.uiState.value.briefView).isEqualTo(BriefView.LimitReached)
        assertThat(vm.uiState.value.briefTitle).isNull()
        verify {
            analyticsLogger.logEvent(
                "onboarding-brief-failed",
                mapOf("ticker" to "TSLA", "error_type" to "guest_limit")
            )
        }
    }

    @Test
    fun `the picked stock is sent to the server to watch after sign-up`() = runTest(testDispatcher) {
        stubBrief(Either.Left(Failure.ServerError))
        val vm = viewModel()

        vm.onStockSelected("TSLA", "Tesla", "suggested", null)
        advanceUntilIdle()

        coVerify { onboardingRepository.savePickedStock("TSLA") }
    }

    @Test
    fun `server error keeps the retryable error state`() = runTest(testDispatcher) {
        stubBrief(Either.Left(Failure.ServerError))
        val vm = viewModel()

        vm.onStockSelected("TSLA", "Tesla", "suggested", null)
        advanceUntilIdle()

        assertThat(vm.uiState.value.briefView).isInstanceOf(BriefView.Error::class.java)
    }

    @Test
    fun `finish waits for the picked stock to save, then goes Home`() = runTest(testDispatcher) {
        val saved = CompletableDeferred<Either<Failure, Unit>>()
        coEvery { onboardingRepository.savePickedStock(any()) } coAnswers { saved.await() }
        stubBrief(Either.Left(Failure.ServerError))
        val vm = viewModel()
        val actions = mutableListOf<OnboardingAction>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.actions.toList(actions) }

        vm.onStockSelected("TSLA", "Tesla", "suggested", null)
        vm.onFinish()
        advanceTimeBy(1_000)

        assertThat(actions).isEmpty()
        assertThat(vm.uiState.value.finishing).isTrue()

        saved.complete(Either.Right(Unit))
        advanceUntilIdle()

        assertThat(actions).containsExactly(OnboardingAction.NavigateToHome)
    }

    @Test
    fun `a second finish tap is ignored`() = runTest(testDispatcher) {
        stubBrief(Either.Left(Failure.ServerError))
        val vm = viewModel()
        val actions = mutableListOf<OnboardingAction>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.actions.toList(actions) }

        vm.onStockSelected("TSLA", "Tesla", "suggested", null)
        vm.onFinish()
        vm.onFinish()
        advanceUntilIdle()

        assertThat(actions).containsExactly(OnboardingAction.NavigateToHome)
    }

    @Test
    fun `finish after the guest limit goes to sign up`() = runTest(testDispatcher) {
        stubBrief(Either.Left(Failure.SessionQuotaReached))
        val vm = viewModel()
        val actions = mutableListOf<OnboardingAction>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.actions.toList(actions) }

        vm.onStockSelected("TSLA", "Tesla", "suggested", null)
        advanceUntilIdle()
        vm.onFinish()
        advanceUntilIdle()

        assertThat(actions).containsExactly(OnboardingAction.NavigateToSignUp)
    }

    @Test
    fun `skip goes Home without saving a pick`() = runTest(testDispatcher) {
        val vm = viewModel()
        val actions = mutableListOf<OnboardingAction>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.actions.toList(actions) }

        vm.onSkip()
        advanceUntilIdle()

        assertThat(actions).containsExactly(OnboardingAction.NavigateToHome)
        coVerify(exactly = 0) { onboardingRepository.savePickedStock(any()) }
    }

    @Test
    fun `finish goes Home after 3 seconds if the pick is still saving`() = runTest(testDispatcher) {
        coEvery { onboardingRepository.savePickedStock(any()) } coAnswers
            {
                CompletableDeferred<Unit>().await()
                Either.Right(Unit)
            }
        stubBrief(Either.Left(Failure.ServerError))
        val vm = viewModel()
        val actions = mutableListOf<OnboardingAction>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.actions.toList(actions) }

        vm.onStockSelected("TSLA", "Tesla", "suggested", null)
        vm.onFinish()
        advanceTimeBy(2_999)
        assertThat(actions).isEmpty()

        advanceTimeBy(2)
        runCurrent()

        assertThat(actions).containsExactly(OnboardingAction.NavigateToHome)
    }
}
