package com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.features.practice.data.remote.key
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardPeriod
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderStatus
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeAccount
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeFailure
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeOrder
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeSuggestion
import com.thejawnpaul.gptinvestor.features.practice.domain.repository.IPracticeRepository
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.CancelSheetUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.CheckInRowUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.PortfolioContent
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.PortfolioStockUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.PracticePortfolioUiState
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.StockDetail
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.WaitingOrderUi
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided

sealed interface PracticePortfolioEvent {
    data object Refresh : PracticePortfolioEvent

    data object Retry : PracticePortfolioEvent

    data class OpenWaitingOrder(val id: String) : PracticePortfolioEvent

    data object DismissCancel : PracticePortfolioEvent

    data object ConfirmCancel : PracticePortfolioEvent
}

sealed interface PracticePortfolioAction {
    data object Cancelled : PracticePortfolioAction

    data object AlreadyFilled : PracticePortfolioAction

    data object CancelFailed : PracticePortfolioAction
}

@KoinViewModel
internal class PracticePortfolioViewModel(
    private val repository: IPracticeRepository,
    @Provided private val analyticsLogger: AnalyticsLogger
) : ViewModel() {

    private val load = MutableStateFlow(Load.Loading)
    private val suggestions = MutableStateFlow<List<PracticeSuggestion>>(emptyList())
    private val cancel = MutableStateFlow<CancelDraft?>(null)
    private val rank = MutableStateFlow<Int?>(null)
    private val hero = combine(rank, repository.access) { rank, access -> HeroExtras(rank, access.shareCards) }
    private var refreshJob: Job? = null
    private var cancelJob: Job? = null
    private var rankJob: Job? = null
    private var suggestionsLoaded = false

    init {
        viewModelScope.launch {
            repository.account.map { it?.isEmpty() == true }.distinctUntilChanged().filter { it }.collect {
                if (!suggestionsLoaded) loadSuggestions()
            }
        }
        viewModelScope.launch {
            repository.account.mapNotNull { it?.tradeCount }.distinctUntilChanged().drop(1).collect { loadRank() }
        }
    }

    val state: StateFlow<PracticePortfolioUiState> =
        combine(repository.account, load, suggestions, cancel, hero) { account, load, suggestions, cancel, hero ->
            val now = Clock.System.now()
            PracticePortfolioUiState(
                content = when {
                    account != null -> account.toContent(suggestions, now, hero)
                    load == Load.Failed -> PortfolioContent.Error
                    else -> PortfolioContent.Loading
                },
                cancelSheet = cancel?.let { draft ->
                    account?.openOrders?.firstOrNull { it.id == draft.id && it.status == OrderStatus.Queued }
                        ?.let { CancelSheetUi(order = it.toUi(now), isCancelling = draft.isCancelling) }
                }
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), PracticePortfolioUiState())

    private val _actions = MutableSharedFlow<PracticePortfolioAction>(extraBufferCapacity = 1)
    val actions: SharedFlow<PracticePortfolioAction> = _actions.asSharedFlow()

    fun handleEvent(event: PracticePortfolioEvent) {
        when (event) {
            PracticePortfolioEvent.Refresh -> refresh()
            PracticePortfolioEvent.Retry -> {
                load.value = Load.Loading
                refresh()
            }
            is PracticePortfolioEvent.OpenWaitingOrder -> cancel.value = CancelDraft(event.id, isCancelling = false)
            PracticePortfolioEvent.DismissCancel -> cancel.value = null
            PracticePortfolioEvent.ConfirmCancel -> confirmCancel()
        }
    }

    private fun refresh() {
        loadRank()
        if (refreshJob?.isActive == true) return
        refreshJob = viewModelScope.launch {
            val result = repository.refreshAccount().first()
            load.value = if (result is Either.Right) Load.Loaded else Load.Failed
        }
    }

    private fun loadRank() {
        if (rankJob?.isActive == true) return
        rankJob = viewModelScope.launch {
            val standing = (repository.getStanding(LeaderboardPeriod.Week).first() as? Either.Right)?.b
            if (standing != null) rank.value = standing.rank?.takeIf { standing.ranked }
        }
    }

    private suspend fun loadSuggestions() {
        val result = repository.getSuggestions().first()
        if (result is Either.Right) {
            suggestionsLoaded = true
            suggestions.value = result.b
        }
    }

    private fun confirmCancel() {
        val draft = cancel.value ?: return
        if (cancelJob?.isActive == true) return
        cancel.value = draft.copy(isCancelling = true)
        cancelJob = viewModelScope.launch {
            val order = repository.account.first()?.openOrders?.firstOrNull { it.id == draft.id }
            val result = repository.cancelOrder(draft.id).first()
            cancel.update { null }
            val action = when {
                result is Either.Right -> {
                    order?.let {
                        analyticsLogger.logEvent(
                            eventName = EVENT_ORDER_CANCELLED,
                            params = mapOf("ticker" to it.ticker, "market" to it.market, "side" to it.side.key)
                        )
                    }
                    PracticePortfolioAction.Cancelled
                }
                (result as? Either.Left)?.a is PracticeFailure.NotCancellable -> {
                    repository.refreshAccount().first()
                    PracticePortfolioAction.AlreadyFilled
                }
                else -> PracticePortfolioAction.CancelFailed
            }
            _actions.emit(action)
        }
    }

    private enum class Load { Loading, Loaded, Failed }

    private data class CancelDraft(val id: String, val isCancelling: Boolean)

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val EVENT_ORDER_CANCELLED = "practice-order-cancelled"
    }
}

private data class HeroExtras(val rank: Int?, val canShare: Boolean)

private fun PracticeAccount.isEmpty() = holdings.isEmpty() && openOrders.none { it.status == OrderStatus.Queued }

private fun PracticeAccount.toContent(suggestions: List<PracticeSuggestion>, now: Instant, hero: HeroExtras) =
    if (isEmpty()) {
        PortfolioContent.Empty(
            cash = cash,
            suggestions = suggestions.map {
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
    } else {
        PortfolioContent.Portfolio(
            total = valuation.total,
            returnPct = valuation.returnPct,
            cash = cash,
            tradeCount = tradeCount,
            leaderboardRank = hero.rank,
            canShare = hero.canShare,
            checkIn = checkIn?.let { reminder ->
                holdings.firstOrNull { it.ticker == reminder.ticker }?.let {
                    CheckInRowUi(ticker = reminder.ticker, name = reminder.name, hasReason = it.reason != null)
                }
            },
            waitingOrders = openOrders.filter { it.status == OrderStatus.Queued }.map { it.toUi(now) },
            holdings = holdings.sortedByDescending { it.value.amount }.map {
                PortfolioStockUi(
                    ticker = it.ticker,
                    name = it.name,
                    logoUrl = it.logoUrl,
                    detail = StockDetail.Shares(it.shares),
                    value = it.value,
                    changePct = it.gainPct,
                    market = it.market
                )
            }
        )
    }

private fun PracticeOrder.toUi(now: Instant) = WaitingOrderUi(
    id = id,
    ticker = ticker,
    name = name,
    logoUrl = logoUrl,
    side = side,
    amount = amount,
    shares = sharesRequested,
    fillsAt = fillsAt,
    canCancel = cancellableUntil?.let { now < it } ?: true
)
