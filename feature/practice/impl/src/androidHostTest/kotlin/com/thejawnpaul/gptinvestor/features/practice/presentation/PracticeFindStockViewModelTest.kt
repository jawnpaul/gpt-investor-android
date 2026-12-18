package com.thejawnpaul.gptinvestor.features.practice.presentation

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeFailure
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeStockQuote
import com.thejawnpaul.gptinvestor.features.practice.domain.model.SearchSectionKind
import com.thejawnpaul.gptinvestor.features.practice.domain.model.StockSearchSection
import com.thejawnpaul.gptinvestor.features.practice.presentation.FakePracticeRepository.Companion.usd
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.FindStockContent
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeFindStockAction
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeFindStockEvent
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeFindStockViewModel
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PracticeFindStockViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repository = FakePracticeRepository()
    private val analyticsLogger: AnalyticsLogger = mockk(relaxed = true)

    private val idle = listOf(
        StockSearchSection(SearchSectionKind.Watchlist, listOf(quote("AAPL"))),
        StockSearchSection(SearchSectionKind.MostPractised, listOf(quote("NVDA")))
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository.searchResult = { query ->
            Either.Right(
                if (query.isEmpty()) {
                    idle
                } else {
                    listOf(
                        StockSearchSection(SearchSectionKind.Results, listOf(quote("APP")))
                    )
                }
            )
        }
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.open(): PracticeFindStockViewModel {
        val vm = PracticeFindStockViewModel(repository, analyticsLogger)
        advanceUntilIdle()
        return vm
    }

    private val PracticeFindStockViewModel.sections
        get() = (state.value.content as FindStockContent.Sections).sections

    @Test
    fun `should show the watchlist and most practised before typing`() = runTest(testDispatcher) {
        val vm = open()

        assertThat(repository.searches).containsExactly("")
        assertThat(vm.sections.map { it.kind })
            .containsExactly(SearchSectionKind.Watchlist, SearchSectionKind.MostPractised).inOrder()
    }

    @Test
    fun `should search once typing pauses`() = runTest(testDispatcher) {
        val vm = open()

        vm.handleEvent(PracticeFindStockEvent.QueryChanged("a"))
        advanceTimeBy(100)
        vm.handleEvent(PracticeFindStockEvent.QueryChanged("ap"))
        advanceTimeBy(100)
        vm.handleEvent(PracticeFindStockEvent.QueryChanged("app"))
        advanceUntilIdle()

        assertThat(repository.searches).containsExactly("", "app").inOrder()
        assertThat(vm.sections.single().kind).isEqualTo(SearchSectionKind.Results)
    }

    @Test
    fun `should say nothing matched`() = runTest(testDispatcher) {
        repository.searchResult = { query -> Either.Right(if (query.isEmpty()) idle else emptyList()) }
        val vm = open()

        vm.handleEvent(PracticeFindStockEvent.QueryChanged("zzz"))
        advanceUntilIdle()

        assertThat(vm.state.value.content).isEqualTo(FindStockContent.NoResults("zzz"))
    }

    @Test
    fun `should keep the results shown when the server is busy`() = runTest(testDispatcher) {
        val vm = open()
        repository.searchResult = { Either.Left(PracticeFailure.Busy) }

        vm.handleEvent(PracticeFindStockEvent.QueryChanged("app"))
        advanceUntilIdle()

        assertThat(vm.sections.map { it.kind })
            .containsExactly(SearchSectionKind.Watchlist, SearchSectionKind.MostPractised).inOrder()
    }

    @Test
    fun `should show the error and search again on retry`() = runTest(testDispatcher) {
        val working = repository.searchResult
        repository.searchResult = { Either.Left(Failure.NetworkConnection) }
        val vm = open()
        assertThat(vm.state.value.content).isEqualTo(FindStockContent.Error)

        repository.searchResult = working
        vm.handleEvent(PracticeFindStockEvent.Retry)
        advanceUntilIdle()

        assertThat(vm.sections).hasSize(2)
    }

    @Test
    fun `should open the company and log the pick`() = runTest(testDispatcher) {
        val vm = open()

        vm.actions.test {
            vm.handleEvent(PracticeFindStockEvent.OpenStock("NVDA", "US"))
            assertThat(awaitItem()).isEqualTo(PracticeFindStockAction.OpenCompany("NVDA"))
        }
        verify {
            analyticsLogger.logEvent(
                "practice-stock-picked",
                mapOf("ticker" to "NVDA", "market" to "US", "searched" to false)
            )
        }
    }

    private fun quote(ticker: String) = PracticeStockQuote(
        ticker = ticker,
        name = ticker,
        market = "US",
        logoUrl = null,
        price = usd(10_000),
        changePct = 1.0
    )

    @Test
    fun `should ask for a search when there is nothing to suggest`() = runTest(testDispatcher) {
        repository.searchResult = { Either.Right(emptyList()) }

        val vm = open()

        assertThat(vm.state.value.content).isEqualTo(FindStockContent.Prompt)
    }
}
