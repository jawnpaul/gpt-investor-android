package com.thejawnpaul.gptinvestor.features.breakdown.presentation.viewmodel

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.core.session.CapabilityProvider
import com.thejawnpaul.gptinvestor.core.session.SessionKind
import com.thejawnpaul.gptinvestor.core.session.SessionKindProvider
import com.thejawnpaul.gptinvestor.core.session.UserCapabilities
import com.thejawnpaul.gptinvestor.features.authentication.data.remote.User
import com.thejawnpaul.gptinvestor.features.authentication.domain.AuthenticationRepository
import com.thejawnpaul.gptinvestor.features.breakdown.domain.repository.IBreakdownRepository
import com.thejawnpaul.gptinvestor.features.breakdown.domain.usecases.GetBreakdownWaitlistStatusUseCase
import com.thejawnpaul.gptinvestor.features.breakdown.domain.usecases.JoinBreakdownWaitlistUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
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
class BreakdownViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repository: IBreakdownRepository = mockk()
    private val capabilities = MutableStateFlow(UserCapabilities())
    private val capabilityProvider: CapabilityProvider = mockk {
        every { capabilities } returns this@BreakdownViewModelTest.capabilities
    }
    private val sessionKindProvider: SessionKindProvider = mockk {
        every { sessionKind } returns flowOf(SessionKind.Registered)
    }
    private val authenticationRepository: AuthenticationRepository = mockk(relaxed = true)
    private val analyticsLogger: AnalyticsLogger = mockk(relaxed = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { authenticationRepository.currentUser } returns User(email = "ada@example.com")
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.viewModel() = BreakdownViewModel(
        getWaitlistStatus = GetBreakdownWaitlistStatusUseCase(testDispatcher, this, repository),
        joinWaitlist = JoinBreakdownWaitlistUseCase(testDispatcher, this, repository),
        capabilityProvider = capabilityProvider,
        sessionKindProvider = sessionKindProvider,
        authenticationRepository = authenticationRepository,
        analyticsLogger = analyticsLogger
    )

    @Test
    fun `should show the joined screen for someone the server says is on the list`() = runTest(testDispatcher) {
        coEvery { repository.isOnWaitlist() } returns flowOf(Either.Right(true))

        val viewModel = viewModel()
        advanceUntilIdle()

        assertThat(viewModel.state.value.joined).isTrue()
    }

    @Test
    fun `should not offer joining until the status is known`() = runTest(testDispatcher) {
        coEvery { repository.isOnWaitlist() } returns emptyFlow()

        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.handleEvent(BreakdownEvent.Join)
        advanceUntilIdle()

        assertThat(viewModel.state.value.canJoin).isFalse()
        coVerify(exactly = 0) { repository.joinWaitlist() }
    }

    @Test
    fun `should join the waitlist and show the email it will use`() = runTest(testDispatcher) {
        coEvery { repository.isOnWaitlist() } returns flowOf(Either.Right(false))
        coEvery { repository.joinWaitlist() } returns flowOf(Either.Right(Unit))
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.handleEvent(BreakdownEvent.Join)
        advanceUntilIdle()

        assertThat(viewModel.state.value.joined).isTrue()
        assertThat(viewModel.state.value.email).isEqualTo("ada@example.com")
        verify { analyticsLogger.logEvent("breakdown-waitlist-joined", emptyMap()) }
    }

    @Test
    fun `should keep the button and say so when joining fails`() = runTest(testDispatcher) {
        coEvery { repository.isOnWaitlist() } returns flowOf(Either.Right(false))
        coEvery { repository.joinWaitlist() } returns flowOf(Either.Left(Failure.NetworkConnection))
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.handleEvent(BreakdownEvent.Join)
        advanceUntilIdle()

        assertThat(viewModel.state.value.joined).isFalse()
        assertThat(viewModel.state.value.joinFailed).isTrue()
    }

    @Test
    fun `should show the join button when the status can't be checked`() = runTest(testDispatcher) {
        coEvery { repository.isOnWaitlist() } returns flowOf(Either.Left(Failure.ServerError))

        val viewModel = viewModel()
        advanceUntilIdle()

        assertThat(viewModel.state.value.joined).isFalse()
        assertThat(viewModel.state.value.isJoinBusy).isFalse()
    }

    @Test
    fun `should send sessions that cannot join to sign in without calling the waitlist`() = runTest(testDispatcher) {
        capabilities.value = UserCapabilities(canJoinWaitlist = false)
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.actions.test {
            viewModel.handleEvent(BreakdownEvent.Join)
            assertThat(awaitItem()).isEqualTo(BreakdownAction.GoToLogin)
        }
        coVerify(exactly = 0) { repository.isOnWaitlist() }
        coVerify(exactly = 0) { repository.joinWaitlist() }
    }
}
