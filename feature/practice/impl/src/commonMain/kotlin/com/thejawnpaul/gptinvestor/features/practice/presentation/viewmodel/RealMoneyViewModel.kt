package com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.features.practice.domain.foldForSearch
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeFailure
import com.thejawnpaul.gptinvestor.features.practice.domain.model.RealMoneyAmount
import com.thejawnpaul.gptinvestor.features.practice.domain.model.RealMoneyAnswer
import com.thejawnpaul.gptinvestor.features.practice.domain.model.RealMoneyCountry
import com.thejawnpaul.gptinvestor.features.practice.domain.model.RealMoneyMarket
import com.thejawnpaul.gptinvestor.features.practice.domain.repository.IPracticeRepository
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.CountryListUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.RealMoneyMessage
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.RealMoneyOptionUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.RealMoneyPrompt
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.RealMoneySheetUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.RealMoneyStepUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.RealMoneyUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided

sealed interface RealMoneyEvent {
    data class Offer(val prompt: RealMoneyPrompt) : RealMoneyEvent

    data object Shown : RealMoneyEvent

    data class Answer(val wouldTrade: Boolean) : RealMoneyEvent

    data class Select(val id: String) : RealMoneyEvent

    data class CountryQueryChanged(val query: String) : RealMoneyEvent

    data object RetryCountries : RealMoneyEvent

    data object Continue : RealMoneyEvent

    data object Notify : RealMoneyEvent

    data object Done : RealMoneyEvent

    data object Closed : RealMoneyEvent
}

sealed interface RealMoneyAction {
    data class ShowMessage(val message: RealMoneyMessage) : RealMoneyAction
}

@KoinViewModel
internal class RealMoneyViewModel(
    private val repository: IPracticeRepository,
    @Provided private val analyticsLogger: AnalyticsLogger
) : ViewModel() {

    private val ask = MutableStateFlow<OpenAsk?>(null)
    private val countries = MutableStateFlow<CountryLoad>(CountryLoad.Loading)
    private val sending = Mutex()
    private var unsaved = RealMoneyAnswer()
    private var countriesJob: Job? = null

    val state: StateFlow<RealMoneyUiState> = combine(ask, countries) { ask, countries ->
        RealMoneyUiState(sheet = ask?.toUi(countries))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), RealMoneyUiState())

    private val _actions = MutableSharedFlow<RealMoneyAction>(extraBufferCapacity = 1)
    val actions: SharedFlow<RealMoneyAction> = _actions.asSharedFlow()

    fun handleEvent(event: RealMoneyEvent) {
        when (event) {
            is RealMoneyEvent.Offer -> ask.value = OpenAsk(event.prompt)
            RealMoneyEvent.Shown -> shown()
            is RealMoneyEvent.Answer -> answer(event.wouldTrade)
            is RealMoneyEvent.Select -> edit { it.select(event.id) }
            is RealMoneyEvent.CountryQueryChanged -> edit { it.search(event.query) }
            RealMoneyEvent.RetryCountries -> loadCountries()
            RealMoneyEvent.Continue -> next()
            RealMoneyEvent.Notify -> notifyWhenReady()
            RealMoneyEvent.Done -> edit { it.copy(closing = true) }
            RealMoneyEvent.Closed -> closed()
        }
    }

    private fun edit(change: (OpenAsk) -> OpenAsk) = ask.update { if (it == null || it.closing) it else change(it) }

    private fun shown() {
        val current = ask.value ?: return
        if (current.shown) return
        ask.value = current.copy(shown = true)
        analyticsLogger.logEvent(eventName = EVENT_REAL_MONEY_SHOWN, params = emptyMap())
        viewModelScope.launch { repository.markRealMoneyAskShown(current.prompt.orderId) }
    }

    private fun answer(wouldTrade: Boolean) {
        val current = ask.value ?: return
        if (current.closing || current.step != Step.Question) return
        log(EVENT_REAL_MONEY_ANSWERED, "answer" to if (wouldTrade) "yes" else "no")
        viewModelScope.launch { save(RealMoneyAnswer(wouldTrade = wouldTrade)) }
        if (wouldTrade) {
            ask.value = current.copy(step = Step.Market)
            if (countries.value !is CountryLoad.Loaded) loadCountries()
        } else {
            ask.value = current.copy(closing = true, message = RealMoneyMessage.Answered)
        }
    }

    private fun next() {
        val current = ask.value ?: return
        if (current.closing) return
        when (current.step) {
            Step.Market -> {
                val market = current.market ?: return
                if (market.needsCountry) {
                    ask.value = current.copy(step = Step.Country)
                } else {
                    marketPicked(current, RealMoneyAnswer(market = market.id))
                }
            }
            Step.Country -> {
                val market = current.market ?: return
                val country = current.country ?: return
                marketPicked(current, RealMoneyAnswer(market = market.id, country = country.code))
            }
            Step.Amount -> {
                val amount = current.amount ?: return
                log(EVENT_REAL_MONEY_AMOUNT_PICKED, *current.placeParams(), "amount" to amount.id)
                viewModelScope.launch { save(RealMoneyAnswer(amount = amount.id)) }
                ask.value = current.copy(step = Step.Thanks)
            }
            Step.Question, Step.Thanks -> Unit
        }
    }

    private fun marketPicked(current: OpenAsk, answer: RealMoneyAnswer) {
        log(EVENT_REAL_MONEY_MARKET_PICKED, *current.placeParams())
        viewModelScope.launch { save(answer) }
        ask.value = current.copy(step = Step.Amount)
    }

    private fun notifyWhenReady() {
        val current = ask.value ?: return
        if (current.closing || current.saving || current.step != Step.Thanks) return
        log(EVENT_REAL_MONEY_NOTIFY_TAPPED, *current.placeParams())
        ask.value = current.copy(saving = true, failed = false)
        viewModelScope.launch {
            val saved = save(RealMoneyAnswer(notify = true))
            ask.update { open ->
                when {
                    open?.prompt?.orderId != current.prompt.orderId || open.closing -> open
                    saved -> open.copy(saving = false, closing = true, message = RealMoneyMessage.WillNotify)
                    else -> open.copy(saving = false, failed = true)
                }
            }
        }
    }

    private fun closed() {
        val message = ask.value?.message
        ask.value = null
        viewModelScope.launch { resendUnsaved() }
        if (message != null) _actions.tryEmit(RealMoneyAction.ShowMessage(message))
    }

    private suspend fun save(answer: RealMoneyAnswer): Boolean = sending.withLock {
        send(if (answer.wouldTrade != null) answer else unsaved + answer)
    }

    private suspend fun resendUnsaved() = sending.withLock {
        if (unsaved != RealMoneyAnswer()) send(unsaved)
    }

    private suspend fun send(body: RealMoneyAnswer): Boolean {
        val result = repository.saveRealMoneyAnswer(body)
        unsaved = if (result is Either.Left && result.a != PracticeFailure.InvalidAnswer) body else RealMoneyAnswer()
        return result is Either.Right
    }

    private fun loadCountries() {
        if (countriesJob?.isActive == true) return
        countries.value = CountryLoad.Loading
        countriesJob = viewModelScope.launch {
            countries.value = when (val result = repository.getRealMoneyCountries()) {
                is Either.Right -> CountryLoad.Loaded(result.b.map { SearchableCountry(it, foldForSearch(it.name)) })
                is Either.Left -> CountryLoad.Failed
            }
        }
    }

    private fun OpenAsk.select(id: String): OpenAsk = when (step) {
        Step.Market -> copy(market = prompt.ask.markets.firstOrNull { it.id == id })
        Step.Country -> copy(country = countries.value.all().firstOrNull { it.country.code == id }?.country)
        Step.Amount -> copy(amount = amounts.firstOrNull { it.id == id })
        Step.Question, Step.Thanks -> this
    }

    private fun OpenAsk.search(query: String): OpenAsk = copy(
        query = query,
        country = country?.takeIf { foldForSearch(it.name).contains(foldForSearch(query)) }
    )

    private fun log(event: String, vararg params: Pair<String, Any>) {
        analyticsLogger.logEvent(eventName = event, params = params.toMap())
    }

    private fun OpenAsk.placeParams(): Array<Pair<String, Any>> = listOfNotNull(
        market?.let { "market" to it.id },
        country?.takeIf { market?.needsCountry == true }?.let { "country" to it.code }
    ).toTypedArray()

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

internal const val EVENT_REAL_MONEY_SHOWN = "practice-real-money-shown"
internal const val EVENT_REAL_MONEY_ANSWERED = "practice-real-money-answered"
internal const val EVENT_REAL_MONEY_MARKET_PICKED = "practice-real-money-market-picked"
internal const val EVENT_REAL_MONEY_AMOUNT_PICKED = "practice-real-money-amount-picked"
internal const val EVENT_REAL_MONEY_NOTIFY_TAPPED = "practice-real-money-notify-tapped"

private enum class Step { Question, Market, Country, Amount, Thanks }

private data class SearchableCountry(val country: RealMoneyCountry, val folded: String)

private sealed interface CountryLoad {
    data object Loading : CountryLoad

    data object Failed : CountryLoad

    data class Loaded(val countries: List<SearchableCountry>) : CountryLoad

    fun all(): List<SearchableCountry> = (this as? Loaded)?.countries.orEmpty()
}

private data class OpenAsk(
    val prompt: RealMoneyPrompt,
    val step: Step = Step.Question,
    val market: RealMoneyMarket? = null,
    val query: String = "",
    val country: RealMoneyCountry? = null,
    val amount: RealMoneyAmount? = null,
    val saving: Boolean = false,
    val failed: Boolean = false,
    val shown: Boolean = false,
    val closing: Boolean = false,
    val message: RealMoneyMessage? = null
) {
    val amounts: List<RealMoneyAmount>
        get() = if (market?.needsCountry == true) country?.amounts.orEmpty() else market?.amounts.orEmpty()

    private val place: String
        get() = if (market?.needsCountry == true) {
            country?.let { it.place ?: it.name }.orEmpty()
        } else {
            market?.let { it.place ?: it.name.substringBefore(EXCHANGE_SEPARATOR) }.orEmpty()
        }

    fun toUi(countries: CountryLoad): RealMoneySheetUi = RealMoneySheetUi(
        orderId = prompt.orderId,
        step = when (step) {
            Step.Question -> RealMoneyStepUi.Question
            Step.Market -> RealMoneyStepUi.Market(
                options = prompt.ask.markets.map { RealMoneyOptionUi(it.id, it.name, it.id == market?.id) },
                canContinue = market != null
            )
            Step.Country -> RealMoneyStepUi.Country(
                query = query,
                content = countryList(countries),
                canContinue = country != null
            )
            Step.Amount -> RealMoneyStepUi.Amount(
                options = amounts.map { RealMoneyOptionUi(it.id, it.label, it.id == amount?.id) },
                canContinue = amount != null
            )
            Step.Thanks -> RealMoneyStepUi.Thanks(place = place, saving = saving, failed = failed)
        },
        closing = closing
    )

    private fun countryList(load: CountryLoad): CountryListUi = when (load) {
        CountryLoad.Loading -> CountryListUi.Loading
        CountryLoad.Failed -> CountryListUi.Error
        is CountryLoad.Loaded -> {
            val typed = foldForSearch(query)
            load.countries.filter { it.folded.contains(typed) }
                .map { RealMoneyOptionUi(it.country.code, it.country.name, it.country.code == country?.code) }
                .takeIf { it.isNotEmpty() }
                ?.let { CountryListUi.Countries(it) }
                ?: CountryListUi.NoMatches
        }
    }

    private companion object {
        const val EXCHANGE_SEPARATOR = " · "
    }
}
