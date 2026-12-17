package com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeFailure
import com.thejawnpaul.gptinvestor.features.practice.domain.model.StockSearchSection
import com.thejawnpaul.gptinvestor.features.practice.domain.repository.IPracticeRepository
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.FindStockContent
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.FindStockSectionUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.PortfolioStockUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.PracticeFindStockUiState
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.StockDetail
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided

sealed interface PracticeFindStockEvent {
    data class QueryChanged(val query: String) : PracticeFindStockEvent

    data object Retry : PracticeFindStockEvent

    data class OpenStock(val ticker: String, val market: String?) : PracticeFindStockEvent

    data object Back : PracticeFindStockEvent
}

sealed interface PracticeFindStockAction {
    data class OpenCompany(val ticker: String) : PracticeFindStockAction

    data object GoBack : PracticeFindStockAction
}

@OptIn(FlowPreview::class)
@KoinViewModel
internal class PracticeFindStockViewModel(
    private val repository: IPracticeRepository,
    @Provided private val analyticsLogger: AnalyticsLogger
) : ViewModel() {

    private val _state = MutableStateFlow(PracticeFindStockUiState())
    val state: StateFlow<PracticeFindStockUiState> = _state.asStateFlow()

    private val searches = MutableStateFlow(Search(query = "", attempt = 0))

    private val _actions = MutableSharedFlow<PracticeFindStockAction>(extraBufferCapacity = 1)
    val actions: SharedFlow<PracticeFindStockAction> = _actions.asSharedFlow()

    init {
        viewModelScope.launch {
            searches.debounce { if (it.query.isBlank() || it.attempt > 0) 0L else SEARCH_DEBOUNCE_MS }
                .collectLatest { search -> run(search.query.trim()) }
        }
    }

    fun handleEvent(event: PracticeFindStockEvent) {
        when (event) {
            is PracticeFindStockEvent.QueryChanged -> {
                _state.update { it.copy(query = event.query) }
                if (event.query.trim() != searches.value.query.trim()) {
                    searches.value = Search(query = event.query, attempt = 0)
                }
            }
            PracticeFindStockEvent.Retry -> searches.update { it.copy(attempt = it.attempt + 1) }
            is PracticeFindStockEvent.OpenStock -> {
                analyticsLogger.logEvent(
                    eventName = EVENT_STOCK_PICKED,
                    params = listOfNotNull(
                        "ticker" to event.ticker,
                        event.market?.let { "market" to it },
                        "searched" to searches.value.query.isNotBlank()
                    ).toMap()
                )
                _actions.tryEmit(PracticeFindStockAction.OpenCompany(event.ticker))
            }
            PracticeFindStockEvent.Back -> _actions.tryEmit(PracticeFindStockAction.GoBack)
        }
    }

    private suspend fun run(query: String) {
        if (_state.value.content !is FindStockContent.Sections) {
            _state.update { it.copy(content = FindStockContent.Loading) }
        }
        val content = when (val result = repository.search(query)) {
            is Either.Right -> when {
                result.b.isNotEmpty() -> FindStockContent.Sections(result.b.map { it.toUi() })
                query.isEmpty() -> FindStockContent.Prompt
                else -> FindStockContent.NoResults(query)
            }
            is Either.Left -> _state.value.content.takeIf {
                result.a is PracticeFailure.Busy && it is FindStockContent.Sections
            } ?: FindStockContent.Error
        }
        _state.update { it.copy(content = content) }
    }

    private data class Search(val query: String, val attempt: Int)

    private companion object {
        const val SEARCH_DEBOUNCE_MS = 300L
        const val EVENT_STOCK_PICKED = "practice-stock-picked"
    }
}

private fun StockSearchSection.toUi() = FindStockSectionUi(
    kind = kind,
    stocks = stocks.map {
        PortfolioStockUi(
            ticker = it.ticker,
            name = it.name,
            logoUrl = it.logoUrl,
            detail = StockDetail.Ticker(it.ticker),
            value = it.price,
            changePct = it.changePct,
            market = it.market
        )
    }
)
