package com.thejawnpaul.gptinvestor.features.practice.presentation

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.features.practice.domain.model.RealMoneyAmount
import com.thejawnpaul.gptinvestor.features.practice.domain.model.RealMoneyAnswer
import com.thejawnpaul.gptinvestor.features.practice.domain.model.RealMoneyAsk
import com.thejawnpaul.gptinvestor.features.practice.domain.model.RealMoneyCountry
import com.thejawnpaul.gptinvestor.features.practice.domain.model.RealMoneyMarket
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.CountryListUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.RealMoneyPrompt
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.RealMoneySheetUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.RealMoneyStepUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.EVENT_REAL_MONEY_AMOUNT_PICKED
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.EVENT_REAL_MONEY_ANSWERED
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.EVENT_REAL_MONEY_MARKET_PICKED
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.EVENT_REAL_MONEY_SHOWN
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.EVENT_REAL_MONEY_TELL_ME
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.RealMoneyAction
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.RealMoneyEvent
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.RealMoneyViewModel
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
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
class RealMoneyViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repository = FakePracticeRepository()
    private val analyticsLogger: AnalyticsLogger = mockk(relaxed = true)
    private val prompt = RealMoneyPrompt(
        orderId = "o3",
        ask = RealMoneyAsk(
            listOf(
                RealMoneyMarket(
                    id = "PK",
                    name = "Pakistan · PSX",
                    amounts = listOf(RealMoneyAmount("25000-100000", "Rs 25,000 to Rs 100,000"))
                ),
                RealMoneyMarket(
                    id = "US",
                    name = "US stocks",
                    amounts = listOf(RealMoneyAmount("0-100", "Under $100")),
                    place = "the US"
                ),
                RealMoneyMarket("other", "Somewhere else", emptyList())
            )
        )
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository.countriesResult = {
            Either.Right(
                listOf(
                    country("CI", "Côte d’Ivoire"),
                    country("TR", "Türkiye (Turkey)").copy(place = "Türkiye"),
                    country("UA", "Ukraine")
                )
            )
        }
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun country(code: String, name: String) =
        RealMoneyCountry(code, name, listOf(RealMoneyAmount("$code-1", "Under 1 $code")))

    private val RealMoneyViewModel.sheet: RealMoneySheetUi get() = requireNotNull(state.value.sheet)

    private fun TestScope.send(vm: RealMoneyViewModel, vararg events: RealMoneyEvent) {
        events.forEach { vm.handleEvent(it) }
        advanceUntilIdle()
    }

    private fun TestScope.openAsk(): RealMoneyViewModel {
        val vm = RealMoneyViewModel(repository, analyticsLogger)
        backgroundScope.launch { vm.state.collect { } }
        send(vm, RealMoneyEvent.Offer(prompt))
        send(vm, RealMoneyEvent.Shown)
        return vm
    }

    private fun TestScope.openCountries(): RealMoneyViewModel {
        val vm = openAsk()
        send(vm, RealMoneyEvent.Answer(true), RealMoneyEvent.Select("other"), RealMoneyEvent.Continue)
        return vm
    }

    private fun countryNames(vm: RealMoneyViewModel): List<String> =
        (((vm.sheet.step as RealMoneyStepUi.Country).content) as CountryListUi.Countries).options.map { it.label }

    @Test
    fun `should tell the server and log once when the question appears`() = runTest(testDispatcher) {
        val vm = openAsk()
        send(vm, RealMoneyEvent.Shown)

        assertThat(vm.sheet.step).isEqualTo(RealMoneyStepUi.Question)
        assertThat(repository.shownOrders).containsExactly("o3")
        verify(exactly = 1) { analyticsLogger.logEvent(EVENT_REAL_MONEY_SHOWN, emptyMap()) }
    }

    @Test
    fun `should send only no, close and thank them`() = runTest(testDispatcher) {
        val vm = openAsk()

        vm.actions.test {
            send(vm, RealMoneyEvent.Answer(false))
            assertThat(vm.sheet.closing).isTrue()
            send(vm, RealMoneyEvent.Closed)
            assertThat(awaitItem()).isEqualTo(RealMoneyAction.ThankForAnswer)
        }

        assertThat(vm.state.value.sheet).isNull()
        assertThat(repository.answers).containsExactly(RealMoneyAnswer(wouldTrade = false))
        verify { analyticsLogger.logEvent(EVENT_REAL_MONEY_ANSWERED, mapOf("answer" to "no")) }
    }

    @Test
    fun `should send each step in order for a listed market`() = runTest(testDispatcher) {
        val vm = openAsk()
        send(vm, RealMoneyEvent.Answer(true))
        assertThat((vm.sheet.step as RealMoneyStepUi.Market).canContinue).isFalse()
        send(vm, RealMoneyEvent.Select("PK"), RealMoneyEvent.Continue)
        send(vm, RealMoneyEvent.Select("25000-100000"), RealMoneyEvent.Continue)
        assertThat(vm.sheet.step).isEqualTo(RealMoneyStepUi.Thanks("Pakistan"))
        send(vm, RealMoneyEvent.Done)

        assertThat(vm.sheet.closing).isTrue()
        assertThat(repository.answers).containsExactly(
            RealMoneyAnswer(wouldTrade = true),
            RealMoneyAnswer(market = "PK"),
            RealMoneyAnswer(amount = "25000-100000")
        ).inOrder()
        val market = mapOf("market" to "PK")
        verify { analyticsLogger.logEvent(EVENT_REAL_MONEY_MARKET_PICKED, market) }
        verify { analyticsLogger.logEvent(EVENT_REAL_MONEY_AMOUNT_PICKED, market + ("amount" to "25000-100000")) }
    }

    @Test
    fun `should only promise to tell them when they ask for it`() = runTest(testDispatcher) {
        val vm = openAsk()
        send(vm, RealMoneyEvent.Answer(true), RealMoneyEvent.Select("PK"), RealMoneyEvent.Continue)
        send(vm, RealMoneyEvent.TellMe)
        assertThat(vm.sheet.closing).isFalse()

        send(vm, RealMoneyEvent.Select("25000-100000"), RealMoneyEvent.Continue, RealMoneyEvent.TellMe)

        assertThat(vm.sheet.closing).isTrue()
        assertThat(repository.answers.last()).isEqualTo(RealMoneyAnswer(notify = true))
        verify { analyticsLogger.logEvent(EVENT_REAL_MONEY_TELL_ME, mapOf("market" to "PK")) }
    }

    @Test
    fun `should send the country with the market and use its amounts and name`() = runTest(testDispatcher) {
        val vm = openCountries()
        assertThat(repository.answers).containsExactly(RealMoneyAnswer(wouldTrade = true))

        send(vm, RealMoneyEvent.Select("UA"), RealMoneyEvent.Continue)
        assertThat(repository.answers.last())
            .isEqualTo(RealMoneyAnswer(market = "other", country = "UA"))
        assertThat((vm.sheet.step as RealMoneyStepUi.Amount).options.map { it.id }).containsExactly("UA-1")

        send(vm, RealMoneyEvent.Select("UA-1"), RealMoneyEvent.Continue)
        assertThat((vm.sheet.step as RealMoneyStepUi.Thanks).place).isEqualTo("Ukraine")
    }

    @Test
    fun `should name the place the server sends in the thanks line`() = runTest(testDispatcher) {
        val market = openAsk()
        send(market, RealMoneyEvent.Answer(true), RealMoneyEvent.Select("US"), RealMoneyEvent.Continue)
        send(market, RealMoneyEvent.Select("0-100"), RealMoneyEvent.Continue)
        assertThat((market.sheet.step as RealMoneyStepUi.Thanks).place).isEqualTo("the US")

        val country = openCountries()
        send(country, RealMoneyEvent.Select("TR"), RealMoneyEvent.Continue)
        send(country, RealMoneyEvent.Select("TR-1"), RealMoneyEvent.Continue)
        assertThat((country.sheet.step as RealMoneyStepUi.Thanks).place).isEqualTo("Türkiye")
    }

    @Test
    fun `should find countries anywhere in the name without case or accents`() = runTest(testDispatcher) {
        val vm = openCountries()

        send(vm, RealMoneyEvent.CountryQueryChanged("TURK"))
        assertThat(countryNames(vm)).containsExactly("Türkiye (Turkey)")
        send(vm, RealMoneyEvent.CountryQueryChanged("cote d'iv"))
        assertThat(countryNames(vm)).containsExactly("Côte d’Ivoire")
        send(vm, RealMoneyEvent.CountryQueryChanged("ÜKR"))
        assertThat(countryNames(vm)).containsExactly("Ukraine")
        send(vm, RealMoneyEvent.CountryQueryChanged("zzz"))
        assertThat((vm.sheet.step as RealMoneyStepUi.Country).content).isEqualTo(CountryListUi.NoMatches)
    }

    @Test
    fun `should not continue with a country the search has hidden`() = runTest(testDispatcher) {
        val vm = openCountries()

        send(vm, RealMoneyEvent.Select("UA"), RealMoneyEvent.CountryQueryChanged("turk"))

        assertThat((vm.sheet.step as RealMoneyStepUi.Country).canContinue).isFalse()
    }

    @Test
    fun `should load countries again after a failure`() = runTest(testDispatcher) {
        val loaded = repository.countriesResult
        repository.countriesResult = { Either.Left(Failure.NetworkConnection) }
        val vm = openCountries()
        assertThat((vm.sheet.step as RealMoneyStepUi.Country).content).isEqualTo(CountryListUi.Error)

        repository.countriesResult = loaded
        send(vm, RealMoneyEvent.RetryCountries)

        assertThat(countryNames(vm)).hasSize(3)
    }

    @Test
    fun `should wait for one answer to save before sending the next`() = runTest(testDispatcher) {
        val first = CompletableDeferred<Unit>()
        repository.answerResult = {
            if (it.wouldTrade == true) first.await()
            Either.Right(Unit)
        }
        val vm = openAsk()

        send(vm, RealMoneyEvent.Answer(true), RealMoneyEvent.Select("PK"), RealMoneyEvent.Continue)
        assertThat(repository.answers).hasSize(1)

        first.complete(Unit)
        advanceUntilIdle()
        assertThat(repository.answers).hasSize(2)
    }

    @Test
    fun `should carry an answer that didn't save into the next one`() = runTest(testDispatcher) {
        repository.answerResult = { Either.Left(Failure.NetworkConnection) }
        val vm = openAsk()
        send(vm, RealMoneyEvent.Answer(true))

        repository.answerResult = { Either.Right(Unit) }
        send(vm, RealMoneyEvent.Select("PK"), RealMoneyEvent.Continue)

        assertThat(repository.answers.last())
            .isEqualTo(RealMoneyAnswer(wouldTrade = true, market = "PK"))
    }

    @Test
    fun `should send nothing when closed without an answer`() = runTest(testDispatcher) {
        val vm = openAsk()

        send(vm, RealMoneyEvent.Closed)

        assertThat(vm.state.value.sheet).isNull()
        assertThat(repository.answers).isEmpty()
    }

    @Test
    fun `should send answers that didn't save once more when closed`() = runTest(testDispatcher) {
        val vm = openAsk()
        send(vm, RealMoneyEvent.Answer(true), RealMoneyEvent.Select("PK"), RealMoneyEvent.Continue)
        repository.answerResult = { Either.Left(Failure.NetworkConnection) }
        send(vm, RealMoneyEvent.Select("25000-100000"), RealMoneyEvent.Continue)

        repository.answerResult = { Either.Right(Unit) }
        send(vm, RealMoneyEvent.Done, RealMoneyEvent.Closed)

        val amount = RealMoneyAnswer(amount = "25000-100000")
        assertThat(repository.answers.takeLast(2)).containsExactly(amount, amount)
    }

    @Test
    fun `should drop answers that never saved when a new question opens`() = runTest(testDispatcher) {
        val vm = openAsk()
        repository.answerResult = { Either.Left(Failure.NetworkConnection) }
        send(vm, RealMoneyEvent.Answer(true), RealMoneyEvent.Closed)
        repository.answers.clear()

        send(vm, RealMoneyEvent.Offer(prompt.copy(orderId = "o4")))
        send(vm, RealMoneyEvent.Closed)

        assertThat(repository.answers).isEmpty()
    }
}
