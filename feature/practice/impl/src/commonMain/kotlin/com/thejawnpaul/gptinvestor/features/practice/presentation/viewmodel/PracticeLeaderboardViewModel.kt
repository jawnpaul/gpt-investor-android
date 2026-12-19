package com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.map
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardEntry
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardPeriod
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardStanding
import com.thejawnpaul.gptinvestor.features.practice.domain.repository.IPracticeRepository
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.LeaderboardRowUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.LeaderboardYouUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.PracticeLeaderboardUiState
import kotlinx.coroutines.Deferred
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

    data object MakeTrade : PracticeLeaderboardEvent

    data object Back : PracticeLeaderboardEvent
}

sealed interface PracticeLeaderboardAction {
    data object FindStock : PracticeLeaderboardAction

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

    val state: StateFlow<PracticeLeaderboardUiState> =
        combine(period, standings, opened) { period, standings, opened ->
            PracticeLeaderboardUiState(
                period = period,
                you = standings[period] ?: LeaderboardYouUi.Loading,
                openedPeriods = LeaderboardPeriod.entries.filter { it in opened }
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
            PracticeLeaderboardEvent.MakeTrade -> _actions.tryEmit(PracticeLeaderboardAction.FindStock)
            PracticeLeaderboardEvent.Back -> _actions.tryEmit(PracticeLeaderboardAction.GoBack)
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

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val EVENT_LEADERBOARD_VIEWED = "practice-leaderboard-viewed"
    }
}
