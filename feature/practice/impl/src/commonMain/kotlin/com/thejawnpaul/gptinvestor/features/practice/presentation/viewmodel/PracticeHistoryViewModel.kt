package com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.filter
import androidx.paging.insertSeparators
import androidx.paging.map
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.features.practice.domain.model.DetailsRequest
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderSide
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeAccount
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeOrder
import com.thejawnpaul.gptinvestor.features.practice.domain.repository.IPracticeRepository
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.HistoryFilter
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.HistoryItem
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.HistorySummaryUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.PracticeHistoryUiState
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.toSaleDetails
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided

sealed interface PracticeHistoryEvent {
    data class SelectFilter(val filter: HistoryFilter) : PracticeHistoryEvent

    data class OpenTrade(val trade: HistoryItem.Trade) : PracticeHistoryEvent

    data object Back : PracticeHistoryEvent
}

sealed interface PracticeHistoryAction {
    data class OpenDetails(val request: DetailsRequest) : PracticeHistoryAction

    data class OpenCompany(val ticker: String) : PracticeHistoryAction

    data object GoBack : PracticeHistoryAction
}

@KoinViewModel
internal class PracticeHistoryViewModel(
    private val repository: IPracticeRepository,
    @Provided private val analyticsLogger: AnalyticsLogger
) : ViewModel() {

    private val zone = TimeZone.currentSystemDefault()
    private val filter = MutableStateFlow(HistoryFilter.All)
    private val summaries = MutableStateFlow<Map<HistoryFilter, HistorySummaryUi>>(emptyMap())

    private val opened = MutableStateFlow(setOf(HistoryFilter.All))

    val state: StateFlow<PracticeHistoryUiState> = combine(filter, summaries, opened) { filter, summaries, opened ->
        PracticeHistoryUiState(
            filter = filter,
            summary = summaries[filter],
            openedFilters = HistoryFilter.entries.filter { it in opened }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), PracticeHistoryUiState())

    private val tradesChanged = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val trades: Map<HistoryFilter, Flow<PagingData<HistoryItem>>> = HistoryFilter.entries.associateWith { filter ->
        tradesChanged.flatMapLatest {
            flow {
                val opened = if (filter == HistoryFilter.All) openingAccount()?.toOpenedItem() else null
                emitAll(
                    repository.tradesPaged(filter.side) { summary ->
                        summaries.update {
                            it + (filter to HistorySummaryUi(filter, summary.trades, summary.gainFromSales))
                        }
                    }.map { page -> page.toItems(opened) }
                )
            }
        }.cachedIn(viewModelScope)
    }

    private val _actions = MutableSharedFlow<PracticeHistoryAction>(extraBufferCapacity = 1)
    val actions: SharedFlow<PracticeHistoryAction> = _actions.asSharedFlow()

    init {
        analyticsLogger.logEvent(EVENT_HISTORY_VIEWED, emptyMap())
        viewModelScope.launch {
            repository.account.mapNotNull { it?.tradeCount }.distinctUntilChanged().drop(1).collect {
                tradesChanged.update { it + 1 }
            }
        }
    }

    fun handleEvent(event: PracticeHistoryEvent) {
        when (event) {
            is PracticeHistoryEvent.SelectFilter -> {
                opened.update { it + event.filter }
                filter.value = event.filter
            }
            is PracticeHistoryEvent.OpenTrade -> viewModelScope.launch {
                _actions.emit(open(event.trade))
            }
            PracticeHistoryEvent.Back -> viewModelScope.launch { _actions.emit(PracticeHistoryAction.GoBack) }
        }
    }

    private suspend fun open(trade: HistoryItem.Trade): PracticeHistoryAction = when {
        trade.sale != null -> PracticeHistoryAction.OpenDetails(DetailsRequest.Sale(trade.sale, SOURCE_TRADES))
        trade.side == OrderSide.Buy && repository.account.first()?.holdingShares(trade.ticker) != null ->
            PracticeHistoryAction.OpenDetails(DetailsRequest.Holding(trade.ticker, SOURCE_TRADES))
        else -> PracticeHistoryAction.OpenCompany(trade.ticker)
    }

    private fun PagingData<PracticeOrder>.toItems(opened: HistoryItem.AccountOpened?): PagingData<HistoryItem> {
        val today = Clock.System.now().toLocalDateTime(zone).date
        return filter { it.fill != null }
            .map<PracticeOrder, HistoryItem> { it.toItem(today) }
            .insertSeparators { before, after -> if (after == null && before != null) opened else null }
            .insertSeparators { before, after ->
                val at = after?.happenedAt()
                if (at != null && monthOf(at) != before?.happenedAt()?.let(::monthOf)) {
                    HistoryItem.Month(at = at, withYear = monthOf(at).year != today.year, key = "month_${after.key}")
                } else {
                    null
                }
            }
    }

    private fun HistoryItem.happenedAt(): Instant? = when (this) {
        is HistoryItem.Trade -> filledAt
        is HistoryItem.AccountOpened -> at
        is HistoryItem.Month -> null
    }

    private fun monthOf(at: Instant): MonthKey {
        val date = at.toLocalDateTime(zone).date
        return MonthKey(date.year, date.month.ordinal)
    }

    private fun PracticeOrder.toItem(today: LocalDate): HistoryItem {
        val fill = checkNotNull(fill)
        val filledAt = fill.filledAt ?: createdAt ?: Instant.DISTANT_PAST
        return HistoryItem.Trade(
            id = id,
            ticker = ticker,
            name = name,
            logoUrl = logoUrl,
            side = side,
            filledAt = filledAt,
            filledToday = filledAt.toLocalDateTime(zone).date == today,
            shares = fill.shares,
            price = fill.price,
            total = fill.total,
            gain = fill.gain,
            sale = toSaleDetails()
        )
    }

    private suspend fun openingAccount(): PracticeAccount? = repository.account.first()
        ?: (repository.refreshAccount().first() as? Either.Right)?.b

    private fun PracticeAccount.toOpenedItem(): HistoryItem.AccountOpened? =
        openedAt?.let { HistoryItem.AccountOpened(at = it, cash = startingCash) }

    private data class MonthKey(val year: Int, val month: Int)

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val SOURCE_TRADES = "trades"
        const val EVENT_HISTORY_VIEWED = "practice-history-viewed"
    }
}
