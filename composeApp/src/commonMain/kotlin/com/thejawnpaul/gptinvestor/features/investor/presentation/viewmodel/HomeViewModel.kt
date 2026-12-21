package com.thejawnpaul.gptinvestor.features.investor.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import com.thejawnpaul.gptinvestor.Res
import com.thejawnpaul.gptinvestor.added_to_watchlist
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.core.functional.onFailure
import com.thejawnpaul.gptinvestor.core.functional.onSuccess
import com.thejawnpaul.gptinvestor.core.preferences.AppPreferences
import com.thejawnpaul.gptinvestor.core.remoteconfig.RemoteConfigClient
import com.thejawnpaul.gptinvestor.core.session.CapabilityProvider
import com.thejawnpaul.gptinvestor.core.session.LockedAction
import com.thejawnpaul.gptinvestor.core.session.LockedActionHandler
import com.thejawnpaul.gptinvestor.core.session.SessionKind
import com.thejawnpaul.gptinvestor.core.session.SessionKindProvider
import com.thejawnpaul.gptinvestor.core.session.userType
import com.thejawnpaul.gptinvestor.core.utility.toTwoDecimalPlaces
import com.thejawnpaul.gptinvestor.features.authentication.data.remote.User
import com.thejawnpaul.gptinvestor.features.authentication.domain.AuthenticationRepository
import com.thejawnpaul.gptinvestor.features.billing.domain.repository.IBillingRepository
import com.thejawnpaul.gptinvestor.features.company.domain.usecases.GetTrendingCompaniesUseCase
import com.thejawnpaul.gptinvestor.features.company.presentation.model.TrendingStockPresentation
import com.thejawnpaul.gptinvestor.features.conversation.domain.model.AvailableModel
import com.thejawnpaul.gptinvestor.features.conversation.domain.model.DefaultModel
import com.thejawnpaul.gptinvestor.features.conversation.domain.model.DefaultPrompt
import com.thejawnpaul.gptinvestor.features.conversation.domain.repository.ModelsRepository
import com.thejawnpaul.gptinvestor.features.digest.domain.DigestRepository
import com.thejawnpaul.gptinvestor.features.digest.presentation.digestSentimentOf
import com.thejawnpaul.gptinvestor.features.digest.presentation.formatMarketDate
import com.thejawnpaul.gptinvestor.features.digest.presentation.formatTickerList
import com.thejawnpaul.gptinvestor.features.digest.presentation.formatUpdatedAt
import com.thejawnpaul.gptinvestor.features.digest.presentation.ui.DailyDigestStatus
import com.thejawnpaul.gptinvestor.features.digest.presentation.ui.DailyDigestView
import com.thejawnpaul.gptinvestor.features.digest.presentation.ui.DigestDeckCard
import com.thejawnpaul.gptinvestor.features.digest.presentation.ui.DigestDeckMove
import com.thejawnpaul.gptinvestor.features.digest.presentation.ui.LockedStockDigestPresentation
import com.thejawnpaul.gptinvestor.features.digest.presentation.ui.StockDigestPresentation
import com.thejawnpaul.gptinvestor.features.digest.presentation.ui.WatchlistStock
import com.thejawnpaul.gptinvestor.features.digest.presentation.ui.deckCards
import com.thejawnpaul.gptinvestor.features.investor.presentation.state.HomeDigestUi
import com.thejawnpaul.gptinvestor.features.investor.presentation.state.HomePortfolioUi
import com.thejawnpaul.gptinvestor.features.investor.presentation.state.TrendingCompaniesView
import com.thejawnpaul.gptinvestor.features.investor.presentation.state.homePortfolioUi
import com.thejawnpaul.gptinvestor.features.investor.presentation.state.homeTickers
import com.thejawnpaul.gptinvestor.features.investor.presentation.state.toHomeDigestUi
import com.thejawnpaul.gptinvestor.features.investor.presentation.viewmodel.HomeAction.OnStartConversation
import com.thejawnpaul.gptinvestor.features.news.domain.NewsRepository
import com.thejawnpaul.gptinvestor.features.news.presentation.StoryCardUi
import com.thejawnpaul.gptinvestor.features.news.presentation.toCard
import com.thejawnpaul.gptinvestor.features.notification.domain.NotificationRepository
import com.thejawnpaul.gptinvestor.features.notification.domain.repository.IInboxRepository
import com.thejawnpaul.gptinvestor.features.notification.domain.usecases.RefreshInboxUseCase
import com.thejawnpaul.gptinvestor.features.onboarding.domain.model.AskTrigger
import com.thejawnpaul.gptinvestor.features.onboarding.domain.model.InvestingExperience
import com.thejawnpaul.gptinvestor.features.onboarding.domain.model.OnboardingQuestion
import com.thejawnpaul.gptinvestor.features.onboarding.domain.usecases.GetQuestionToAskUseCase
import com.thejawnpaul.gptinvestor.features.onboarding.domain.usecases.MarkQuestionAskedUseCase
import com.thejawnpaul.gptinvestor.features.onboarding.domain.usecases.SaveAnswerUseCase
import com.thejawnpaul.gptinvestor.features.onboarding.domain.usecases.SyncOnboardingQuestionsUseCase
import com.thejawnpaul.gptinvestor.features.onboarding.presentation.AlertsQuestionController
import com.thejawnpaul.gptinvestor.features.onboarding.presentation.AlertsQuestionEvent
import com.thejawnpaul.gptinvestor.features.onboarding.presentation.EVENT_QUESTION_ANSWERED
import com.thejawnpaul.gptinvestor.features.onboarding.presentation.EVENT_QUESTION_DISMISSED
import com.thejawnpaul.gptinvestor.features.onboarding.presentation.EVENT_QUESTION_SHOWN
import com.thejawnpaul.gptinvestor.features.practice.PORTFOLIO_SOURCE_HOME
import com.thejawnpaul.gptinvestor.features.practice.domain.PracticeTrading
import com.thejawnpaul.gptinvestor.features.premium.domain.PREMIUM_SOURCE_WATCHLIST_FULL
import com.thejawnpaul.gptinvestor.features.premium.domain.PremiumEventBus
import com.thejawnpaul.gptinvestor.features.review.domain.ReviewPromptTracker
import com.thejawnpaul.gptinvestor.features.tidbit.presentation.state.HomeTidbitView
import com.thejawnpaul.gptinvestor.features.toppick.domain.usecases.GetTopPicksUseCase
import com.thejawnpaul.gptinvestor.features.toppick.presentation.model.TopPickPresentation
import com.thejawnpaul.gptinvestor.features.toppick.presentation.state.TopPicksView
import com.thejawnpaul.gptinvestor.features.watchlist.domain.WatchlistFailure
import com.thejawnpaul.gptinvestor.features.watchlist.domain.WatchlistRepository
import com.thejawnpaul.gptinvestor.features.watchlist.domain.model.WatchlistData
import com.thejawnpaul.gptinvestor.home_digest_notify_off
import com.thejawnpaul.gptinvestor.home_digest_notify_on
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import org.jetbrains.compose.resources.getString
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided

@KoinViewModel
class HomeViewModel(
    private val getTopPicksUseCase: GetTopPicksUseCase,
    private val getTrendingCompaniesUseCase: GetTrendingCompaniesUseCase,
    private val authenticationRepository: AuthenticationRepository,
    remoteConfig: RemoteConfigClient,
    private val preferences: AppPreferences,
    @Provided private val analyticsLogger: AnalyticsLogger,
    private val notificationRepository: NotificationRepository,
    private val modelsRepository: ModelsRepository,
    private val digestRepository: DigestRepository,
    private val watchlistRepository: WatchlistRepository,
    private val premiumEventBus: PremiumEventBus,
    private val billingRepository: IBillingRepository,
    private val newsRepository: NewsRepository,
    private val syncOnboardingQuestions: SyncOnboardingQuestionsUseCase,
    private val getQuestionToAsk: GetQuestionToAskUseCase,
    private val markQuestionAsked: MarkQuestionAskedUseCase,
    private val saveAnswer: SaveAnswerUseCase,
    private val alertsQuestionController: AlertsQuestionController,
    inboxRepository: IInboxRepository,
    private val refreshInbox: RefreshInboxUseCase,
    private val reviewPromptTracker: ReviewPromptTracker,
    private val capabilityProvider: CapabilityProvider,
    private val sessionKindProvider: SessionKindProvider,
    private val lockedActionHandler: LockedActionHandler,
    private val practiceTrading: PracticeTrading
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        HomeUiState(
            timePeriod = computeTimePeriod(),
            todayLabel = formatTodayLabel(Clock.System.todayIn(TimeZone.currentSystemDefault()))
        )
    )
    private val trendingToShow = combine(
        _uiState.map { it.trendingCompaniesView.companies }.distinctUntilChanged(),
        _uiState.map { it.dailyDigestView }.distinctUntilChanged()
    ) { companies, digest ->
        val homeTickers = digest.homeTickers()
        companies.filterNot { it.tickerSymbol.uppercase() in homeTickers }
    }

    private val digestUi = combine(
        _uiState.map { it.dailyDigestView }.distinctUntilChanged(),
        preferences.notificationPermission
    ) { digest, permission ->
        digest.toHomeDigestUi(notificationsOn = permission == true)
    }

    private val digestDeck = _uiState.map { it.dailyDigestView }.distinctUntilChanged().map { it.deckCards() }

    private val practiceRefreshing = MutableStateFlow(true)

    private val practicePortfolio = combine(
        practiceTrading.portfolio,
        practiceRefreshing,
        capabilityProvider.capabilities
    ) { portfolio, refreshing, capabilities ->
        homePortfolioUi(portfolio, refreshing, capabilities.canTradePractice)
    }

    val uiState = combine(
        _uiState.asStateFlow(),
        preferences.userName,
        capabilityProvider.capabilities,
        inboxRepository.inbox,
        preferences.notificationPermission
    ) { state, userName, capabilities, inbox, notificationPermission ->
        state.copy(
            showSignInBanner = capabilities.showSignInBanner,
            canUseNotifications = capabilities.canUseNotifications,
            requestForNotificationPermission = notificationPermission,
            preferencesLoaded = true,
            firstName = extractFirstName(userName),
            unreadNotifications = if (capabilities.canUseNotifications) inbox?.unreadCount ?: 0 else 0
        )
    }.combine(trendingToShow) { state, trending ->
        state.copy(trendingToShow = trending)
    }.combine(digestUi) { state, digest ->
        state.copy(digest = digest)
    }.combine(digestDeck) { state, deck ->
        state.copy(digestDeck = deck)
    }.combine(practicePortfolio) { state, portfolio ->
        state.copy(practicePortfolio = portfolio)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    private val _actions = MutableSharedFlow<HomeAction>()
    val actions get() = _actions

    val theme = preferences.themePreference

    val alertsQuestion = alertsQuestionController.state

    init {
        alertsQuestionController.bind(viewModelScope)
    }

    private var upgradeModelId: String? = null
    private var digestJob: Job? = null

    init {
        remoteConfig.init()
        getTopPicks()
        getTrendingCompanies()
        getCurrentUser()
        logHomeScreenViewed()
        getDailyDigest()
        getTopStory()
        syncOnboarding()
        viewModelScope.launch {
            try {
                practiceTrading.refresh()
            } finally {
                practiceRefreshing.value = false
            }
        }

        viewModelScope.launch {
            billingRepository.purchaseVerified.collect { getDailyDigest() }
        }

        viewModelScope.launch {
            watchlistRepository.changes.collect { getDailyDigest(silent = true) }
        }

        viewModelScope.launch {
            preferences.themePreference.collect { theme ->
                _uiState.update { it.copy(theme = theme) }
            }
        }
    }

    private fun getTopPicks() {
        _uiState.update {
            it.copy(
                topPicksView = it.topPicksView.copy(
                    loading = true,
                    error = null
                )
            )
        }
        getTopPicksUseCase(GetTopPicksUseCase.None()) { result ->
            result.onFailure {
                _uiState.update { state ->
                    state.copy(
                        topPicksView = state.topPicksView.copy(
                            loading = false,
                            error = "Something went wrong"
                        )
                    )
                }
            }
            result.onSuccess { picks ->
                _uiState.update { state ->
                    state.copy(
                        topPicksView = state.topPicksView.copy(
                            loading = false,
                            error = null,
                            topPicks = picks.map { pick ->
                                TopPickPresentation(
                                    id = pick.id,
                                    companyName = pick.companyName,
                                    ticker = pick.ticker,
                                    rationale = pick.rationale,
                                    metrics = pick.metrics,
                                    risks = pick.risks,
                                    confidenceScore = pick.confidenceScore,
                                    isSaved = pick.isSaved,
                                    percentageChange = pick.percentageChange,
                                    imageUrl = pick.imageUrl,
                                    currentPrice = pick.currentPrice
                                )
                            }
                        )
                    )
                }
            }
        }
    }

    private fun getTrendingCompanies() {
        _uiState.update {
            it.copy(
                trendingCompaniesView = it.trendingCompaniesView.copy(
                    loading = true,
                    error = null
                )
            )
        }
        getTrendingCompaniesUseCase(GetTrendingCompaniesUseCase.None()) { result ->
            result.onFailure {
                _uiState.update { state ->
                    state.copy(
                        trendingCompaniesView = state.trendingCompaniesView.copy(
                            loading = false,
                            error = "Something went wrong"
                        )
                    )
                }
            }
            result.onSuccess { companies ->
                _uiState.update { state ->
                    state.copy(
                        trendingCompaniesView = state.trendingCompaniesView.copy(
                            loading = false,
                            error = null,
                            companies = companies.map { company ->
                                TrendingStockPresentation(
                                    companyName = company.companyName,
                                    tickerSymbol = company.tickerSymbol,
                                    imageUrl = company.imageUrl,
                                    percentageChange = company.percentageChange.toTwoDecimalPlaces()
                                )
                            }
                        )
                    )
                }
            }
        }
    }

    private fun getCurrentUser() {
        viewModelScope.launch {
            authenticationRepository.getAuthState().collect { isSignedIn ->
                _uiState.update {
                    it.copy(
                        currentUser = if (isSignedIn) authenticationRepository.currentUser else null
                    )
                }
            }
        }
    }

    private fun syncOnboarding() {
        viewModelScope.launch {
            if (sessionKindProvider.sessionKind.first() != SessionKind.Registered) {
                _uiState.update { it.copy(homeQuestionSettled = true) }
                return@launch
            }
            syncOnboardingQuestions(SyncOnboardingQuestionsUseCase.None()) { result ->
                result.onSuccess { sync ->
                    sync.addedStock?.let(::onOnboardingStockAdded)
                    askExperienceQuestion()
                }
                result.onFailure { _uiState.update { it.copy(homeQuestionSettled = true) } }
            }
        }
    }

    private fun onOnboardingStockAdded(ticker: String) {
        analyticsLogger.logEvent(
            eventName = "stock-added-to-watchlist",
            params = mapOf("ticker" to ticker, "source" to "onboarding")
        )
        getDailyDigest()
        viewModelScope.launch { _actions.emit(HomeAction.ShowToast(getString(Res.string.added_to_watchlist, ticker))) }
    }

    private fun askExperienceQuestion() {
        getQuestionToAsk(GetQuestionToAskUseCase.Params(AskTrigger.HOME, hasAccount = true)) { result ->
            result.onSuccess { question ->
                _uiState.update { it.copy(showExperienceQuestion = true) }
                markQuestionAsked(question)
                logExperienceQuestionEvent(EVENT_QUESTION_SHOWN)
            }
            _uiState.update { it.copy(homeQuestionSettled = true) }
        }
    }

    private suspend fun isNotificationPermissionUnanswered(): Boolean =
        capabilityProvider.capabilities.first().canUseNotifications &&
            preferences.notificationPermission.first() == null

    private fun logExperienceQuestionEvent(event: String, extra: Map<String, Any> = emptyMap()) {
        analyticsLogger.logEvent(event, mapOf("question" to "experience", "source" to "home_sheet") + extra)
    }

    fun onAlertsQuestionEvent(event: AlertsQuestionEvent) = alertsQuestionController.handleEvent(event)

    fun handleEvent(event: HomeEvent) {
        viewModelScope.launch {
            when (event) {
                is HomeEvent.SelectExperience -> {
                    _uiState.update { it.copy(selectedExperience = event.experience) }
                }

                HomeEvent.ConfirmExperience -> {
                    val experience = _uiState.value.selectedExperience ?: return@launch
                    _uiState.update { it.copy(showExperienceQuestion = false) }
                    saveAnswer(SaveAnswerUseCase.Params(OnboardingQuestion.EXPERIENCE, experience.name))
                    logExperienceQuestionEvent(EVENT_QUESTION_ANSWERED, mapOf("answer" to experience.name))
                }

                HomeEvent.DismissExperienceQuestion -> {
                    if (!_uiState.value.showExperienceQuestion) return@launch
                    _uiState.update { it.copy(showExperienceQuestion = false) }
                    logExperienceQuestionEvent(EVENT_QUESTION_DISMISSED)
                }

                is HomeEvent.ChatInputChanged -> {
                    _uiState.update { it.copy(chatInput = event.input) }
                }

                is HomeEvent.SendClick -> {
                    _actions.emit(OnStartConversation(_uiState.value.chatInput))
                    _uiState.update { it.copy(chatInput = null) }
                }

                HomeEvent.NotificationPermissionDenied -> {
                    if (!isNotificationPermissionUnanswered()) return@launch
                    preferences.setNotificationPermission(false)
                }

                HomeEvent.NotifyWhenDigestReady -> {
                    analyticsLogger.logEvent("digest-notify-me-tapped", emptyMap())
                    _uiState.update { it.copy(digestReminderRequested = true) }
                }

                HomeEvent.DigestReminderGranted -> {
                    _uiState.update { it.copy(digestReminderRequested = false) }
                    preferences.setNotificationPermission(true)
                    analyticsLogger.logEvent(
                        eventName = "notification-permission-granted",
                        params = mapOf("permission" to true, "source" to "digest_pending_card")
                    )
                    notificationRepository.syncTokenIfNeeded()
                    _actions.emit(HomeAction.ShowToast(getString(Res.string.home_digest_notify_on)))
                }

                HomeEvent.DigestReminderDenied -> {
                    _uiState.update { it.copy(digestReminderRequested = false) }
                    if (isNotificationPermissionUnanswered()) preferences.setNotificationPermission(false)
                    _actions.emit(HomeAction.ShowToast(getString(Res.string.home_digest_notify_off)))
                }

                HomeEvent.NotificationPermissionGranted -> {
                    if (!isNotificationPermissionUnanswered()) return@launch
                    preferences.setNotificationPermission(true)
                    analyticsLogger.logEvent(
                        eventName = "notification-permission-granted",
                        params = mapOf("permission" to true)
                    )
                    notificationRepository.syncTokenIfNeeded()
                }

                is HomeEvent.ModelChanged -> {
                    if (event.model.isUserOnWaitlist == true) {
                        return@launch
                    }

                    _uiState.update { it.copy(selectedModel = event.model) }
                    analyticsLogger.logEvent(
                        eventName = "model-changed",
                        params = mapOf("model" to event.model.modelId)
                    )
                }

                is HomeEvent.UpgradeModel -> {
                    _uiState.update { it.copy(showWaitlistBottomSheet = event.showBottomSheet) }
                    event.modelId?.let {
                        upgradeModelId = it
                    }
                }

                is HomeEvent.SelectWaitListOption -> {
                    selectWaitListOption(event.option)
                }

                HomeEvent.JoinWaitlist -> {
                    upgradeModelId?.let { modelId ->
                        joinModelWaitlist(modelId = modelId)
                    }
                }

                is HomeEvent.DefaultPromptClicked -> {
                    analyticsLogger.logEvent(
                        eventName = "default-prompt-clicked",
                        params = mapOf(
                            "prompt_title" to event.prompt.title,
                            "source" to "home_screen"
                        )
                    )
                    _actions.emit(
                        OnStartConversation(
                            input = event.prompt.query,
                            title = event.prompt.title
                        )
                    )
                    _uiState.update { it.copy(chatInput = null) }
                }

                HomeEvent.SignOut -> {
                    viewModelScope.launch {
                        authenticationRepository.signOut()
                    }
                }

                HomeEvent.GoToLogin -> {
                    _actions.emit(HomeAction.OnGoToLogin)
                }

                HomeEvent.RetryTrendingCompanies -> getTrendingCompanies()

                is HomeEvent.ClickTrendingCompany -> {
                    analyticsLogger.logEvent(
                        eventName = "trending-stock-tapped",
                        params = mapOf(
                            "ticker" to event.ticker,
                            "user_type" to sessionKindProvider.sessionKind.first().userType
                        )
                    )
                    _actions.emit(HomeAction.OnGoToCompanyDetail(event.ticker))
                }

                is HomeEvent.AddStockToDigest -> {
                    _uiState.update { state ->
                        state.copy(
                            dailyDigestView = state.dailyDigestView.copy(
                                addingTickers = state.dailyDigestView.addingTickers + event.ticker
                            )
                        )
                    }
                    viewModelScope.launch {
                        watchlistRepository.addStockToWatchList(event.ticker).onSuccess {
                            analyticsLogger.logEvent(
                                eventName = "stock-added-to-watchlist",
                                params = mapOf("ticker" to event.ticker, "source" to "digest_card")
                            )
                            processAction(HomeAction.AddStockFinished(added = true))
                            alertsQuestionController.onStockAdded(event.ticker)
                            _uiState.update { state ->
                                state.copy(
                                    dailyDigestView = state.dailyDigestView.copy(
                                        addingTickers = state.dailyDigestView.addingTickers - event.ticker,
                                        addedTickers = state.dailyDigestView.addedTickers + event.ticker
                                    )
                                )
                            }
                            _uiState.update { state ->
                                state.copy(
                                    dailyDigestView = state.dailyDigestView.copy(
                                        addedTickers = state.dailyDigestView.addedTickers - event.ticker
                                    )
                                )
                            }
                        }.onFailure { failure ->
                            _uiState.update { state ->
                                state.copy(
                                    dailyDigestView = state.dailyDigestView.copy(
                                        addingTickers = state.dailyDigestView.addingTickers - event.ticker
                                    )
                                )
                            }
                            when (failure) {
                                is WatchlistFailure.SignUpRequired -> {
                                    lockedActionHandler.onLockedAction(
                                        LockedAction.AddToWatchlist(event.ticker, source = "home_digest")
                                    )
                                }

                                is WatchlistFailure.WatchlistFull -> {
                                    premiumEventBus.requestPremium(
                                        source = PREMIUM_SOURCE_WATCHLIST_FULL,
                                        watchlistCap = failure.cap,
                                        ticker = event.ticker
                                    )
                                }

                                is WatchlistFailure.TickerNotFound -> {
                                    processAction(HomeAction.ShowToast("Ticker not found"))
                                }

                                is WatchlistFailure.GeneralError -> {
                                    processAction(HomeAction.ShowToast(failure.message))
                                }

                                else -> {
                                    processAction(HomeAction.ShowToast("Failed to add to watchlist"))
                                }
                            }
                            if (failure !is WatchlistFailure.SignUpRequired &&
                                failure !is WatchlistFailure.WatchlistFull
                            ) {
                                processAction(HomeAction.AddStockFinished(added = false))
                            }
                        }
                    }
                }

                HomeEvent.RefreshNotifications -> {
                    if (capabilityProvider.capabilities.first().canUseNotifications) refreshInbox(Unit)
                }

                HomeEvent.OpenNotifications -> {
                    analyticsLogger.logEvent(
                        "home-notifications-tapped",
                        mapOf(
                            "unread" to uiState.value.unreadNotifications
                        )
                    )
                    _actions.emit(HomeAction.NavigateToNotifications)
                }

                HomeEvent.GoToProfile -> {
                    analyticsLogger.logEvent("home-profile-avatar-tapped", emptyMap())
                    _actions.emit(HomeAction.NavigateToProfile)
                }

                HomeEvent.BrowseAllCompanies -> {
                    val digest = _uiState.value.dailyDigestView
                    if (digest.watchlistFull) {
                        premiumEventBus.requestPremium(
                            source = PREMIUM_SOURCE_WATCHLIST_FULL,
                            watchlistCap = digest.watchlistCap,
                            watchlistUsed = digest.watchlistUsed
                        )
                    } else {
                        analyticsLogger.logEvent("digest-browse-all-companies-tapped", emptyMap())
                        _actions.emit(HomeAction.NavigateToBrowseStocks)
                    }
                }

                is HomeEvent.UnlockPremium -> {
                    analyticsLogger.logEvent(
                        eventName = "unlock-premium-tapped",
                        params = mapOf("source" to event.source)
                    )
                    premiumEventBus.requestPremium(source = event.source)
                }

                HomeEvent.SeeFullDigest -> {
                    val digest = _uiState.value.dailyDigestView
                    analyticsLogger.logEvent(
                        eventName = "digest-see-full-tapped",
                        params = mapOf(
                            "visible_stocks" to digest.stocks.size,
                            "locked_stocks" to digest.lockedStocksCount
                        )
                    )
                    if (capabilityProvider.capabilities.first().canOpenDigest) {
                        _actions.emit(HomeAction.NavigateToDigestDetail)
                    }
                }

                HomeEvent.DigestDetailViewed -> {
                    val digest = _uiState.value.dailyDigestView
                    analyticsLogger.logEvent(
                        eventName = "digest-detail-screen-viewed",
                        params = mapOf(
                            "total_stocks" to digest.stocks.size,
                            "locked_stocks" to digest.lockedStocksCount
                        )
                    )
                }

                HomeEvent.RetryDailyDigest -> getDailyDigest()

                HomeEvent.OpenPracticePortfolio -> {
                    practiceTrading.openPortfolio(PORTFOLIO_SOURCE_HOME)
                    _actions.emit(HomeAction.NavigateToPracticePortfolio)
                }

                HomeEvent.OpenTopStory -> _uiState.value.topStory?.let { story ->
                    analyticsLogger.logEvent(
                        eventName = "story-opened",
                        params = mapOf("story_id" to story.id, "source" to "home_card")
                    )
                    _actions.emit(HomeAction.NavigateToNewsStory(story.id))
                }

                is HomeEvent.ClickHomeStock -> {
                    analyticsLogger.logEvent(
                        eventName = "digest-stock-tapped",
                        params = mapOf("ticker" to event.ticker, "source" to "home_tile")
                    )
                    _actions.emit(HomeAction.OnGoToCompanyDetail(event.ticker))
                }

                is HomeEvent.ClickDigestStock -> {
                    analyticsLogger.logEvent(
                        eventName = "digest-stock-tapped",
                        params = mapOf("ticker" to event.ticker, "source" to "digest_detail")
                    )
                    _actions.emit(HomeAction.OnGoToCompanyDetail(event.ticker))
                }

                is HomeEvent.DigestCardViewed -> {
                    val cards = _uiState.value.dailyDigestView.deckCards()
                    val position = cards.indexOfFirst { it.ticker == event.ticker }
                    if (position < 0) return@launch
                    analyticsLogger.logEvent(
                        eventName = "digest-card-viewed",
                        params = mapOf(
                            "ticker" to event.ticker,
                            "position" to position + 1,
                            "total_cards" to cards.size,
                            "locked" to (cards[position] is DigestDeckCard.Locked),
                            "method" to event.move.name.lowercase()
                        )
                    )
                }

                HomeEvent.DigestDetailUnlockPremium -> {
                    analyticsLogger.logEvent(
                        eventName = "unlock-premium-tapped",
                        params = mapOf("source" to "digest_detail_screen")
                    )
                    premiumEventBus.requestPremium(source = "digest_detail_screen")
                }
            }
        }
    }

    fun processAction(action: HomeAction) {
        viewModelScope.launch {
            _actions.emit(action)
        }
    }

    private fun selectWaitListOption(option: String) {
        if (_uiState.value.selectedWaitlistOptions.contains(option)) {
            _uiState.update {
                it.copy(selectedWaitlistOptions = it.selectedWaitlistOptions - option)
            }
        } else {
            _uiState.update {
                it.copy(selectedWaitlistOptions = it.selectedWaitlistOptions + option)
            }
        }
    }

    private fun getAvailableModels() {
        viewModelScope.launch {
            modelsRepository.getAvailableModels().onSuccess { models ->
                _uiState.update { it.copy(availableModels = models) }
            }
        }
    }

    private fun joinModelWaitlist(modelId: String) {
        viewModelScope.launch {
            modelsRepository.putUserOnModelWaitlist(
                modelId = modelId,
                reasons = _uiState.value.selectedWaitlistOptions
            ).onSuccess {
                getAvailableModels()
            }.onFailure { failure ->
                Logger.e(failure.stackTraceToString())
            }
        }
    }

    private fun logHomeScreenViewed() {
        viewModelScope.launch {
            val userType = sessionKindProvider.sessionKind.first().userType
            val isFirstInstall = preferences.isFirstInstall.first() == true
            analyticsLogger.logEvent(
                eventName = "home-screen-viewed",
                params = mapOf(
                    "user_type" to userType,
                    "is_returning_user" to !isFirstInstall
                )
            )
        }
    }

    private fun getTopStory() {
        viewModelScope.launch {
            newsRepository.getTopStory().onSuccess { story ->
                val now = Clock.System.now().epochSeconds
                _uiState.update { it.copy(topStory = story?.toCard(now, showWhy = false)) }
            }
        }
    }

    private fun getDailyDigest(silent: Boolean = false) {
        val quiet = silent && !_uiState.value.dailyDigestView.loading
        if (!quiet) {
            _uiState.update { state ->
                state.copy(dailyDigestView = state.dailyDigestView.copy(loading = true, error = false))
            }
        }
        digestJob?.cancel()
        digestJob = viewModelScope.launch {
            val capabilities = capabilityProvider.capabilities.first()
            val watchlistResult = async { watchlistRepository.getWatchlist() }
            val result = digestRepository.getDailyDigest()
            ensureActive()
            var digestStatus: DailyDigestStatus? = null
            result.onSuccess { digest ->
                val unlockedItems = digest.items?.filter { !it.locked } ?: emptyList()
                val lockedItems = digest.items?.filter { it.locked } ?: emptyList()

                val timeZone = TimeZone.currentSystemDefault()
                val status = when {
                    digest.status?.lowercase() == "pending" -> DailyDigestStatus.PENDING
                    digest.items.isNullOrEmpty() -> DailyDigestStatus.EMPTY
                    else -> DailyDigestStatus.READY
                }

                _uiState.update { state ->
                    state.copy(
                        dailyDigestView = state.dailyDigestView.copy(
                            loading = false,
                            error = false,
                            status = status,
                            // Sent in every state now: the pending card's ETA and the stale banner's next time.
                            nextDigestLabel = formatNextDigestTime(digest.nextDigestAt, timeZone),
                            stocks = unlockedItems.map { item ->
                                StockDigestPresentation(
                                    ticker = item.ticker,
                                    name = item.companyName,
                                    summary = item.summary ?: "",
                                    keyEvent = item.keyEvent,
                                    sentiment = digestSentimentOf(item.sentiment),
                                    priceChange = item.priceChange,
                                    logoUrl = item.logoUrl
                                )
                            },
                            lockedStocks = lockedItems.map { item ->
                                LockedStockDigestPresentation(
                                    ticker = item.ticker,
                                    name = item.companyName,
                                    sentiment = digestSentimentOf(item.sentiment),
                                    priceChange = item.priceChange,
                                    logoUrl = item.logoUrl
                                )
                            },
                            suggestedStocks = digest.recommendations ?: emptyList(),
                            isStale = digest.isStale == true,
                            // Older backends only send digest_date (the UTC generation date); close enough as a label.
                            briefDateLabel = formatMarketDate(digest.marketDate ?: digest.digestDate),
                            updatedLabel = formatUpdatedAt(digest.generatedAt, timeZone),
                            lockedStocksCount = lockedItems.size,
                            lockedStocksSummary = formatTickerList(lockedItems.map { it.ticker }).ifEmpty { null },
                            trackedTickers = emptyList()
                        )
                    )
                }
                digestStatus = status
            }.onFailure { failure ->
                Logger.e(failure.stackTraceToString())
                if (!quiet) {
                    _uiState.update { state ->
                        state.copy(
                            dailyDigestView = if (capabilities.canOpenDigest) {
                                state.dailyDigestView.copy(loading = false, error = true)
                            } else {
                                state.dailyDigestView.copy(loading = false, status = DailyDigestStatus.EMPTY)
                            }
                        )
                    }
                    if (capabilities.canBeAskedForReview) reviewPromptTracker.onSetback()
                }
            }
            val watchlist = watchlistResult.await()
            ensureActive()
            applyWatchlist(watchlist, digestStatus)
        }
    }

    private fun applyWatchlist(result: Either<Failure, WatchlistData>, digestStatus: DailyDigestStatus?) {
        result
            .onSuccess { watchlist ->
                val tickers = watchlist.items.filterNot { it.locked }.map { it.ticker }
                _uiState.update { state ->
                    state.copy(
                        dailyDigestView = state.dailyDigestView.copy(
                            // The pending card lists what the digest will cover; that's only known from the watchlist.
                            trackedTickers = if (digestStatus == DailyDigestStatus.PENDING) {
                                tickers
                            } else {
                                state.dailyDigestView.trackedTickers
                            },
                            watchlistFull = !watchlist.hasRoom,
                            watchlistCap = watchlist.cap,
                            watchlistUsed = watchlist.totalItems ?: watchlist.items.size,
                            suggestedStocks = state.dailyDigestView.suggestedStocks.ifEmpty {
                                watchlist.recommendations
                            },
                            watchlist = watchlist.items.map {
                                WatchlistStock(
                                    ticker = it.ticker,
                                    name = it.companyName,
                                    priceChange = it.priceChange,
                                    logoUrl = it.logoUrl
                                )
                            }
                        )
                    )
                }
            }
            .onFailure {
                _uiState.update { state ->
                    state.copy(dailyDigestView = state.dailyDigestView.copy(watchlistFull = false))
                }
            }
    }
}

enum class TimePeriod { MORNING, AFTERNOON, EVENING }

private val FULL_DAY_NAMES = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
private val FULL_MONTH_NAMES = listOf(
    "January",
    "February",
    "March",
    "April",
    "May",
    "June",
    "July",
    "August",
    "September",
    "October",
    "November",
    "December"
)

// "Wednesday, 14 October", shown above the greeting.
internal fun formatTodayLabel(date: LocalDate): String =
    "${FULL_DAY_NAMES[date.dayOfWeek.ordinal]}, ${date.day} ${FULL_MONTH_NAMES[date.month.ordinal]}"

internal fun extractFirstName(userName: String?): String? =
    userName?.trim()?.split("\\s+".toRegex())?.firstOrNull()?.takeIf { it.isNotBlank() }

// next_digest_at is an ISO-8601 UTC instant; show it as a local 24-hour time, e.g. "07:00" or "13:30".
internal fun formatNextDigestTime(nextDigestAt: String?, timeZone: TimeZone): String? {
    val instant = nextDigestAt?.let { runCatching { Instant.parse(it) }.getOrNull() } ?: return null
    val local = instant.toLocalDateTime(timeZone)
    return "${local.hour.toString().padStart(2, '0')}:${local.minute.toString().padStart(2, '0')}"
}

private fun computeTimePeriod(): TimePeriod {
    val hour = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).hour
    return when {
        hour < 12 -> TimePeriod.MORNING
        hour < 17 -> TimePeriod.AFTERNOON
        else -> TimePeriod.EVENING
    }
}

data class HomeUiState(
    val practicePortfolio: HomePortfolioUi = HomePortfolioUi.Hidden,
    val trendingCompaniesView: TrendingCompaniesView = TrendingCompaniesView(),
    val topPicksView: TopPicksView = TopPicksView(),
    val currentUser: User? = null,
    val chatInput: String? = null,
    val theme: String? = "Dark",
    val requestForNotificationPermission: Boolean? = null,
    val availableModels: List<AvailableModel> = emptyList(),
    val selectedModel: AvailableModel = DefaultModel(),
    val showWaitlistBottomSheet: Boolean = false,
    val waitlistAvailableOptions: List<String> = listOf(
        "Advanced analysis",
        "Personalized insights",
        "Risk awareness",
        "Actionable guidance",
        "Transparent data sources",
        "Unlimited queries"
    ),
    val selectedWaitlistOptions: List<String> = emptyList(),
    val defaultPrompts: List<DefaultPrompt> = emptyList(),
    val homeTidbitView: HomeTidbitView = HomeTidbitView(),
    val showSignInBanner: Boolean = false,
    val canUseNotifications: Boolean = true,
    val timePeriod: TimePeriod = TimePeriod.MORNING,
    val todayLabel: String? = null,
    val firstName: String? = null,
    val dailyDigestView: DailyDigestView = DailyDigestView(loading = true),
    val topStory: StoryCardUi? = null,
    val showExperienceQuestion: Boolean = false,
    val selectedExperience: InvestingExperience? = null,
    val unreadNotifications: Int = 0,
    val preferencesLoaded: Boolean = false,
    val homeQuestionSettled: Boolean = false,
    val trendingToShow: List<TrendingStockPresentation> = emptyList(),
    val digest: HomeDigestUi = HomeDigestUi(),
    val digestDeck: List<DigestDeckCard> = emptyList(),
    val digestReminderRequested: Boolean = false
) {
    val showTrendingSection: Boolean
        get() = trendingCompaniesView.loading || trendingCompaniesView.showError || trendingToShow.isNotEmpty()

    val shouldRequestNotificationPermission: Boolean
        get() = preferencesLoaded &&
            homeQuestionSettled &&
            !showExperienceQuestion &&
            canUseNotifications &&
            requestForNotificationPermission == null

    val canConfirmExperience: Boolean
        get() = selectedExperience != null
}

sealed interface HomeEvent {
    data class ChatInputChanged(val input: String) : HomeEvent
    data object SendClick : HomeEvent
    data object NotificationPermissionGranted : HomeEvent
    data object NotificationPermissionDenied : HomeEvent
    data class ModelChanged(val model: AvailableModel) : HomeEvent
    data class UpgradeModel(val showBottomSheet: Boolean, val modelId: String? = null) : HomeEvent
    data class SelectWaitListOption(val option: String) : HomeEvent
    data object JoinWaitlist : HomeEvent
    data class DefaultPromptClicked(val prompt: DefaultPrompt) : HomeEvent
    data object SignOut : HomeEvent
    data object GoToLogin : HomeEvent
    data object RetryTrendingCompanies : HomeEvent
    data class ClickTrendingCompany(val ticker: String) : HomeEvent
    data class AddStockToDigest(val ticker: String) : HomeEvent
    data object BrowseAllCompanies : HomeEvent
    data object GoToProfile : HomeEvent
    data object OpenNotifications : HomeEvent
    data object RefreshNotifications : HomeEvent
    data class UnlockPremium(val source: String) : HomeEvent
    data object SeeFullDigest : HomeEvent
    data object NotifyWhenDigestReady : HomeEvent
    data object DigestReminderGranted : HomeEvent
    data object DigestReminderDenied : HomeEvent
    data object DigestDetailViewed : HomeEvent
    data object DigestDetailUnlockPremium : HomeEvent
    data object RetryDailyDigest : HomeEvent
    data class ClickDigestStock(val ticker: String) : HomeEvent
    data class DigestCardViewed(val ticker: String, val move: DigestDeckMove) : HomeEvent
    data class ClickHomeStock(val ticker: String) : HomeEvent
    data object OpenTopStory : HomeEvent
    data object OpenPracticePortfolio : HomeEvent
    data class SelectExperience(val experience: InvestingExperience) : HomeEvent
    data object ConfirmExperience : HomeEvent
    data object DismissExperienceQuestion : HomeEvent
}

sealed interface HomeAction {
    data class OnStartConversation(val input: String? = null, val title: String? = null) : HomeAction

    data class OnGoToCompanyDetail(val ticker: String) : HomeAction
    data class ShowToast(val message: String) : HomeAction
    data class AddStockFinished(val added: Boolean) : HomeAction
    data object OnGoToLogin : HomeAction
    data object NavigateToBrowseStocks : HomeAction
    data object NavigateToDigestDetail : HomeAction
    data object NavigateToProfile : HomeAction
    data class NavigateToNewsStory(val id: String) : HomeAction
    data object NavigateToNotifications : HomeAction
    data object NavigateToPracticePortfolio : HomeAction
}
