package com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.map
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.features.practice.domain.model.InvestorHolding
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardEntry
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardPeriod
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardStanding
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeAccount
import com.thejawnpaul.gptinvestor.features.practice.domain.repository.IPracticeRepository
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.InvestorHoldingsContent
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.InvestorHoldingsUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.InvestorStockUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.LeaderboardRowUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.LeaderboardYouUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.PracticeLeaderboardUiState
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided

sealed interface PracticeLeaderboardEvent {
    data class SelectPeriod(val period: LeaderboardPeriod) : PracticeLeaderboardEvent

    data class OpenHoldings(val investorNumber: Long) : PracticeLeaderboardEvent

    data object RetryHoldings : PracticeLeaderboardEvent

    data object DismissHoldings : PracticeLeaderboardEvent

    data class OpenStock(val ticker: String) : PracticeLeaderboardEvent

    data object Back : PracticeLeaderboardEvent
}

sealed interface PracticeLeaderboardAction {
    data class OpenCompany(val ticker: String) : PracticeLeaderboardAction

    data class OpenHolding(val ticker: String) : PracticeLeaderboardAction

    data class OpenReason(val ticker: String) : PracticeLeaderboardAction

    data object GoBack : PracticeLeaderboardAction
}

@KoinViewModel
internal class PracticeLeaderboardViewModel(
    private val repository: IPracticeRepository,
    @Provided private val analyticsLogger: AnalyticsLogger
) : ViewModel() {

    private val period = MutableStateFlow(LeaderboardPeriod.Week)
    private val opened = MutableStateFlow(setOf(LeaderboardPeriod.Week))
    private val standings = MutableStateFlow<Map<LeaderboardPeriod, LeaderboardYouUi>>(emptyMap())
    private val standingLoads = mutableMapOf<LeaderboardPeriod, Deferred<LeaderboardYouUi>>()
    private val openSheet = MutableStateFlow<OpenSheet?>(null)
    private var holdingsLoad: Job? = null

    private val holdings = combine(openSheet, repository.account, repository.access) { sheet, account, access ->
        sheet?.toUi(account.takeIf { sheet.isYou }, canGiveReason = access.buyReasons.isNotEmpty())
    }

    val state: StateFlow<PracticeLeaderboardUiState> =
        combine(period, standings, opened, repository.access, holdings) { period, standings, opened, access, holdings ->
            PracticeLeaderboardUiState(
                period = period,
                you = standings[period] ?: LeaderboardYouUi.Loading,
                openedPeriods = LeaderboardPeriod.entries.filter { it in opened },
                canOpenHoldings = access.leaderboardHoldings,
                canShare = access.shareCards,
                holdings = holdings
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), PracticeLeaderboardUiState())

    val players: Map<LeaderboardPeriod, Flow<PagingData<LeaderboardRowUi>>> =
        LeaderboardPeriod.entries.associateWith { period ->
            val you = standings.map { (it[period] as? LeaderboardYouUi.Ranked)?.investorNumber }.distinctUntilChanged()
            repository.leaderboardPaged(period)
                .cachedIn(viewModelScope)
                .combine(you) { page, investorNumber -> page.map { it.toUi(investorNumber) } }
        }

    private val _actions = MutableSharedFlow<PracticeLeaderboardAction>(extraBufferCapacity = 1)
    val actions: SharedFlow<PracticeLeaderboardAction> = _actions.asSharedFlow()

    init {
        showPeriod(LeaderboardPeriod.Week)
    }

    fun handleEvent(event: PracticeLeaderboardEvent) {
        when (event) {
            is PracticeLeaderboardEvent.SelectPeriod -> if (event.period != period.value) {
                opened.update { it + event.period }
                period.value = event.period
                showPeriod(event.period)
            }
            is PracticeLeaderboardEvent.OpenHoldings -> openHoldings(event.investorNumber)
            PracticeLeaderboardEvent.RetryHoldings -> openSheet.value?.let { loadHoldings(it.investorNumber, it.isYou) }
            PracticeLeaderboardEvent.DismissHoldings -> closeHoldings()
            is PracticeLeaderboardEvent.OpenStock -> openStock(event.ticker)
            PracticeLeaderboardEvent.Back -> _actions.tryEmit(PracticeLeaderboardAction.GoBack)
        }
    }

    private fun openHoldings(investorNumber: Long) {
        if (!state.value.canOpenHoldings) return
        val you = (standings.value[period.value] as? LeaderboardYouUi.Ranked)?.investorNumber
        val isYou = investorNumber == you
        analyticsLogger.logEvent(
            eventName = EVENT_LEADERBOARD_INVESTOR_OPENED,
            params = mapOf("period" to period.value.key, "own" to isYou)
        )
        loadHoldings(investorNumber, isYou)
    }

    private fun loadHoldings(investorNumber: Long, isYou: Boolean) {
        holdingsLoad?.cancel()
        openSheet.value = OpenSheet(investorNumber, isYou, stocks = null, failed = false)
        holdingsLoad = viewModelScope.launch {
            val result = repository.getInvestorHoldings(investorNumber)
            openSheet.update { sheet ->
                when {
                    sheet?.investorNumber != investorNumber -> sheet
                    result is Either.Right -> sheet.copy(stocks = result.b)
                    else -> sheet.copy(failed = true)
                }
            }
        }
    }

    private fun closeHoldings() {
        holdingsLoad?.cancel()
        openSheet.value = null
    }

    private fun openStock(ticker: String) {
        val sheet = state.value.holdings ?: return
        val stock = (sheet.content as? InvestorHoldingsContent.Loaded)?.stocks
            ?.firstOrNull { it.ticker == ticker } ?: return
        when {
            stock.canAddReason -> _actions.tryEmit(PracticeLeaderboardAction.OpenReason(ticker))
            sheet.isYou -> _actions.tryEmit(PracticeLeaderboardAction.OpenHolding(ticker))
            else -> {
                closeHoldings()
                _actions.tryEmit(PracticeLeaderboardAction.OpenCompany(ticker))
            }
        }
    }

    private fun showPeriod(period: LeaderboardPeriod) {
        viewModelScope.launch {
            val you = standingFor(period)
            analyticsLogger.logEvent(
                eventName = EVENT_LEADERBOARD_VIEWED,
                params = buildMap<String, Any> {
                    put("period", period.key)
                    when (you) {
                        is LeaderboardYouUi.Ranked -> put("ranked", true)
                        LeaderboardYouUi.Unranked -> put("ranked", false)
                        else -> Unit
                    }
                }
            )
        }
    }

    private suspend fun standingFor(period: LeaderboardPeriod): LeaderboardYouUi {
        val load = standingLoads.getOrPut(period) {
            viewModelScope.async {
                val you = when (val result = repository.getStanding(period).first()) {
                    is Either.Right -> result.b.toUi()
                    is Either.Left -> LeaderboardYouUi.Failed
                }
                standings.update { it + (period to you) }
                you
            }
        }
        return load.await().also { if (it == LeaderboardYouUi.Failed) standingLoads.remove(period) }
    }

    private fun LeaderboardStanding.toUi(): LeaderboardYouUi {
        val rank = rank
        val returnPct = returnPct
        return if (ranked && rank != null && returnPct != null) {
            LeaderboardYouUi.Ranked(
                rank = rank,
                players = players,
                returnPct = returnPct,
                investorNumber = investorNumber
            )
        } else {
            LeaderboardYouUi.Unranked
        }
    }

    private fun LeaderboardEntry.toUi(you: Long?) = LeaderboardRowUi(
        rank = rank,
        investorNumber = investorNumber,
        countryCode = countryCode,
        countryFlag = countryFlag?.takeIf { it.isNotBlank() },
        returnPct = returnPct,
        isYou = you != null && investorNumber == you
    )

    private data class OpenSheet(
        val investorNumber: Long,
        val isYou: Boolean,
        val stocks: List<InvestorHolding>?,
        val failed: Boolean
    ) {
        fun toUi(account: PracticeAccount?, canGiveReason: Boolean) = InvestorHoldingsUi(
            investorNumber = investorNumber,
            isYou = isYou,
            content = when {
                stocks != null -> InvestorHoldingsContent.Loaded(
                    stocks.map { stock ->
                        val mine = account?.holdings?.firstOrNull { it.ticker.equals(stock.ticker, ignoreCase = true) }
                        val reason = if (mine != null) mine.reason else stock.reason
                        InvestorStockUi(
                            ticker = stock.ticker,
                            name = stock.name,
                            logoUrl = stock.logoUrl,
                            gainPct = stock.gainPct,
                            reason = reason?.label,
                            canAddReason = mine != null && reason == null && canGiveReason
                        )
                    }
                )
                failed -> InvestorHoldingsContent.Failed
                else -> InvestorHoldingsContent.Loading
            }
        )
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val EVENT_LEADERBOARD_VIEWED = "practice-leaderboard-viewed"
        const val EVENT_LEADERBOARD_INVESTOR_OPENED = "practice-leaderboard-investor-opened"
    }
}
