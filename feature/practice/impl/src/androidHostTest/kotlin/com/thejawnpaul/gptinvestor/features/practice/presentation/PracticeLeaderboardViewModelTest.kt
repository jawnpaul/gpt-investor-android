package com.thejawnpaul.gptinvestor.features.practice.presentation

import androidx.paging.testing.asSnapshot
import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.features.practice.domain.model.InvestorHolding
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardEntry
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardPage
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardPeriod
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardStanding
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeReason
import com.thejawnpaul.gptinvestor.features.practice.presentation.FakePracticeRepository.BoardRequest
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.InvestorHoldingsContent
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.InvestorHoldingsUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.InvestorStockUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.LeaderboardRowUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.LeaderboardYouUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeLeaderboardAction
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeLeaderboardEvent
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeLeaderboardViewModel
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PracticeLeaderboardViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repository = FakePracticeRepository()
    private val analyticsLogger: AnalyticsLogger = mockk(relaxed = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository.boardResult = { period, _ -> Either.Right(page(period, entry(1, 4821, 38.1), entry(2, 7048, 6.42))) }
        repository.standingResult = { period -> Either.Right(ranked(period, rank = 2, investor = 7048)) }
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.openBoard(): PracticeLeaderboardViewModel {
        val vm = PracticeLeaderboardViewModel(repository, analyticsLogger)
        backgroundScope.launch { vm.state.collect { } }
        advanceUntilIdle()
        return vm
    }

    @Test
    fun `should show this week's board with the user's own row marked and log the view`() = runTest(testDispatcher) {
        val vm = openBoard()

        val rows = vm.players.getValue(LeaderboardPeriod.Week).asSnapshot()

        assertThat(rows).containsExactly(
            LeaderboardRowUi(rank = 1, investorNumber = 4821, countryCode = "NG", returnPct = 38.1, isYou = false),
            LeaderboardRowUi(rank = 2, investorNumber = 7048, countryCode = "NG", returnPct = 6.42, isYou = true)
        ).inOrder()
        assertThat(vm.state.value.you).isEqualTo(
            LeaderboardYouUi.Ranked(rank = 2, players = 3_480, returnPct = 6.42, investorNumber = 7048)
        )
        verify { analyticsLogger.logEvent("practice-leaderboard-viewed", mapOf("period" to "week", "ranked" to true)) }
    }

    @Test
    fun `should show an unranked player before their first trade fills`() = runTest(testDispatcher) {
        repository.standingResult = { period ->
            Either.Right(ranked(period, rank = 0, investor = 7048).copy(ranked = false, rank = null, returnPct = null))
        }

        val vm = openBoard()

        assertThat(vm.state.value.you).isEqualTo(LeaderboardYouUi.Unranked)
        verify { analyticsLogger.logEvent("practice-leaderboard-viewed", mapOf("period" to "week", "ranked" to false)) }
    }

    @Test
    fun `should pass each player's flag through and drop a blank one`() = runTest(testDispatcher) {
        repository.boardResult = { period, _ ->
            Either.Right(
                page(
                    period,
                    entry(1, 4821, 38.1).copy(countryFlag = "https://flagcdn.com/h120/ng.png"),
                    entry(2, 7048, 6.42).copy(countryCode = "PK", countryFlag = " ")
                )
            )
        }
        val vm = openBoard()

        val rows = vm.players.getValue(LeaderboardPeriod.Week).asSnapshot()

        assertThat(rows.map { it.countryFlag }).containsExactly("https://flagcdn.com/h120/ng.png", null).inOrder()
    }

    @Test
    fun `should load the next page while the server says there is more`() = runTest(testDispatcher) {
        repository.boardResult = { period, page ->
            Either.Right(
                if (page == 1) {
                    page(period, entry(1, 4821, 38.1)).copy(hasMore = true)
                } else {
                    page(period, entry(21, 1097, 2.0))
                }
            )
        }
        val vm = openBoard()

        val rows = vm.players.getValue(LeaderboardPeriod.Week).asSnapshot { scrollTo(1) }

        assertThat(rows.map { it.rank }).containsExactly(1, 21).inOrder()
        assertThat(repository.boardRequests)
            .containsExactly(BoardRequest(LeaderboardPeriod.Week, 1), BoardRequest(LeaderboardPeriod.Week, 2))
            .inOrder()
    }

    @Test
    fun `should show a player once when a reshuffled board repeats them on the next page`() = runTest(testDispatcher) {
        repository.boardResult = { period, page ->
            Either.Right(
                if (page == 1) {
                    page(period, entry(1, 4821, 38.1), entry(2, 1097, 0.0)).copy(hasMore = true)
                } else {
                    page(period, entry(2, 1097, 0.0), entry(3, 2256, 0.0))
                }
            )
        }
        val vm = openBoard()

        val rows = vm.players.getValue(LeaderboardPeriod.Week).asSnapshot { scrollTo(2) }

        assertThat(rows.map { it.investorNumber }).containsExactly(4821L, 1097L, 2256L).inOrder()
    }

    @Test
    fun `should only load all time once it is selected`() = runTest(testDispatcher) {
        val vm = openBoard()
        assertThat(vm.state.value.openedPeriods).containsExactly(LeaderboardPeriod.Week)
        assertThat(repository.standingRequests).containsExactly(LeaderboardPeriod.Week)

        vm.handleEvent(PracticeLeaderboardEvent.SelectPeriod(LeaderboardPeriod.All))
        advanceUntilIdle()

        assertThat(vm.state.value.period).isEqualTo(LeaderboardPeriod.All)
        assertThat(vm.state.value.openedPeriods).containsExactly(LeaderboardPeriod.Week, LeaderboardPeriod.All)
            .inOrder()
        assertThat(repository.standingRequests).containsExactly(LeaderboardPeriod.Week, LeaderboardPeriod.All)
            .inOrder()
        verify { analyticsLogger.logEvent("practice-leaderboard-viewed", mapOf("period" to "all", "ranked" to true)) }
    }

    @Test
    fun `should still show the board when the user's own place fails to load`() = runTest(testDispatcher) {
        repository.standingResult = { _ -> Either.Left(Failure.ServerError) }

        val vm = openBoard()
        val rows = vm.players.getValue(LeaderboardPeriod.Week).asSnapshot()

        assertThat(vm.state.value.you).isEqualTo(LeaderboardYouUi.Failed)
        assertThat(rows.none { it.isYou }).isTrue()
        verify { analyticsLogger.logEvent("practice-leaderboard-viewed", mapOf("period" to "week")) }
    }

    @Test
    fun `should keep investors closed until the server can show their stocks`() = runTest(testDispatcher) {
        val vm = openBoard()

        vm.handleEvent(PracticeLeaderboardEvent.OpenHoldings(4821))
        advanceUntilIdle()

        assertThat(vm.state.value.canOpenHoldings).isFalse()
        assertThat(vm.state.value.holdings).isNull()
        assertThat(repository.holdingsRequests).isEmpty()
    }

    @Test
    fun `should show an investor's stocks in the server's order, with why they bought`() = runTest(testDispatcher) {
        showHoldings()
        repository.holdingsResult = {
            Either.Right(
                listOf(stock("NVDA", 38.1, growth), stock("AAPL", 4.0, null), stock("ZENITHBANK.NG", -2.4, null))
            )
        }
        val vm = openBoard()

        repository.holdingsResult = repository.holdingsResult.let { answer ->
            {
                delay(1_000)
                answer(it)
            }
        }
        vm.handleEvent(PracticeLeaderboardEvent.OpenHoldings(4821))
        runCurrent()
        assertThat(vm.state.value.holdings).isEqualTo(
            InvestorHoldingsUi(investorNumber = 4821, isYou = false, content = InvestorHoldingsContent.Loading)
        )
        advanceUntilIdle()

        assertThat(vm.state.value.holdings).isEqualTo(
            InvestorHoldingsUi(
                investorNumber = 4821,
                isYou = false,
                content = InvestorHoldingsContent.Loaded(
                    listOf(
                        InvestorStockUi("NVDA", "NVDA", null, 38.1, "Long-term growth"),
                        InvestorStockUi("AAPL", "AAPL", null, 4.0, null),
                        InvestorStockUi("ZENITHBANK.NG", "ZENITHBANK.NG", null, -2.4, null)
                    )
                )
            )
        )
        verify {
            analyticsLogger.logEvent("practice-leaderboard-investor-opened", mapOf("period" to "week", "own" to false))
        }
    }

    @Test
    fun `should open the company from another investor's stock and close their sheet`() = runTest(testDispatcher) {
        showHoldings()
        repository.holdingsResult = { Either.Right(listOf(stock("NVDA", 38.1, growth))) }
        val vm = openBoard()
        val actions = mutableListOf<PracticeLeaderboardAction>()
        backgroundScope.launch { vm.actions.collect { actions += it } }
        vm.handleEvent(PracticeLeaderboardEvent.OpenHoldings(4821))
        advanceUntilIdle()

        vm.handleEvent(PracticeLeaderboardEvent.OpenStock("NVDA"))
        runCurrent()

        assertThat(actions).containsExactly(PracticeLeaderboardAction.OpenCompany("NVDA"))
        assertThat(vm.state.value.holdings).isNull()
    }

    @Test
    fun `should say it failed and load again on retry`() = runTest(testDispatcher) {
        showHoldings()
        val vm = openBoard()

        vm.handleEvent(PracticeLeaderboardEvent.OpenHoldings(4821))
        advanceUntilIdle()
        assertThat(vm.state.value.holdings?.content).isEqualTo(InvestorHoldingsContent.Failed)

        repository.holdingsResult = { Either.Right(emptyList()) }
        vm.handleEvent(PracticeLeaderboardEvent.RetryHoldings)
        advanceUntilIdle()

        assertThat(vm.state.value.holdings?.content).isEqualTo(InvestorHoldingsContent.Loaded(emptyList()))
        assertThat(repository.holdingsRequests).containsExactly(4821L, 4821L)
    }

    @Test
    fun `should drop a slow answer once the sheet is closed`() = runTest(testDispatcher) {
        showHoldings()
        repository.holdingsResult = {
            delay(1_000)
            Either.Right(listOf(stock("NVDA", 38.1, growth)))
        }
        val vm = openBoard()

        vm.handleEvent(PracticeLeaderboardEvent.OpenHoldings(4821))
        vm.handleEvent(PracticeLeaderboardEvent.DismissHoldings)
        advanceUntilIdle()

        assertThat(vm.state.value.holdings).isNull()
    }

    @Test
    fun `should show your own stocks as others see them and offer to add a missing reason`() = runTest(testDispatcher) {
        showHoldings(reasons = listOf(growth))
        repository.account.value = FakePracticeRepository.account(
            holdings = listOf(
                FakePracticeRepository.holding("TSLA", "2"),
                FakePracticeRepository.holding("NVDA", "1").copy(reason = growth)
            )
        )
        repository.holdingsResult = { Either.Right(listOf(stock("NVDA", 38.1, growth), stock("TSLA", -1.4, null))) }
        val vm = openBoard()
        val actions = mutableListOf<PracticeLeaderboardAction>()
        backgroundScope.launch { vm.actions.collect { actions += it } }

        vm.handleEvent(PracticeLeaderboardEvent.OpenHoldings(7048))
        advanceUntilIdle()

        assertThat(vm.state.value.holdings).isEqualTo(
            InvestorHoldingsUi(
                investorNumber = 7048,
                isYou = true,
                content = InvestorHoldingsContent.Loaded(
                    listOf(
                        InvestorStockUi("NVDA", "NVDA", null, 38.1, "Long-term growth"),
                        InvestorStockUi("TSLA", "TSLA", null, -1.4, null, canAddReason = true)
                    )
                )
            )
        )

        vm.handleEvent(PracticeLeaderboardEvent.OpenStock("TSLA"))
        runCurrent()
        vm.handleEvent(PracticeLeaderboardEvent.OpenStock("NVDA"))
        runCurrent()

        assertThat(actions).containsExactly(
            PracticeLeaderboardAction.OpenReason("TSLA"),
            PracticeLeaderboardAction.OpenHolding("NVDA")
        ).inOrder()
        assertThat(vm.state.value.holdings).isNotNull()
    }

    @Test
    fun `should show a reason on your own sheet as soon as you add it`() = runTest(testDispatcher) {
        showHoldings(reasons = listOf(growth))
        repository.account.value =
            FakePracticeRepository.account(holdings = listOf(FakePracticeRepository.holding("TSLA", "2")))
        repository.holdingsResult = { Either.Right(listOf(stock("TSLA", -1.4, null))) }
        val vm = openBoard()
        vm.handleEvent(PracticeLeaderboardEvent.OpenHoldings(7048))
        advanceUntilIdle()

        repository.account.value = FakePracticeRepository.account(
            holdings = listOf(FakePracticeRepository.holding("TSLA", "2").copy(reason = growth))
        )
        advanceUntilIdle()

        assertThat(vm.state.value.holdings?.content).isEqualTo(
            InvestorHoldingsContent.Loaded(listOf(InvestorStockUi("TSLA", "TSLA", null, -1.4, "Long-term growth")))
        )
    }

    private val growth = PracticeReason("growth", "Long-term growth")

    private fun showHoldings(reasons: List<PracticeReason> = emptyList()) {
        repository.access.value = repository.access.value.copy(leaderboardHoldings = true, buyReasons = reasons)
    }

    private fun stock(ticker: String, gainPct: Double, reason: PracticeReason?) =
        InvestorHolding(ticker = ticker, name = ticker, logoUrl = null, gainPct = gainPct, reason = reason)

    private fun entry(rank: Int, investor: Long, returnPct: Double) =
        LeaderboardEntry(rank, investor, returnPct, countryCode = "NG", countryFlag = null)

    private fun page(period: LeaderboardPeriod, vararg entries: LeaderboardEntry) = LeaderboardPage(
        period = period,
        players = 3_480,
        asOf = null,
        page = 1,
        hasMore = false,
        entries = entries.toList()
    )

    private fun ranked(period: LeaderboardPeriod, rank: Int, investor: Long) = LeaderboardStanding(
        period = period,
        players = 3_480,
        asOf = null,
        ranked = true,
        rank = rank,
        investorNumber = investor,
        returnPct = 6.42,
        countryCode = "NG",
        countryFlag = null
    )
}
