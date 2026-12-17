package com.thejawnpaul.gptinvestor.features.investor.presentation.viewmodel

import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.core.preferences.AppPreferences
import com.thejawnpaul.gptinvestor.core.session.SessionKind
import com.thejawnpaul.gptinvestor.core.session.UserCapabilities
import com.thejawnpaul.gptinvestor.features.billing.domain.repository.IBillingRepository
import com.thejawnpaul.gptinvestor.features.digest.data.remote.model.DigestItemRemote
import com.thejawnpaul.gptinvestor.features.digest.data.remote.model.DigestResponse
import com.thejawnpaul.gptinvestor.features.digest.domain.DigestRepository
import com.thejawnpaul.gptinvestor.features.digest.presentation.ui.DailyDigestStatus
import com.thejawnpaul.gptinvestor.features.digest.presentation.ui.DigestDeckMove
import com.thejawnpaul.gptinvestor.features.notification.domain.repository.IInboxRepository
import com.thejawnpaul.gptinvestor.features.premium.domain.PREMIUM_SOURCE_WATCHLIST_FULL
import com.thejawnpaul.gptinvestor.features.premium.domain.PremiumEventBus
import com.thejawnpaul.gptinvestor.features.watchlist.domain.WatchlistRepository
import com.thejawnpaul.gptinvestor.features.watchlist.domain.model.WatchlistData
import com.thejawnpaul.gptinvestor.features.watchlist.domain.model.WatchlistItem
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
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
class HomeViewModelDigestTest {

    private val testDispatcher = StandardTestDispatcher()
    private val watchlistChanges = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private val digestRepository: DigestRepository = mockk()
    private val watchlistRepository: WatchlistRepository = mockk {
        every { changes } returns watchlistChanges
    }
    private val preferences: AppPreferences = mockk(relaxed = true) {
        every { userName } returns flowOf(null)
        every { notificationPermission } returns flowOf(true)
        every { isFirstInstall } returns flowOf(false)
        every { isUserLoggedIn } returns flowOf(true)
        every { themePreference } returns flowOf(null)
    }
    private val billingRepository: IBillingRepository = mockk(relaxed = true) {
        every { purchaseVerified } returns MutableSharedFlow()
    }
    private val premiumEventBus: PremiumEventBus = mockk(relaxed = true)
    private val analyticsLogger: AnalyticsLogger = mockk(relaxed = true)
    private val inboxRepository: IInboxRepository = mockk(relaxed = true) {
        every { inbox } returns flowOf(null)
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `should keep the newest digest and watchlist when an older load finishes last`() = runTest(testDispatcher) {
        var calls = 0
        coEvery { digestRepository.getDailyDigest() } coAnswers {
            if (++calls == 1) {
                delay(1_000)
                Result.success(digest("OLD"))
            } else {
                Result.success(digest("NEW"))
            }
        }
        var watchlistCalls = 0
        coEvery { watchlistRepository.getWatchlist() } coAnswers {
            if (++watchlistCalls == 1) {
                delay(2_000)
                watchlist("OLD")
            } else {
                watchlist("NEW")
            }
        }
        val vm = subscribedViewModel()
        runCurrent()

        watchlistChanges.emit(Unit)
        advanceUntilIdle()

        assertThat(vm.uiState.value.dailyDigestView.stocks.map { it.ticker }).containsExactly("NEW")
        assertThat(vm.uiState.value.dailyDigestView.watchlist?.map { it.ticker }).containsExactly("NEW")
        assertThat(vm.uiState.value.dailyDigestView.loading).isFalse()
    }

    @Test
    fun `should load the digest and the watchlist at the same time`() = runTest(testDispatcher) {
        coEvery { digestRepository.getDailyDigest() } coAnswers {
            delay(1_000)
            Result.success(digest("AAPL"))
        }
        coEvery { watchlistRepository.getWatchlist() } coAnswers {
            delay(1_000)
            watchlist("AAPL", "TSLA")
        }
        val vm = subscribedViewModel()

        advanceTimeBy(1_001)
        runCurrent()

        assertThat(vm.uiState.value.dailyDigestView.watchlist?.map { it.ticker }).containsExactly("AAPL", "TSLA")
    }

    @Test
    fun `should keep the digest on screen when a refresh after a watchlist change fails`() = runTest(testDispatcher) {
        coEvery { digestRepository.getDailyDigest() } returnsMany listOf(
            Result.success(digest("AAPL")),
            Result.failure(RuntimeException("offline"))
        )
        coEvery { watchlistRepository.getWatchlist() } returns watchlist("AAPL")
        val vm = subscribedViewModel()
        advanceUntilIdle()

        watchlistChanges.emit(Unit)
        advanceUntilIdle()

        assertThat(vm.uiState.value.dailyDigestView.error).isFalse()
        assertThat(vm.uiState.value.dailyDigestView.stocks.map { it.ticker }).containsExactly("AAPL")
    }

    @Test
    fun `should show the empty digest instead of an error when the session cannot open the digest`() =
        runTest(testDispatcher) {
            coEvery { digestRepository.getDailyDigest() } returns Result.failure(RuntimeException("unauthorized"))
            coEvery { watchlistRepository.getWatchlist() } returns watchlist()
            val vm = subscribedViewModel(capabilities = UserCapabilities(canOpenDigest = false))
            advanceUntilIdle()

            assertThat(vm.uiState.value.dailyDigestView.error).isFalse()
            assertThat(vm.uiState.value.dailyDigestView.status).isEqualTo(DailyDigestStatus.EMPTY)
        }

    @Test
    fun `should show the digest error when a session that can open the digest fails to load it`() =
        runTest(testDispatcher) {
            coEvery { digestRepository.getDailyDigest() } returns Result.failure(RuntimeException("offline"))
            coEvery { watchlistRepository.getWatchlist() } returns watchlist()
            val vm = subscribedViewModel()
            advanceUntilIdle()

            assertThat(vm.uiState.value.dailyDigestView.error).isTrue()
        }

    @Test
    fun `should open the premium sheet from add when the watchlist is full`() = runTest(testDispatcher) {
        coEvery { digestRepository.getDailyDigest() } returns Result.success(digest("AAPL"))
        coEvery { watchlistRepository.getWatchlist() } returns Either.Right(
            WatchlistData(
                items = listOf(
                    WatchlistItem(
                        ticker = "AAPL",
                        companyName = "AAPL",
                        dateAdded = "2026-12-01",
                        locked = false,
                        logoUrl = ""
                    )
                ),
                recommendations = emptyList(),
                cap = 1,
                totalItems = 1
            )
        )
        val vm = subscribedViewModel()
        advanceUntilIdle()

        vm.handleEvent(HomeEvent.BrowseAllCompanies)
        advanceUntilIdle()

        verify { premiumEventBus.requestPremium(PREMIUM_SOURCE_WATCHLIST_FULL, 1, null, 1) }
    }

    @Test
    fun `should log the card's place in the deck when it comes to the front`() = runTest(testDispatcher) {
        coEvery { digestRepository.getDailyDigest() } returns Result.success(digest("AAPL", "TSLA"))
        coEvery { watchlistRepository.getWatchlist() } returns watchlist("AAPL", "TSLA")
        val vm = subscribedViewModel()
        advanceUntilIdle()

        vm.handleEvent(HomeEvent.DigestCardViewed("TSLA", DigestDeckMove.Arrow))
        advanceUntilIdle()

        verify {
            analyticsLogger.logEvent(
                "digest-card-viewed",
                mapOf(
                    "ticker" to "TSLA",
                    "position" to 2,
                    "total_cards" to 2,
                    "locked" to false,
                    "method" to "arrow"
                )
            )
        }
    }

    @Test
    fun `should take each card's logo from the digest`() = runTest(testDispatcher) {
        coEvery { digestRepository.getDailyDigest() } returns Result.success(
            DigestResponse(
                digestDate = "2026-12-03",
                items = listOf(
                    DigestItemRemote(
                        ticker = "AAPL",
                        companyName = "Apple",
                        sentimentChange = "",
                        locked = false,
                        logoUrl = "https://logo/aapl.png"
                    ),
                    DigestItemRemote(
                        ticker = "NVDA",
                        companyName = "NVIDIA",
                        sentimentChange = "",
                        locked = true,
                        logoUrl = "https://logo/nvda.png"
                    )
                )
            )
        )
        coEvery { watchlistRepository.getWatchlist() } returns Either.Right(
            WatchlistData(
                items = listOf("AAPL", "NVDA").map {
                    WatchlistItem(
                        ticker = it,
                        companyName = it,
                        dateAdded = "2026-12-01",
                        locked = false,
                        logoUrl = "https://logo/watchlist-$it.png"
                    )
                },
                recommendations = emptyList()
            )
        )
        val vm = subscribedViewModel()
        advanceUntilIdle()

        assertThat(vm.uiState.value.digestDeck.map { it.logoUrl })
            .containsExactly("https://logo/aapl.png", "https://logo/nvda.png").inOrder()
    }

    @Test
    fun `should not log a card that is no longer in the digest`() = runTest(testDispatcher) {
        coEvery { digestRepository.getDailyDigest() } returns Result.success(digest("AAPL"))
        coEvery { watchlistRepository.getWatchlist() } returns watchlist("AAPL")
        val vm = subscribedViewModel()
        advanceUntilIdle()

        vm.handleEvent(HomeEvent.DigestCardViewed("TSLA", DigestDeckMove.Swipe))
        advanceUntilIdle()

        verify(exactly = 0) { analyticsLogger.logEvent("digest-card-viewed", any()) }
    }

    private fun TestScope.subscribedViewModel(capabilities: UserCapabilities = UserCapabilities()): HomeViewModel {
        val vm = HomeViewModel(
            getTopPicksUseCase = mockk(relaxed = true),
            getTrendingCompaniesUseCase = mockk(relaxed = true),
            authenticationRepository = mockk(relaxed = true),
            remoteConfig = mockk(relaxed = true),
            preferences = preferences,
            analyticsLogger = analyticsLogger,
            notificationRepository = mockk(relaxed = true),
            modelsRepository = mockk(relaxed = true),
            digestRepository = digestRepository,
            watchlistRepository = watchlistRepository,
            premiumEventBus = premiumEventBus,
            billingRepository = billingRepository,
            newsRepository = mockk(relaxed = true),
            syncOnboardingQuestions = mockk(relaxed = true),
            getQuestionToAsk = mockk(relaxed = true),
            markQuestionAsked = mockk(relaxed = true),
            saveAnswer = mockk(relaxed = true),
            alertsQuestionController = mockk(relaxed = true),
            inboxRepository = inboxRepository,
            refreshInbox = mockk(relaxed = true),
            reviewPromptTracker = mockk(relaxed = true),
            capabilityProvider = mockk { every { this@mockk.capabilities } returns MutableStateFlow(capabilities) },
            sessionKindProvider = mockk { every { sessionKind } returns flowOf(SessionKind.Registered) },
            lockedActionHandler = mockk(relaxed = true),
            practiceTrading = mockk(relaxed = true) { every { portfolio } returns flowOf(null) }
        )
        backgroundScope.launch { vm.uiState.collect { } }
        return vm
    }

    private fun digest(vararg tickers: String) = DigestResponse(
        digestDate = "2026-12-03",
        items = tickers.map {
            DigestItemRemote(ticker = it, companyName = it, sentimentChange = "", locked = false)
        }
    )

    private fun watchlist(vararg tickers: String): Either<Failure, WatchlistData> = Either.Right(
        WatchlistData(
            items = tickers.map {
                WatchlistItem(ticker = it, companyName = it, dateAdded = "2026-12-01", locked = false, logoUrl = "")
            },
            recommendations = emptyList()
        )
    )
}
