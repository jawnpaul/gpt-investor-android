package com.thejawnpaul.gptinvestor.features.company.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.Res
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.brief_error_body
import com.thejawnpaul.gptinvestor.check_connection_try_again
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.core.preferences.AppPreferences
import com.thejawnpaul.gptinvestor.core.session.CapabilityProvider
import com.thejawnpaul.gptinvestor.core.session.LockedActionHandler
import com.thejawnpaul.gptinvestor.core.session.SessionKind
import com.thejawnpaul.gptinvestor.core.session.SessionKindProvider
import com.thejawnpaul.gptinvestor.core.session.SessionLimitNotifier
import com.thejawnpaul.gptinvestor.core.session.UserCapabilities
import com.thejawnpaul.gptinvestor.features.company.domain.usecases.GetCompanyBriefUseCase
import com.thejawnpaul.gptinvestor.features.company.domain.usecases.GetCompanyUseCase
import com.thejawnpaul.gptinvestor.features.company.domain.usecases.GetSharedBriefTickerUseCase
import com.thejawnpaul.gptinvestor.features.conversation.domain.repository.ModelsRepository
import com.thejawnpaul.gptinvestor.features.conversation.domain.usecases.GetInputPromptUseCase
import com.thejawnpaul.gptinvestor.features.feedback.FeedbackRepository
import com.thejawnpaul.gptinvestor.features.onboarding.presentation.AlertsQuestionController
import com.thejawnpaul.gptinvestor.features.practice.domain.PracticeStock
import com.thejawnpaul.gptinvestor.features.practice.domain.PracticeTrading
import com.thejawnpaul.gptinvestor.features.premium.domain.PremiumEventBus
import com.thejawnpaul.gptinvestor.features.review.domain.ReviewPromptTracker
import com.thejawnpaul.gptinvestor.features.sections.presentation.state.SectionCardsUi
import com.thejawnpaul.gptinvestor.features.watchlist.domain.WatchlistRepository
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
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
class CompanyViewModelSharedBriefTest {

    private val testDispatcher = StandardTestDispatcher()
    private val getCompanyBriefUseCase: GetCompanyBriefUseCase = mockk(relaxed = true)
    private val getCompanyUseCase: GetCompanyUseCase = mockk(relaxed = true)
    private val getSharedBriefTickerUseCase: GetSharedBriefTickerUseCase = mockk(relaxed = true)
    private val modelsRepository: ModelsRepository = mockk()
    private val appPreferences: AppPreferences = mockk(relaxed = true)
    private val practiceTrading: PracticeTrading = mockk(relaxed = true) {
        every { stock(any(), any()) } returns flowOf(PracticeStock.None)
    }
    private val capabilityProvider: CapabilityProvider = mockk {
        every { capabilities } returns
            MutableStateFlow(UserCapabilities())
    }
    private val sessionKindProvider: SessionKindProvider = mockk {
        every { sessionKind } returns
            flowOf(SessionKind.Registered)
    }
    private val lockedActionHandler: LockedActionHandler = mockk(relaxed = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        coEvery { modelsRepository.getAvailableModels() } returns Result.success(emptyList())
        every { appPreferences.hasBriefSpotlightSeen } returns flowOf(true)
        every { appPreferences.hasTradeSpotlightSeen } returns flowOf(true)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun stubLookup(vararg results: Either<Failure, String>) {
        val remaining = results.toMutableList()
        every { getSharedBriefTickerUseCase(BRIEF_ID, any()) } answers {
            secondArg<(Either<Failure, String>) -> Unit>().invoke(remaining.removeAt(0))
            mockk(relaxed = true)
        }
    }

    private fun TestScope.openSharedBrief(savedStateHandle: SavedStateHandle): CompanyViewModel {
        val vm = CompanyViewModel(
            getCompanyBriefUseCase = getCompanyBriefUseCase,
            getCompanyUseCase = getCompanyUseCase,
            getSharedBriefTickerUseCase = getSharedBriefTickerUseCase,
            savedStateHandle = savedStateHandle,
            getInputPromptUseCase = mockk<GetInputPromptUseCase>(relaxed = true),
            modelsRepository = modelsRepository,
            feedbackRepository = mockk<FeedbackRepository>(relaxed = true),
            appPreferences = appPreferences,
            watchlistRepository = mockk<WatchlistRepository>(relaxed = true),
            premiumEventBus = PremiumEventBus(),
            analyticsLogger = mockk<AnalyticsLogger>(relaxed = true),
            sessionLimitNotifier = mockk<SessionLimitNotifier>(relaxed = true),
            capabilityProvider = capabilityProvider,
            sessionKindProvider = sessionKindProvider,
            lockedActionHandler = lockedActionHandler,
            alertsQuestionController = mockk<AlertsQuestionController>(relaxed = true),
            reviewPromptTracker = mockk<ReviewPromptTracker>(relaxed = true),
            practiceTrading = practiceTrading,
            sectionCardsController = mockk(relaxed = true) {
                every { state } returns MutableStateFlow(SectionCardsUi())
            }
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.selectedCompany.collect { } }
        advanceUntilIdle()
        return vm
    }

    @Test
    fun `should load the company behind a shared brief`() = runTest(testDispatcher) {
        stubLookup(Either.Right("ANT"))
        val savedStateHandle = SavedStateHandle(mapOf("briefId" to BRIEF_ID))

        val vm = openSharedBrief(savedStateHandle)

        assertThat(vm.selectedCompany.value.ticker).isEqualTo("ANT")
        assertThat(savedStateHandle.get<String>("ticker")).isEqualTo("ANT")
        verify(exactly = 1) { getCompanyBriefUseCase("ANT", any()) }
        verify(exactly = 1) { getCompanyUseCase("ANT", any()) }
        verify(exactly = 0) { getCompanyBriefUseCase(BRIEF_ID, any()) }
    }

    @Test
    fun `should show the error when the shared brief is not found`() = runTest(testDispatcher) {
        stubLookup(Either.Left(Failure.ServerError))

        val vm = openSharedBrief(SavedStateHandle(mapOf("briefId" to BRIEF_ID)))

        assertThat(vm.selectedCompany.value.loading).isFalse()
        assertThat(vm.selectedCompany.value.error).isNotNull()
        assertThat(vm.selectedCompany.value.errorBody).isEqualTo(Res.string.brief_error_body)
        verify(exactly = 0) { getCompanyBriefUseCase(any(), any()) }
    }

    @Test
    fun `should look the shared brief up again on retry after being offline`() = runTest(testDispatcher) {
        stubLookup(Either.Left(Failure.NetworkConnection), Either.Right("ANT"))
        val vm = openSharedBrief(SavedStateHandle(mapOf("briefId" to BRIEF_ID)))
        assertThat(vm.selectedCompany.value.errorBody).isEqualTo(Res.string.check_connection_try_again)

        vm.handleCompanyDetailEvent(CompanyDetailEvent.RetryLoad)
        advanceUntilIdle()

        assertThat(vm.selectedCompany.value.error).isNull()
        verify(exactly = 1) { getCompanyBriefUseCase("ANT", any()) }
    }

    @Test
    fun `should skip the lookup when the ticker was already restored`() = runTest(testDispatcher) {
        openSharedBrief(SavedStateHandle(mapOf("briefId" to BRIEF_ID, "ticker" to "ANT")))

        verify(exactly = 0) { getSharedBriefTickerUseCase(any(), any()) }
        verify(exactly = 1) { getCompanyBriefUseCase("ANT", any()) }
    }

    private companion object {
        const val BRIEF_ID = "6b2c14ebc3c649dafedb06d3"
    }
}
