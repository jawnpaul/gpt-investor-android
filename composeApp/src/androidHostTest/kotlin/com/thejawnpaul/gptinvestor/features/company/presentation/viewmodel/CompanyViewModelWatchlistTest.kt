package com.thejawnpaul.gptinvestor.features.company.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.core.preferences.AppPreferences
import com.thejawnpaul.gptinvestor.core.session.CapabilityProvider
import com.thejawnpaul.gptinvestor.core.session.LockedAction
import com.thejawnpaul.gptinvestor.core.session.LockedActionHandler
import com.thejawnpaul.gptinvestor.core.session.SessionKind
import com.thejawnpaul.gptinvestor.core.session.SessionKindProvider
import com.thejawnpaul.gptinvestor.core.session.SessionLimitNotifier
import com.thejawnpaul.gptinvestor.core.session.UserCapabilities
import com.thejawnpaul.gptinvestor.features.company.domain.usecases.GetCompanyBriefUseCase
import com.thejawnpaul.gptinvestor.features.company.domain.usecases.GetCompanyUseCase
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
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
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
class CompanyViewModelWatchlistTest {

    private val testDispatcher = StandardTestDispatcher()
    private val watchlistRepository: WatchlistRepository = mockk()
    private val modelsRepository: ModelsRepository = mockk()
    private val appPreferences: AppPreferences = mockk(relaxed = true)
    private val practiceTrading: PracticeTrading = mockk(relaxed = true) {
        every { stock(any(), any()) } returns flowOf(PracticeStock.None)
    }
    private val capabilities = MutableStateFlow(UserCapabilities())
    private val capabilityProvider: CapabilityProvider = mockk {
        every { capabilities } returns
            this@CompanyViewModelWatchlistTest.capabilities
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

    private fun TestScope.subscribedViewModel(): CompanyViewModel {
        val vm = viewModel()
        backgroundScope.launch { vm.selectedCompany.collect { } }
        advanceUntilIdle()
        return vm
    }

    private fun viewModel() = CompanyViewModel(
        getCompanyBriefUseCase = mockk<GetCompanyBriefUseCase>(relaxed = true),
        getCompanyUseCase = mockk<GetCompanyUseCase>(relaxed = true),
        getSharedBriefTickerUseCase = mockk(relaxed = true),
        savedStateHandle = SavedStateHandle(mapOf("ticker" to "AAPL")),
        getInputPromptUseCase = mockk<GetInputPromptUseCase>(relaxed = true),
        modelsRepository = modelsRepository,
        feedbackRepository = mockk<FeedbackRepository>(relaxed = true),
        appPreferences = appPreferences,
        watchlistRepository = watchlistRepository,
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

    @Test
    fun `adding to the watchlist is pending until the call returns`() = runTest(testDispatcher) {
        val response = CompletableDeferred<Either<Failure, Unit>>()
        coEvery { watchlistRepository.addStockToWatchList("AAPL") } coAnswers { response.await() }
        val vm = subscribedViewModel()

        vm.handleCompanyDetailEvent(CompanyDetailEvent.AddToWatchlist)
        advanceUntilIdle()
        assertThat(vm.selectedCompany.value.watchlistPending).isTrue()

        response.complete(Either.Right(Unit))
        advanceUntilIdle()
        assertThat(vm.selectedCompany.value.watchlistPending).isFalse()
    }

    @Test
    fun `a second tap while adding does not send another request`() = runTest(testDispatcher) {
        val response = CompletableDeferred<Either<Failure, Unit>>()
        coEvery { watchlistRepository.addStockToWatchList("AAPL") } coAnswers { response.await() }
        val vm = subscribedViewModel()

        vm.handleCompanyDetailEvent(CompanyDetailEvent.AddToWatchlist)
        vm.handleCompanyDetailEvent(CompanyDetailEvent.AddToWatchlist)
        response.complete(Either.Right(Unit))
        advanceUntilIdle()

        coVerify(exactly = 1) { watchlistRepository.addStockToWatchList("AAPL") }
    }

    @Test
    fun `a tap without watchlist access reports a locked action and sends no request`() = runTest(testDispatcher) {
        capabilities.value = UserCapabilities(canUseWatchlist = false)
        val vm = subscribedViewModel()

        vm.handleCompanyDetailEvent(CompanyDetailEvent.AddToWatchlist)
        advanceUntilIdle()

        verify { lockedActionHandler.onLockedAction(LockedAction.AddToWatchlist("AAPL", "company")) }
        coVerify(exactly = 0) { watchlistRepository.addStockToWatchList(any()) }
    }

    @Test
    fun `a failed add clears pending`() = runTest(testDispatcher) {
        coEvery { watchlistRepository.addStockToWatchList("AAPL") } returns Either.Left(Failure.NetworkConnection)
        val vm = subscribedViewModel()

        vm.handleCompanyDetailEvent(CompanyDetailEvent.AddToWatchlist)
        advanceUntilIdle()

        assertThat(vm.selectedCompany.value.watchlistPending).isFalse()
    }
}
