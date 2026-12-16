package com.thejawnpaul.gptinvestor.features.discover

import androidx.lifecycle.SavedStateHandle
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.session.CapabilityProvider
import com.thejawnpaul.gptinvestor.core.session.SessionKind
import com.thejawnpaul.gptinvestor.core.session.SessionKindProvider
import com.thejawnpaul.gptinvestor.core.session.UserCapabilities
import com.thejawnpaul.gptinvestor.features.company.data.repository.CompanyRepository
import com.thejawnpaul.gptinvestor.features.onboarding.domain.repository.IOnboardingQuestionRepository
import com.thejawnpaul.gptinvestor.features.toppick.domain.usecases.GetTopPicksUseCase
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DiscoverViewModelAnalyticsTest {

    private val testDispatcher = StandardTestDispatcher()
    private val analyticsLogger: AnalyticsLogger = mockk(relaxed = true)
    private val capabilityProvider: CapabilityProvider = mockk {
        every { capabilities } returns MutableStateFlow(UserCapabilities())
    }
    private val sessionKindProvider: SessionKindProvider = mockk {
        every { sessionKind } returns flowOf(SessionKind.Registered)
    }
    private val onboardingQuestionRepository: IOnboardingQuestionRepository = mockk(relaxed = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { onboardingQuestionRepository.getQuestionState(any()) } returns flowOf(null)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = DiscoverViewModel(
        companyRepository = mockk<CompanyRepository>(relaxed = true),
        getTopPicksUseCase = mockk<GetTopPicksUseCase>(relaxed = true),
        capabilityProvider = capabilityProvider,
        sessionKindProvider = sessionKindProvider,
        savedStateHandle = SavedStateHandle(),
        onboardingQuestionRepository = onboardingQuestionRepository,
        getQuestionToAsk = mockk(relaxed = true),
        markQuestionAsked = mockk(relaxed = true),
        saveAnswer = mockk(relaxed = true),
        analyticsLogger = analyticsLogger
    )

    @Test
    fun `tapping browse logs where browse stocks was opened from`() = runTest(testDispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.handleEvent(DiscoveryEvent.GoToBrowse)

        verify { analyticsLogger.logEvent("browse-stocks-opened", mapOf("source" to "discover_picks")) }
    }

    @Test
    fun `tapping a top pick logs the top pick event`() = runTest(testDispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.handleEvent(DiscoveryEvent.ClickTopPick(id = "pick-1"))

        verify {
            analyticsLogger.logEvent(
                eventName = "discover-top-pick-tapped",
                params = mapOf("top_pick_id" to "pick-1", "user_type" to "authenticated")
            )
        }
    }
}
