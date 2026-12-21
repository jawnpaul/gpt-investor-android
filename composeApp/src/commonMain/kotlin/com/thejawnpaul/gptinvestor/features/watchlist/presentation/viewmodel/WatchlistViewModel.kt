package com.thejawnpaul.gptinvestor.features.watchlist.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.core.functional.onSuccess
import com.thejawnpaul.gptinvestor.core.preferences.AppPreferences
import com.thejawnpaul.gptinvestor.features.billing.domain.repository.IBillingRepository
import com.thejawnpaul.gptinvestor.features.company.domain.repository.ICompanyRepository
import com.thejawnpaul.gptinvestor.features.onboarding.presentation.AlertsQuestionController
import com.thejawnpaul.gptinvestor.features.onboarding.presentation.AlertsQuestionEvent
import com.thejawnpaul.gptinvestor.features.practice.EVENT_PRACTICE_PORTFOLIO_VIEWED
import com.thejawnpaul.gptinvestor.features.practice.PORTFOLIO_SOURCE_LAST_SIDE
import com.thejawnpaul.gptinvestor.features.practice.PORTFOLIO_SOURCE_SWITCH
import com.thejawnpaul.gptinvestor.features.practice.domain.PracticeAvailability
import com.thejawnpaul.gptinvestor.features.practice.domain.PracticeTrading
import com.thejawnpaul.gptinvestor.features.practice.practiceSourceParams
import com.thejawnpaul.gptinvestor.features.premium.domain.PREMIUM_SOURCE_WATCHLIST_FULL
import com.thejawnpaul.gptinvestor.features.premium.domain.PremiumEventBus
import com.thejawnpaul.gptinvestor.features.watchlist.domain.WatchlistFailure
import com.thejawnpaul.gptinvestor.features.watchlist.domain.WatchlistRepository
import com.thejawnpaul.gptinvestor.features.watchlist.presentation.state.PopularStockUiModel
import com.thejawnpaul.gptinvestor.features.watchlist.presentation.state.WatchlistLoadError
import com.thejawnpaul.gptinvestor.features.watchlist.presentation.state.WatchlistUiState
import kotlin.time.Clock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided

private const val PREMIUM_SOURCE_WATCHLIST = "watchlist"

@OptIn(ExperimentalCoroutinesApi::class)
@KoinViewModel
class WatchlistViewModel(
    private val watchlistRepository: WatchlistRepository,
    private val companyRepository: ICompanyRepository,
    private val premiumEventBus: PremiumEventBus,
    billingRepository: IBillingRepository,
    @Provided private val analyticsLogger: AnalyticsLogger,
    private val alertsQuestionController: AlertsQuestionController,
    private val practiceAvailability: PracticeAvailability,
    private val practiceTrading: PracticeTrading,
    private val appPreferences: AppPreferences
) : ViewModel() {

    val alertsQuestion = alertsQuestionController.state

    init {
        alertsQuestionController.bind(viewModelScope)
    }

    fun onAlertsQuestionEvent(event: AlertsQuestionEvent) = alertsQuestionController.handleEvent(event)
    private val _uiState = MutableStateFlow(WatchlistUiState(isLoading = true))
    private val retryRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    // Loads when the screen starts collecting, and again after any add/remove anywhere in the app
    // (e.g. company detail), a retry, or a verified purchase, so the tab never shows a stale list.
    private val reloads = merge(watchlistRepository.changes, retryRequests, billingRepository.purchaseVerified)
        .onStart { emit(Unit) }
        .transformLatest<Unit, WatchlistUiState> { loadWatchlist() }

    private val practiceView = MutableStateFlow(false)

    val uiState: StateFlow<WatchlistUiState> =
        merge(
            combine(_uiState, practiceAvailability.access, practiceView) { state, access, practiceView ->
                val showSwitch = access.isOn && !state.requiresSignUp
                state.copy(showPracticeSwitch = showSwitch, isPracticeView = showSwitch && practiceView)
            },
            reloads
        )
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = WatchlistUiState(isLoading = true)
            )

    private val _actions = MutableSharedFlow<WatchlistAction>()
    val actions = _actions.asSharedFlow()

    init {
        analyticsLogger.logEvent("watchlist-screen-viewed", emptyMap())
        viewModelScope.launch {
            val accessKnown = practiceAvailability.access.first().isOn
            val refresh = launch { practiceTrading.refresh() }
            if (!accessKnown) refresh.join()
            val lastSidePractice = appPreferences.watchlistPracticeView.first() == true
            if (lastSidePractice &&
                !practiceView.value &&
                practiceAvailability.access.first().isOn &&
                !_uiState.value.requiresSignUp
            ) {
                showPractice(PORTFOLIO_SOURCE_LAST_SIDE)
            }
        }
        viewModelScope.launch {
            practiceTrading.portfolioRequests.collect { source ->
                if (practiceAvailability.access.first().isOn && !_uiState.value.requiresSignUp) showPractice(source)
            }
        }
    }

    private fun showPractice(source: String) {
        practiceView.value = true
        viewModelScope.launch { appPreferences.setWatchlistPracticeView(true) }
        analyticsLogger.logEvent(EVENT_PRACTICE_PORTFOLIO_VIEWED, practiceSourceParams(source))
    }

    fun onEvent(event: WatchlistEvent) {
        when (event) {
            is WatchlistEvent.OnWatchClick -> addToWatchlist(event.ticker)
            is WatchlistEvent.OnRemoveClick -> removeFromWatchlist(event.ticker)
            is WatchlistEvent.OnItemClick -> {
                analyticsLogger.logEvent(
                    eventName = "watchlist-item-tapped",
                    params = mapOf("ticker" to event.ticker)
                )
                emitAction(WatchlistAction.NavigateToCompanyDetail(event.ticker))
            }
            WatchlistEvent.RetryWatchlist -> retryRequests.tryEmit(Unit)
            WatchlistEvent.OnSearchClick -> {
                val triggerState = if (_uiState.value.watchlistItems.isEmpty()) "empty" else "content"
                analyticsLogger.logEvent(
                    eventName = "watchlist-search-tapped",
                    params = mapOf("trigger_state" to triggerState)
                )
                emitAction(WatchlistAction.NavigateToSearch)
            }
            WatchlistEvent.OnSignInClick -> emitAction(WatchlistAction.NavigateToLogin)
            WatchlistEvent.OnCreateAccountClick -> emitAction(WatchlistAction.NavigateToSignUp)
            WatchlistEvent.OnUpgradeClick -> premiumEventBus.requestPremium(source = PREMIUM_SOURCE_WATCHLIST)
            is WatchlistEvent.SelectPractice -> when {
                event.practice == practiceView.value -> Unit
                event.practice -> showPractice(PORTFOLIO_SOURCE_SWITCH)
                else -> {
                    practiceView.value = false
                    viewModelScope.launch { appPreferences.setWatchlistPracticeView(false) }
                }
            }
            WatchlistEvent.OnBrowseTopPicksClick -> {
                analyticsLogger.logEvent("watchlist-browse-top-picks-tapped", emptyMap())
                emitAction(WatchlistAction.NavigateToTopPicks)
            }
        }
    }

    private suspend fun loadWatchlist() {
        _uiState.update { it.copy(isLoading = true, error = null) }
        watchlistRepository.getWatchlist().fold(
            { failure ->
                _uiState.update {
                    if (failure == WatchlistFailure.SignUpRequired) {
                        it.copy(isLoading = false, requiresSignUp = true)
                    } else {
                        val error = if (failure == Failure.NetworkConnection) {
                            WatchlistLoadError.NETWORK
                        } else {
                            WatchlistLoadError.SERVER
                        }
                        it.copy(isLoading = false, error = error)
                    }
                }
            },
            { data ->
                val popularStocks = data.recommendations.map { company -> PopularStockUiModel(company = company) }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        watchlistItems = data.items,
                        popularStocks = popularStocks,
                        error = null,
                        pricesUpdatedAt = currentTimeLabel()
                    )
                }
                if (data.items.isEmpty() && popularStocks.isNotEmpty()) {
                    viewModelScope.launch { loadPopularStockLogos(popularStocks.map { it.company.ticker }) }
                }
            }
        )
    }

    // The API's suggestions carry no logos; fetch them so the empty state matches the list's real logos.
    private suspend fun loadPopularStockLogos(tickers: List<String>) {
        companyRepository.getCompanyLogos(tickers).onSuccess { logos ->
            _uiState.update { state ->
                state.copy(
                    popularStocks = state.popularStocks.map { stock ->
                        stock.copy(logoUrl = logos[stock.company.ticker] ?: stock.logoUrl)
                    }
                )
            }
        }
    }

    private fun addToWatchlist(ticker: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            watchlistRepository.addStockToWatchList(ticker).fold(
                { failure ->
                    _uiState.update { it.copy(isLoading = false) }
                    if (failure is WatchlistFailure.WatchlistFull) {
                        premiumEventBus.requestPremium(PREMIUM_SOURCE_WATCHLIST_FULL, failure.cap, ticker)
                    }
                },
                {
                    analyticsLogger.logEvent(
                        eventName = "stock-added-to-watchlist",
                        params = mapOf("ticker" to ticker, "source" to "popular_suggestion")
                    )
                    _uiState.update { it.copy(isLoading = false) }
                    emitAction(WatchlistAction.ShowAddedMessage(ticker))
                    alertsQuestionController.onStockAdded(ticker)
                }
            )
        }
    }

    private fun removeFromWatchlist(ticker: String) {
        val market = _uiState.value.watchlistItems.firstOrNull { it.ticker == ticker }?.market
        viewModelScope.launch {
            watchlistRepository.removeFromWatchlist(ticker).fold(
                { emitAction(WatchlistAction.ShowRemoveErrorMessage(ticker)) },
                {
                    analyticsLogger.logEvent(
                        eventName = "stock-removed-from-watchlist",
                        params = buildMap {
                            put("ticker", ticker)
                            market?.let { put("market", it) }
                        }
                    )
                    emitAction(WatchlistAction.ShowRemovedMessage(ticker))
                }
            )
        }
    }

    private fun currentTimeLabel(): String {
        val time = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
        return "${time.hour.toString().padStart(2, '0')}:${time.minute.toString().padStart(2, '0')}"
    }

    private fun emitAction(action: WatchlistAction) {
        viewModelScope.launch {
            _actions.emit(action)
        }
    }
}

sealed interface WatchlistEvent {
    data class OnWatchClick(val ticker: String) : WatchlistEvent
    data class OnRemoveClick(val ticker: String) : WatchlistEvent
    data class OnItemClick(val ticker: String) : WatchlistEvent
    data object RetryWatchlist : WatchlistEvent
    data object OnSearchClick : WatchlistEvent
    data object OnBrowseTopPicksClick : WatchlistEvent
    data object OnSignInClick : WatchlistEvent
    data object OnCreateAccountClick : WatchlistEvent
    data object OnUpgradeClick : WatchlistEvent
    data class SelectPractice(val practice: Boolean) : WatchlistEvent
}

sealed interface WatchlistAction {
    data object NavigateToSearch : WatchlistAction
    data object NavigateToTopPicks : WatchlistAction
    data object NavigateToSignUp : WatchlistAction
    data object NavigateToLogin : WatchlistAction
    data class NavigateToCompanyDetail(val ticker: String) : WatchlistAction
    data class ShowAddedMessage(val ticker: String) : WatchlistAction
    data class ShowRemovedMessage(val ticker: String) : WatchlistAction
    data class ShowRemoveErrorMessage(val ticker: String) : WatchlistAction
}
