package com.thejawnpaul.gptinvestor.features.practice.presentation

import androidx.paging.testing.asSnapshot
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardEntry
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardPage
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardPeriod
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardStanding
import com.thejawnpaul.gptinvestor.features.practice.presentation.FakePracticeRepository.BoardRequest
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.LeaderboardRowUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.LeaderboardYouUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeLeaderboardAction
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeLeaderboardEvent
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeLeaderboardViewModel
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
    fun `should ask the user to trade before their first trade fills`() = runTest(testDispatcher) {
        repository.standingResult = { period ->
            Either.Right(ranked(period, rank = 0, investor = 7048).copy(ranked = false, rank = null, returnPct = null))
        }

        val vm = openBoard()
        vm.actions.test {
            vm.handleEvent(PracticeLeaderboardEvent.MakeTrade)
            assertThat(awaitItem()).isEqualTo(PracticeLeaderboardAction.FindStock)
        }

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
