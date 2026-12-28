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
import com.thejawnpaul.gptinvestor.features.company.domain.model.CompanyBrief
import com.thejawnpaul.gptinvestor.features.company.domain.usecases.GetCompanyBriefUseCase
import com.thejawnpaul.gptinvestor.features.company.domain.usecases.GetCompanyUseCase
import com.thejawnpaul.gptinvestor.features.conversation.domain.repository.ModelsRepository
import com.thejawnpaul.gptinvestor.features.conversation.domain.usecases.GetInputPromptUseCase
import com.thejawnpaul.gptinvestor.features.feedback.FeedbackRepository
import com.thejawnpaul.gptinvestor.features.onboarding.presentation.AlertsQuestionController
import com.thejawnpaul.gptinvestor.features.practice.EVENT_PRACTICE_ENTRY_TAPPED
import com.thejawnpaul.gptinvestor.features.practice.EVENT_PRACTICE_SIGNUP_PROMPTED
import com.thejawnpaul.gptinvestor.features.practice.domain.HeldShares
import com.thejawnpaul.gptinvestor.features.practice.domain.PracticeStock
import com.thejawnpaul.gptinvestor.features.practice.domain.PracticeTrading
import com.thejawnpaul.gptinvestor.features.practice.domain.TradeRequest
import com.thejawnpaul.gptinvestor.features.premium.domain.PremiumEventBus
import com.thejawnpaul.gptinvestor.features.review.domain.ReviewPromptTracker
import com.thejawnpaul.gptinvestor.features.sections.presentation.state.SectionCardsUi
import com.thejawnpaul.gptinvestor.features.watchlist.domain.WatchlistRepository
import io.mockk.coEvery
import io.mockk.coVerify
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
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CompanyViewModelPracticeTest {

    private val testDispatcher = StandardTestDispatcher()
    private val modelsRepository: ModelsRepository = mockk()
    private val appPreferences: AppPreferences = mockk(relaxed = true)
    private val analyticsLogger: AnalyticsLogger = mockk(relaxed = true)
    private val capabilities = MutableStateFlow(UserCapabilities())
    private val capabilityProvider: CapabilityProvider = mockk {
        every { capabilities } returns this@CompanyViewModelPracticeTest.capabilities
    }
    private val sessionKindProvider: SessionKindProvider = mockk {
        every { sessionKind } returns flowOf(SessionKind.Registered)
    }
    private val lockedActionHandler: LockedActionHandler = mockk(relaxed = true)
    private val getCompanyBriefUseCase: GetCompanyBriefUseCase = mockk()
    private val practiceTrading: PracticeTrading = mockk(relaxed = true)
    private val briefSpotlightSeen = MutableStateFlow<Boolean?>(true)
    private val tradeSpotlightSeen = MutableStateFlow<Boolean?>(null)
    private val practiceIntroSeen = MutableStateFlow<Boolean?>(true)
    private val stock = MutableStateFlow(PracticeStock.None)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        coEvery { modelsRepository.getAvailableModels() } returns Result.success(emptyList())
        every { appPreferences.hasBriefSpotlightSeen } returns briefSpotlightSeen
        every { appPreferences.hasTradeSpotlightSeen } returns tradeSpotlightSeen
        every { appPreferences.hasPracticeIntroSeen } returns practiceIntroSeen
        every { practiceTrading.stock("JNJ", "US") } returns stock
        every { getCompanyBriefUseCase(any(), any()) } answers {
            secondArg<(Either<Failure, CompanyBrief>) -> Unit>().invoke(Either.Right(brief))
            mockk(relaxed = true)
        }
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.subscribedViewModel(): CompanyViewModel {
        val vm = CompanyViewModel(
            getCompanyBriefUseCase = getCompanyBriefUseCase,
            getCompanyUseCase = mockk<GetCompanyUseCase>(relaxed = true),
            getSharedBriefTickerUseCase = mockk(relaxed = true),
            savedStateHandle = SavedStateHandle(mapOf("ticker" to "JNJ")),
            getInputPromptUseCase = mockk<GetInputPromptUseCase>(relaxed = true),
            modelsRepository = modelsRepository,
            feedbackRepository = mockk<FeedbackRepository>(relaxed = true),
            appPreferences = appPreferences,
            watchlistRepository = mockk<WatchlistRepository>(relaxed = true),
            premiumEventBus = PremiumEventBus(),
            analyticsLogger = analyticsLogger,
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
        backgroundScope.launch { vm.selectedCompany.collect { } }
        advanceUntilIdle()
        return vm
    }

    @Test
    fun `should refresh practice and show what the server allows once the brief loads`() = runTest(testDispatcher) {
        stock.value = tradable
        val vm = subscribedViewModel()

        coVerify { practiceTrading.refresh() }
        assertThat(vm.selectedCompany.value.practice).isEqualTo(tradable)
    }

    @Test
    fun `should show the trade spotlight to new practisers after the brief tour`() = runTest(testDispatcher) {
        stock.value = tradable
        val vm = subscribedViewModel()

        assertThat(vm.selectedCompany.value.showTradeSpotlight).isTrue()
    }

    @Test
    fun `should not show the trade spotlight before the brief tour is done`() = runTest(testDispatcher) {
        stock.value = tradable
        briefSpotlightSeen.value = null
        val vm = subscribedViewModel()

        assertThat(vm.selectedCompany.value.showTradeSpotlight).isFalse()
    }

    @Test
    fun `should not show the trade spotlight to people who already practise`() = runTest(testDispatcher) {
        stock.value = tradable.copy(holding = HeldShares("2", 1.5), isNewPractiser = false)
        val vm = subscribedViewModel()

        assertThat(vm.selectedCompany.value.showTradeSpotlight).isFalse()
    }

    @Test
    fun `should not show the trade spotlight when the stock can't be traded`() = runTest(testDispatcher) {
        val vm = subscribedViewModel()

        assertThat(vm.selectedCompany.value.showTradeSpotlight).isFalse()
    }

    @Test
    fun `should open the trade sheet and mark the spotlight seen when trading`() = runTest(testDispatcher) {
        stock.value = tradable
        val vm = subscribedViewModel()

        vm.handleCompanyDetailEvent(CompanyDetailEvent.TradePractice)
        advanceUntilIdle()

        verify { practiceTrading.openTrade(TradeRequest("JNJ", "US", "company")) }
        coVerify { appPreferences.setHasTradeSpotlightSeen(true) }
        verify {
            analyticsLogger.logEvent(EVENT_PRACTICE_ENTRY_TAPPED, mapOf("source" to "company", "ticker" to "JNJ"))
        }
    }

    @Test
    fun `should skip the intro when the starting amount can still be picked`() = runTest(testDispatcher) {
        stock.value = tradable.copy(canPickStartingCash = true)
        val vm = subscribedViewModel()

        vm.handleCompanyDetailEvent(CompanyDetailEvent.TradePractice)
        advanceUntilIdle()

        assertThat(vm.selectedCompany.value.showPracticeIntro).isFalse()
        verify { practiceTrading.openTrade(any()) }
    }

    @Test
    fun `should open the shares sheet for the page's stock`() = runTest(testDispatcher) {
        stock.value = tradable.copy(holding = HeldShares("2", 1.5), isNewPractiser = false)
        val vm = subscribedViewModel()

        vm.handleCompanyDetailEvent(CompanyDetailEvent.OpenPracticeHolding)

        verify { practiceTrading.openHolding("JNJ", "company") }
    }

    @Test
    fun `should open the reason sheet for the page's stock`() = runTest(testDispatcher) {
        stock.value = tradable.copy(holding = HeldShares("2", 1.5, canGiveReason = true), isNewPractiser = false)
        val vm = subscribedViewModel()

        vm.handleCompanyDetailEvent(CompanyDetailEvent.ChangePracticeReason)
        advanceUntilIdle()

        verify { practiceTrading.openReason("JNJ", "company") }
    }

    @Test
    fun `should ask guests to sign up instead of opening the sheet`() = runTest(testDispatcher) {
        stock.value = tradable
        capabilities.value = UserCapabilities(canTradePractice = false)
        val vm = subscribedViewModel()

        vm.handleCompanyDetailEvent(CompanyDetailEvent.TradePractice)
        advanceUntilIdle()

        verify { lockedActionHandler.onLockedAction(LockedAction.TradePractice("JNJ", "company")) }
        verify(exactly = 0) { practiceTrading.openTrade(any()) }
        coVerify { appPreferences.setHasTradeSpotlightSeen(true) }
        verify {
            analyticsLogger.logEvent(EVENT_PRACTICE_SIGNUP_PROMPTED, mapOf("source" to "company", "ticker" to "JNJ"))
        }
    }

    @Test
    fun `should explain practice money once before a new practiser's first trade`() = runTest(testDispatcher) {
        stock.value = tradable
        practiceIntroSeen.value = null
        val vm = subscribedViewModel()

        vm.handleCompanyDetailEvent(CompanyDetailEvent.TradePractice)
        advanceUntilIdle()

        assertThat(vm.selectedCompany.value.showPracticeIntro).isTrue()
        verify(exactly = 0) { practiceTrading.openTrade(any()) }
        verify { analyticsLogger.logEvent("practice-intro-shown", mapOf("source" to "company", "ticker" to "JNJ")) }

        vm.handleCompanyDetailEvent(CompanyDetailEvent.StartPractising)
        advanceUntilIdle()

        assertThat(vm.selectedCompany.value.showPracticeIntro).isFalse()
        verify { practiceTrading.openTrade(TradeRequest("JNJ", "US", "company")) }
        coVerify { appPreferences.setHasPracticeIntroSeen(true) }
    }

    @Test
    fun `should not open the trade sheet when the practice money sheet is closed`() = runTest(testDispatcher) {
        stock.value = tradable
        practiceIntroSeen.value = null
        val vm = subscribedViewModel()

        vm.handleCompanyDetailEvent(CompanyDetailEvent.TradePractice)
        advanceUntilIdle()
        vm.handleCompanyDetailEvent(CompanyDetailEvent.DismissPracticeIntro)
        advanceUntilIdle()

        assertThat(vm.selectedCompany.value.showPracticeIntro).isFalse()
        verify(exactly = 0) { practiceTrading.openTrade(any()) }
        verify { analyticsLogger.logEvent("practice-intro-dismissed", mapOf("source" to "company", "ticker" to "JNJ")) }
        coVerify { appPreferences.setHasPracticeIntroSeen(true) }
    }

    @Test
    fun `should skip the practice money sheet for someone who has traded`() = runTest(testDispatcher) {
        stock.value = tradable.copy(isNewPractiser = false)
        practiceIntroSeen.value = null
        val vm = subscribedViewModel()

        vm.handleCompanyDetailEvent(CompanyDetailEvent.TradePractice)
        advanceUntilIdle()

        assertThat(vm.selectedCompany.value.showPracticeIntro).isFalse()
        verify { practiceTrading.openTrade(TradeRequest("JNJ", "US", "company")) }
    }

    private companion object {
        val tradable = PracticeStock(canTrade = true, holding = null, waitingOrder = null, isNewPractiser = true)
        val brief = CompanyBrief(
            id = "1",
            ticker = "JNJ",
            name = "Johnson & Johnson",
            logoUrl = "",
            price = 150f,
            change = 0.5f,
            currencySymbol = "$",
            sentiment = null,
            sentimentSummary = null,
            summary = null,
            keyNumbers = emptyList(),
            news = emptyList(),
            risk = null,
            opportunity = null,
            market = "US"
        )
    }
}
