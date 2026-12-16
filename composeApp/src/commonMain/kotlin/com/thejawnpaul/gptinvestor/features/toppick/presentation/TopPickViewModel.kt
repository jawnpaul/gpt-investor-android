package com.thejawnpaul.gptinvestor.features.toppick.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.core.functional.onFailure
import com.thejawnpaul.gptinvestor.core.functional.onSuccess
import com.thejawnpaul.gptinvestor.core.session.CapabilityProvider
import com.thejawnpaul.gptinvestor.core.session.RateLimitNotifier
import com.thejawnpaul.gptinvestor.core.session.UserCapabilities
import com.thejawnpaul.gptinvestor.features.authentication.domain.AuthenticationRepository
import com.thejawnpaul.gptinvestor.features.company.domain.usecases.GetCompanyBriefUseCase
import com.thejawnpaul.gptinvestor.features.company.domain.usecases.GetCompanyUseCase
import com.thejawnpaul.gptinvestor.features.onboarding.presentation.AlertsQuestionController
import com.thejawnpaul.gptinvestor.features.onboarding.presentation.AlertsQuestionEvent
import com.thejawnpaul.gptinvestor.features.premium.domain.PREMIUM_SOURCE_WATCHLIST_FULL
import com.thejawnpaul.gptinvestor.features.premium.domain.PremiumEventBus
import com.thejawnpaul.gptinvestor.features.review.domain.ReviewPromptTracker
import com.thejawnpaul.gptinvestor.features.review.domain.model.ReviewMoment
import com.thejawnpaul.gptinvestor.features.toppick.domain.model.TopPick
import com.thejawnpaul.gptinvestor.features.toppick.domain.usecases.GetSavedTopPicksUseCase
import com.thejawnpaul.gptinvestor.features.toppick.domain.usecases.GetSingleTopPickUseCase
import com.thejawnpaul.gptinvestor.features.toppick.domain.usecases.RemoveTopPickFromSavedUseCase
import com.thejawnpaul.gptinvestor.features.toppick.domain.usecases.SaveTopPickUseCase
import com.thejawnpaul.gptinvestor.features.toppick.domain.usecases.ShareTopPickUseCase
import com.thejawnpaul.gptinvestor.features.toppick.presentation.TopPickAction.ShowToast
import com.thejawnpaul.gptinvestor.features.toppick.presentation.model.TopPickPresentation
import com.thejawnpaul.gptinvestor.features.toppick.presentation.state.TopPickDetailView
import com.thejawnpaul.gptinvestor.features.toppick.presentation.state.TopPicksView
import com.thejawnpaul.gptinvestor.features.watchlist.domain.WatchlistFailure
import com.thejawnpaul.gptinvestor.features.watchlist.domain.WatchlistRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided

@KoinViewModel
class TopPickViewModel(
    private val getSingleTopPickUseCase: GetSingleTopPickUseCase,
    private val savedStateHandle: SavedStateHandle,
    private val getSavedTopPicksUseCase: GetSavedTopPicksUseCase,
    private val authenticationRepository: AuthenticationRepository,
    private val saveTopPickUseCase: SaveTopPickUseCase,
    private val removeTopPickFromSavedUseCase: RemoveTopPickFromSavedUseCase,
    private val shareTopPickUseCase: ShareTopPickUseCase,
    private val getCompanyUseCase: GetCompanyUseCase,
    private val capabilityProvider: CapabilityProvider,
    private val rateLimitNotifier: RateLimitNotifier,
    private val getCompanyBriefUseCase: GetCompanyBriefUseCase,
    private val watchlistRepository: WatchlistRepository,
    private val premiumEventBus: PremiumEventBus,
    @Provided private val analyticsLogger: AnalyticsLogger,
    private val alertsQuestionController: AlertsQuestionController,
    private val reviewPromptTracker: ReviewPromptTracker
) : ViewModel() {

    val alertsQuestion = alertsQuestionController.state

    init {
        alertsQuestionController.bind(viewModelScope)
    }

    fun onAlertsQuestionEvent(event: AlertsQuestionEvent) = alertsQuestionController.handleEvent(event)

    private val topPickId: String?
        get() = savedStateHandle.get<String>("topPickId")

    private val capabilities = capabilityProvider.capabilities
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserCapabilities())

    private val _topPickView = MutableStateFlow(TopPickDetailView())
    val topPickView =
        combine(_topPickView, capabilityProvider.capabilities) { state, capabilities ->
            state.copy(
                showSignInBanner = capabilities.showSignInBanner,
                canViewFullBrief = capabilities.canViewFullBrief,
                canUseWatchlist = capabilities.canUseWatchlist,
                canGiveFeedback = capabilities.canGiveFeedback
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = TopPickDetailView()
        )

    private val _actions = MutableSharedFlow<TopPickAction>()
    val actions get() = _actions

    private val _savedTopPicks = MutableStateFlow(TopPicksView())
    val savedTopPicks get() = _savedTopPicks

    init {
        viewModelScope.launch {
            authenticationRepository.getAuthState().collect { isSignedIn ->
                _topPickView.update { it.copy(isLoggedIn = isSignedIn) }
            }
        }
        getSavedTopPicks()
        getTopPick()
    }

    fun updateTopPickId(topPickId: String) {
        savedStateHandle["topPickId"] = topPickId
        getTopPick()
    }

    private fun getTopPick() {
        _topPickView.update { it.copy(loading = true) }
        topPickId?.let { id ->
            getSingleTopPickUseCase(id) {
                it.fold(
                    ::handleGetTopPickFailure,
                    ::handleGetTopPickSuccess
                )
            }
        }
    }

    private fun handleGetTopPickFailure(failure: Failure) {
        _topPickView.update { it.copy(loading = false) }
        if (failure is Failure.RateLimitExceeded && !capabilities.value.canUpgradeToPremium) {
            rateLimitNotifier.notifyRateLimit()
        }
        Logger.e(failure.toString())
    }

    private fun handleGetTopPickSuccess(topPick: TopPick) {
        _topPickView.update {
            it.copy(
                loading = false,
                topPick = with(topPick) {
                    TopPickPresentation(
                        id = id,
                        companyName = companyName,
                        ticker = ticker,
                        rationale = rationale,
                        metrics = metrics,
                        risks = risks,
                        confidenceScore = confidenceScore,
                        isSaved = isSaved,
                        imageUrl = imageUrl,
                        percentageChange = percentageChange,
                        currentPrice = currentPrice
                    )
                }
            )
        }
        getCompanyFinancials(ticker = topPick.ticker)
        viewModelScope.launch {
            if (capabilityProvider.capabilities.first().canViewFullBrief) getBrief(ticker = topPick.ticker)
        }
        Logger.e(topPick.toString())
    }

    private fun getBrief(ticker: String) {
        _topPickView.update { it.copy(briefLoading = true, briefFailed = false) }
        getCompanyBriefUseCase(ticker) {
            it.fold(
                { failure ->
                    Logger.e(failure.toString())
                    reviewPromptTracker.onSetback()
                    _topPickView.update { state -> state.copy(briefLoading = false, briefFailed = true) }
                },
                { brief -> _topPickView.update { state -> state.copy(briefLoading = false, brief = brief) } }
            )
        }
    }

    override fun onCleared() {
        if (_topPickView.value.brief != null) reviewPromptTracker.onMoment(ReviewMoment.BriefRead)
        super.onCleared()
    }

    private fun setWatched(watch: Boolean) {
        val state = _topPickView.value
        val ticker = state.brief?.ticker ?: state.topPick?.ticker ?: return
        if (state.watchlistPending) return
        _topPickView.update { it.copy(watchlistPending = true) }
        viewModelScope.launch {
            val result = if (watch) {
                watchlistRepository.addStockToWatchList(ticker)
            } else {
                watchlistRepository.removeFromWatchlist(ticker)
            }
            _topPickView.update { it.copy(watchlistPending = false) }
            result.fold(
                { failure ->
                    when {
                        watch && failure is WatchlistFailure.WatchlistFull ->
                            premiumEventBus.requestPremium(PREMIUM_SOURCE_WATCHLIST_FULL, failure.cap, ticker)

                        watch -> processAction(TopPickAction.WatchlistAddFailed)

                        else -> processAction(TopPickAction.WatchlistRemoveFailed(ticker))
                    }
                },
                {
                    analyticsLogger.logEvent(
                        eventName = if (watch) "stock-added-to-watchlist" else "stock-removed-from-watchlist",
                        params = buildMap {
                            put("ticker", ticker)
                            put("source", "top_pick")
                            state.brief?.market?.let { put("market", it) }
                        }
                    )
                    _topPickView.update { it.copy(brief = it.brief?.copy(isWatched = watch)) }
                    if (watch) alertsQuestionController.onStockAdded(ticker)
                    if (!watch) processAction(TopPickAction.WatchlistRemoved(ticker))
                }
            )
        }
    }

    fun getSavedTopPicks() {
        _savedTopPicks.update { it.copy(loading = true) }

        getSavedTopPicksUseCase(GetSavedTopPicksUseCase.None()) {
            it.onFailure {
                _savedTopPicks.update { state ->
                    state.copy(
                        loading = false,
                        error = "Something went wrong."
                    )
                }
            }

            it.onSuccess { result ->
                _savedTopPicks.update { state ->
                    state.copy(
                        loading = false,
                        topPicks = result.sortedByDescending { pick -> pick.confidenceScore }.map { topPick ->
                            with(topPick) {
                                TopPickPresentation(
                                    id = id,
                                    companyName = companyName,
                                    ticker = ticker,
                                    rationale = rationale,
                                    metrics = metrics,
                                    risks = risks,
                                    confidenceScore = confidenceScore,
                                    isSaved = isSaved,
                                    imageUrl = imageUrl,
                                    percentageChange = percentageChange,
                                    currentPrice = currentPrice
                                )
                            }
                        }
                    )
                }
            }
        }
    }

    fun handleSave() {
        if (_topPickView.value.topPick?.isSaved == true) {
            removeTopPickFromSaved()
        } else {
            saveTopPick()
        }
    }

    private fun saveTopPick() {
        topPickId?.let { id ->
            saveTopPickUseCase(id) {
                it.onSuccess { topPick ->
                    _topPickView.update { state ->
                        state.copy(
                            loading = false,
                            topPick = with(topPick) {
                                TopPickPresentation(
                                    id = id,
                                    companyName = companyName,
                                    ticker = ticker,
                                    rationale = rationale,
                                    metrics = metrics,
                                    risks = risks,
                                    confidenceScore = confidenceScore,
                                    isSaved = isSaved,
                                    imageUrl = imageUrl,
                                    percentageChange = percentageChange,
                                    currentPrice = currentPrice
                                )
                            }
                        )
                    }
                    processAction(TopPickAction.PickSaved)
                }

                it.onFailure { failure ->
                    Logger.e(failure.toString())
                    processAction(TopPickAction.PickSaveFailed)
                }
            }
        }
    }

    private fun removeTopPickFromSaved() {
        topPickId?.let { id ->
            removeTopPickFromSavedUseCase(id) {
                it.onSuccess { topPick ->
                    _topPickView.update { state ->
                        state.copy(
                            loading = false,
                            topPick = with(topPick) {
                                TopPickPresentation(
                                    id = id,
                                    companyName = companyName,
                                    ticker = ticker,
                                    rationale = rationale,
                                    metrics = metrics,
                                    risks = risks,
                                    confidenceScore = confidenceScore,
                                    isSaved = isSaved,
                                    imageUrl = imageUrl,
                                    percentageChange = percentageChange,
                                    currentPrice = currentPrice
                                )
                            }
                        )
                    }
                }

                it.onFailure { failure ->
                    Logger.e(failure.toString())
                }
            }
        }
    }

    fun shareTopPick() {
        topPickId?.let { id ->
            shareTopPickUseCase(id) {
                it.onSuccess { result ->
                    viewModelScope.launch {
                        _actions.emit(TopPickAction.OnShare(result))
                    }
                }
                it.onFailure {
                    Logger.e(it.toString())
                }
            }
        }
    }

    fun getCompanyFinancials(ticker: String) {
        getCompanyUseCase(ticker) {
            it.onSuccess { result ->
                _topPickView.update { state ->
                    state.copy(
                        companyPresentation = result
                    )
                }
            }
            it.onFailure {
                Logger.e(it.toString())
            }
        }
    }

    fun handleEvent(event: TopPickEvent) {
        when (event) {
            is TopPickEvent.Authenticate -> {
                _topPickView.update { it.copy(showAuthenticateDialog = event.showDialog) }
            }

            is TopPickEvent.AuthenticationResponse -> {
                Logger.e(event.message)
                viewModelScope.launch {
                    _actions.emit(ShowToast(event.message))
                }
                if (event.message.contains("success", ignoreCase = true)) {
                    _topPickView.update {
                        it.copy(
                            showAuthenticateDialog = false,
                            isLoggedIn = true
                        )
                    }
                }
            }

            is TopPickEvent.ClickNewsSources -> {
                _topPickView.update { it.copy(showNewsSourcesBottomSheet = event.show) }
            }

            is TopPickEvent.GetTopPick -> {
                updateTopPickId(event.id)
            }

            TopPickEvent.BookmarkTopPick -> {
                saveTopPick()
            }

            TopPickEvent.LikeTopPick -> logLike(liked = true)

            TopPickEvent.RemoveLikeTopPick -> logLike(liked = false)

            TopPickEvent.RemoveBookmarkTopPick -> {
                removeTopPickFromSaved()
            }

            TopPickEvent.ShareTopPick -> {
                shareTopPick()
            }

            TopPickEvent.GoToLogin -> {
                processAction(TopPickAction.OnGoToLogin)
            }

            TopPickEvent.Retry -> getTopPick()

            TopPickEvent.RetryBrief -> _topPickView.value.topPick?.ticker?.let { ticker ->
                getBrief(ticker)
                if (_topPickView.value.companyPresentation == null) getCompanyFinancials(ticker)
            }

            TopPickEvent.AddToWatchlist -> setWatched(true)

            TopPickEvent.RemoveFromWatchlist -> setWatched(false)

            is TopPickEvent.AskAboutPick -> {
                val ticker = _topPickView.value.brief?.ticker ?: _topPickView.value.topPick?.ticker
                if (ticker != null && event.query.isNotBlank()) {
                    processAction(TopPickAction.OpenCompanyAsk(ticker = ticker, query = event.query.trim()))
                }
            }
        }
    }

    private fun logLike(liked: Boolean) {
        val pick = _topPickView.value.topPick ?: return
        analyticsLogger.logEvent(
            eventName = if (liked) "top-pick-liked" else "top-pick-unliked",
            params = mapOf("top_pick_id" to pick.id, "ticker" to pick.ticker)
        )
    }

    fun processAction(action: TopPickAction) {
        viewModelScope.launch {
            _actions.emit(action)
        }
    }
}

sealed interface TopPickAction {
    data class OnShare(val url: String) : TopPickAction
    data class ShowToast(val message: String) : TopPickAction
    data object OnGoBack : TopPickAction
    data object OnGoToLogin : TopPickAction
    data class OpenCompanyAsk(val ticker: String, val query: String) : TopPickAction
    data object WatchlistAddFailed : TopPickAction
    data class WatchlistRemoved(val ticker: String) : TopPickAction
    data class WatchlistRemoveFailed(val ticker: String) : TopPickAction
    data object PickSaved : TopPickAction
    data object PickSaveFailed : TopPickAction
}

sealed interface TopPickEvent {
    data class Authenticate(val showDialog: Boolean) : TopPickEvent
    data class AuthenticationResponse(val message: String) : TopPickEvent
    data class ClickNewsSources(val show: Boolean) : TopPickEvent
    data class GetTopPick(val id: String) : TopPickEvent
    data object ShareTopPick : TopPickEvent
    data object BookmarkTopPick : TopPickEvent
    data object RemoveBookmarkTopPick : TopPickEvent
    data object LikeTopPick : TopPickEvent
    data object RemoveLikeTopPick : TopPickEvent
    data object GoToLogin : TopPickEvent
    data object Retry : TopPickEvent
    data object RetryBrief : TopPickEvent
    data object AddToWatchlist : TopPickEvent
    data object RemoveFromWatchlist : TopPickEvent
    data class AskAboutPick(val query: String) : TopPickEvent
}
