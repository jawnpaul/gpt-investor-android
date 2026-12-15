package com.thejawnpaul.gptinvestor.features.profile.presentation.viewmodel

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.platform.AppInfo
import com.thejawnpaul.gptinvestor.core.platform.NotificationPermissionController
import com.thejawnpaul.gptinvestor.core.preferences.AppPreferences
import com.thejawnpaul.gptinvestor.core.session.CapabilityProvider
import com.thejawnpaul.gptinvestor.core.session.UserCapabilities
import com.thejawnpaul.gptinvestor.features.authentication.domain.AuthenticationRepository
import com.thejawnpaul.gptinvestor.features.conversation.domain.repository.IConversationRepository
import com.thejawnpaul.gptinvestor.features.notification.domain.NotificationRepository
import com.thejawnpaul.gptinvestor.features.onboarding.domain.repository.IOnboardingQuestionRepository
import com.thejawnpaul.gptinvestor.features.onboarding.domain.usecases.SaveAnswerUseCase
import com.thejawnpaul.gptinvestor.features.premium.domain.PremiumEventBus
import com.thejawnpaul.gptinvestor.features.settings.domain.SettingsRepository
import com.thejawnpaul.gptinvestor.features.tidbit.domain.TidbitRepository
import com.thejawnpaul.gptinvestor.features.toppick.domain.repository.ITopPickRepository
import com.thejawnpaul.gptinvestor.features.watchlist.domain.WatchlistRepository
import com.thejawnpaul.gptinvestor.features.watchlist.domain.model.WatchlistData
import com.thejawnpaul.gptinvestor.features.watchlist.domain.model.WatchlistItem
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val appPreferences: AppPreferences = mockk()
    private val authRepository: AuthenticationRepository = mockk()
    private val conversationRepository: IConversationRepository = mockk()
    private val topPickRepository: ITopPickRepository = mockk()
    private val tidbitRepository: TidbitRepository = mockk()
    private val settingsRepository: SettingsRepository = mockk()
    private val isPremium = MutableStateFlow(false)
    private val premiumEventBus: PremiumEventBus = mockk(relaxed = true)
    private val analyticsLogger: AnalyticsLogger = mockk(relaxed = true)
    private val watchlistRepository: WatchlistRepository = mockk()
    private val notificationRepository: NotificationRepository = mockk(relaxed = true)
    private val notificationPermissionController: NotificationPermissionController = mockk()
    private val appInfo: AppInfo = mockk()
    private val capabilities = MutableStateFlow(UserCapabilities())
    private val capabilityProvider: CapabilityProvider = mockk {
        every { capabilities } returns
            this@ProfileViewModelTest.capabilities
    }
    private val onboardingQuestionRepository: IOnboardingQuestionRepository = mockk(relaxed = true) {
        every { getQuestionState(any()) } returns flowOf(null)
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        // Default mocks for state flows
        every { appPreferences.userName } returns flowOf("")
        every { conversationRepository.getQueryCount() } returns flowOf(0)
        every { appPreferences.notificationPermission } returns flowOf(false)
        every { settingsRepository.isPremium } returns isPremium
        every { topPickRepository.getSavedTopPicksCount() } returns flowOf(0)
        every { tidbitRepository.getSavedTidbitsCount() } returns flowOf(0)
        every { appPreferences.themePreference } returns flowOf("System")
        coEvery { notificationPermissionController.areNotificationsEnabled() } returns false
        coEvery { watchlistRepository.getWatchlist() } returns
            Either.Right(WatchlistData(items = emptyList(), recommendations = emptyList()))
        coEvery { appPreferences.setNotificationPermission(any()) } returns Unit
        every { appInfo.versionName } returns "1.2.6"
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun buildViewModel() = ProfileViewModel(
        appPreferences,
        authRepository,
        conversationRepository,
        topPickRepository,
        tidbitRepository,
        settingsRepository,
        premiumEventBus,
        watchlistRepository,
        notificationRepository,
        notificationPermissionController,
        onboardingQuestionRepository,
        mockk<SaveAnswerUseCase>(relaxed = true),
        appInfo,
        capabilityProvider,
        analyticsLogger
    )

    @Test
    fun `state reflects userName and queryCount from their sources`() = runTest(testDispatcher) {
        every { appPreferences.userName } returns flowOf("Alice")
        every { conversationRepository.getQueryCount() } returns flowOf(7)

        val vm = buildViewModel()
        backgroundScope.launch { vm.state.collect { } }
        advanceUntilIdle()

        assertThat(vm.state.value.userName).isEqualTo("Alice")
        assertThat(vm.state.value.queryCount).isEqualTo(7)
        assertThat(vm.state.value.showSignOutConfirmation).isFalse()
    }

    @Test
    fun `state shows the app version`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        backgroundScope.launch { vm.state.collect { } }
        advanceUntilIdle()

        assertThat(vm.state.value.appVersion).isEqualTo("1.2.6")
    }

    @Test
    fun `state has no account when the session has none`() = runTest(testDispatcher) {
        capabilities.value = UserCapabilities(hasAccount = false)

        val vm = buildViewModel()
        backgroundScope.launch { vm.state.collect { } }
        advanceUntilIdle()

        assertThat(vm.state.value.hasAccount).isFalse()
    }

    @Test
    fun `SignInClicked emits NavigateToLogin`() = runTest(testDispatcher) {
        val vm = buildViewModel()

        vm.actions.test {
            vm.handleEvent(ProfileEvent.SignInClicked)
            assertThat(awaitItem()).isEqualTo(ProfileAction.NavigateToLogin)
        }
    }

    @Test
    fun `CreateAccountClicked emits NavigateToSignUp`() = runTest(testDispatcher) {
        val vm = buildViewModel()

        vm.actions.test {
            vm.handleEvent(ProfileEvent.CreateAccountClicked)
            assertThat(awaitItem()).isEqualTo(ProfileAction.NavigateToSignUp)
        }
    }

    @Test
    fun `SignOutClicked sets showSignOutConfirmation to true`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        backgroundScope.launch { vm.state.collect { } }
        advanceUntilIdle()

        vm.handleEvent(ProfileEvent.SignOutClicked)
        advanceUntilIdle()

        assertThat(vm.state.value.showSignOutConfirmation).isTrue()
    }

    @Test
    fun `DismissSignOutDialog resets showSignOutConfirmation to false`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        backgroundScope.launch { vm.state.collect { } }
        advanceUntilIdle()

        vm.handleEvent(ProfileEvent.SignOutClicked)
        advanceUntilIdle()
        assertThat(vm.state.value.showSignOutConfirmation).isTrue()

        vm.handleEvent(ProfileEvent.DismissSignOutDialog)
        advanceUntilIdle()
        assertThat(vm.state.value.showSignOutConfirmation).isFalse()
    }

    @Test
    fun `ConfirmSignOut dismisses dialog and calls signOut on repository`() = runTest(testDispatcher) {
        coEvery { authRepository.signOut() } returns Result.success(Unit)

        val vm = buildViewModel()
        backgroundScope.launch { vm.state.collect { } }
        advanceUntilIdle()

        vm.handleEvent(ProfileEvent.SignOutClicked)
        advanceUntilIdle()

        vm.handleEvent(ProfileEvent.ConfirmSignOut)
        advanceUntilIdle()

        assertThat(vm.state.value.showSignOutConfirmation).isFalse()
        coVerify { authRepository.signOut() }
    }

    @Test
    fun `queryCount updates when repository emits a new value`() = runTest(testDispatcher) {
        val countFlow = MutableStateFlow(3)
        every { conversationRepository.getQueryCount() } returns countFlow

        val vm = buildViewModel()
        backgroundScope.launch { vm.state.collect { } }
        advanceUntilIdle()

        assertThat(vm.state.value.queryCount).isEqualTo(3)

        countFlow.value = 10
        advanceUntilIdle()

        assertThat(vm.state.value.queryCount).isEqualTo(10)
    }

    @Test
    fun `state follows backend premium tier and updates without restart`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        backgroundScope.launch { vm.state.collect { } }
        advanceUntilIdle()
        assertThat(vm.state.value.isPremiumUser).isFalse()

        isPremium.value = true
        advanceUntilIdle()

        assertThat(vm.state.value.isPremiumUser).isTrue()
    }

    @Test
    fun `state reflects saved items counts`() = runTest(testDispatcher) {
        every { topPickRepository.getSavedTopPicksCount() } returns flowOf(5)
        every { tidbitRepository.getSavedTidbitsCount() } returns flowOf(12)

        val vm = buildViewModel()
        backgroundScope.launch { vm.state.collect { } }
        advanceUntilIdle()

        assertThat(vm.state.value.savedPicksCount).isEqualTo(5)
        assertThat(vm.state.value.savedTidbitsCount).isEqualTo(12)
    }

    @Test
    fun `tapping notifications when they are on does not ask again`() = runTest(testDispatcher) {
        every { appPreferences.notificationPermission } returns flowOf(true)
        val vm = buildViewModel()
        backgroundScope.launch { vm.state.collect { } }
        advanceUntilIdle()

        vm.handleEvent(ProfileEvent.NotificationsClicked)
        advanceUntilIdle()

        assertThat(vm.state.value.requestNotificationPermission).isFalse()
    }

    @Test
    fun `tapping notifications when they are off asks for permission`() = runTest(testDispatcher) {
        val vm = buildViewModel()
        backgroundScope.launch { vm.state.collect { } }
        advanceUntilIdle()

        vm.handleEvent(ProfileEvent.NotificationsClicked)
        advanceUntilIdle()

        assertThat(vm.state.value.requestNotificationPermission).isTrue()
    }

    @Test
    fun `granting notifications saves it and syncs the token`() = runTest(testDispatcher) {
        coEvery { appPreferences.setNotificationPermission(any()) } returns Unit
        val vm = buildViewModel()
        backgroundScope.launch { vm.state.collect { } }
        vm.handleEvent(ProfileEvent.NotificationsClicked)
        advanceUntilIdle()

        vm.handleEvent(ProfileEvent.NotificationPermissionGranted)
        advanceUntilIdle()

        assertThat(vm.state.value.requestNotificationPermission).isFalse()
        coVerify { appPreferences.setNotificationPermission(true) }
        coVerify { notificationRepository.syncTokenIfNeeded() }
    }

    @Test
    fun `denying notifications points to settings`() = runTest(testDispatcher) {
        coEvery { appPreferences.setNotificationPermission(any()) } returns Unit
        val vm = buildViewModel()

        vm.actions.test {
            vm.handleEvent(ProfileEvent.NotificationPermissionDenied)
            assertThat(awaitItem()).isEqualTo(ProfileAction.ShowNotificationSettingsHint)
        }
        coVerify { appPreferences.setNotificationPermission(false) }
    }

    @Test
    fun `showing the screen loads the watching count`() = runTest(testDispatcher) {
        coEvery { watchlistRepository.getWatchlist() } returns
            Either.Right(WatchlistData(items = List(2) { mockk<WatchlistItem>() }, recommendations = emptyList()))
        val vm = buildViewModel()
        backgroundScope.launch { vm.state.collect { } }

        vm.handleEvent(ProfileEvent.ScreenShown)
        advanceUntilIdle()

        assertThat(vm.state.value.watchingCount).isEqualTo(2)
    }

    @Test
    fun `tapping watching opens the watchlist`() = runTest(testDispatcher) {
        val vm = buildViewModel()

        vm.actions.test {
            vm.handleEvent(ProfileEvent.WatchingClicked)
            assertThat(awaitItem()).isEqualTo(ProfileAction.NavigateToWatchlist)
        }
    }

    @Test
    fun `notifications turned off in system settings show as off`() = runTest(testDispatcher) {
        every { appPreferences.notificationPermission } returns flowOf(true)
        val vm = buildViewModel()

        vm.handleEvent(ProfileEvent.ScreenShown)
        advanceUntilIdle()

        coVerify { appPreferences.setNotificationPermission(false) }
    }

    @Test
    fun `notifications turned on in system settings show as on and sync the token`() = runTest(testDispatcher) {
        coEvery { notificationPermissionController.areNotificationsEnabled() } returns true
        val vm = buildViewModel()

        vm.handleEvent(ProfileEvent.ScreenShown)
        advanceUntilIdle()

        coVerify { appPreferences.setNotificationPermission(true) }
        coVerify { notificationRepository.syncTokenIfNeeded() }
    }

    @Test
    fun `never asked and off by default stays unanswered so the alerts ask can still show`() = runTest(testDispatcher) {
        every { appPreferences.notificationPermission } returns flowOf(null)
        val vm = buildViewModel()

        vm.handleEvent(ProfileEvent.ScreenShown)
        advanceUntilIdle()

        coVerify(exactly = 0) { appPreferences.setNotificationPermission(any()) }
    }

    @Test
    fun `matching system state leaves the stored permission alone`() = runTest(testDispatcher) {
        val vm = buildViewModel()

        vm.handleEvent(ProfileEvent.ScreenShown)
        advanceUntilIdle()

        coVerify(exactly = 0) { appPreferences.setNotificationPermission(any()) }
    }
}
