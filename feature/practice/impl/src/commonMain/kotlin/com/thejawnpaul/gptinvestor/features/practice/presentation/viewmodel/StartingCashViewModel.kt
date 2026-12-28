package com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.features.practice.domain.TradeRequest
import com.thejawnpaul.gptinvestor.features.practice.domain.repository.IPracticeRepository
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.StartingCashUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.TradeNotice
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.nearest
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided

sealed interface StartingCashEvent {
    data class Open(val request: TradeRequest) : StartingCashEvent

    data class Move(val cents: Long) : StartingCashEvent

    data object Start : StartingCashEvent

    data object Dismiss : StartingCashEvent
}

@KoinViewModel
internal class StartingCashViewModel(
    private val repository: IPracticeRepository,
    @Provided private val analyticsLogger: AnalyticsLogger
) : ViewModel() {

    private val _state = MutableStateFlow<StartingCashUi?>(null)
    val state: StateFlow<StartingCashUi?> = _state.asStateFlow()

    private val _trades = Channel<TradeRequest>(Channel.BUFFERED)
    val trades: Flow<TradeRequest> = _trades.receiveAsFlow()

    fun handleEvent(event: StartingCashEvent) {
        when (event) {
            is StartingCashEvent.Open -> viewModelScope.launch { open(event.request) }
            is StartingCashEvent.Move -> _state.update { sheet ->
                sheet?.takeIf { !it.saving }
                    ?.copy(amount = sheet.choice.nearest(event.cents), notice = TradeNotice.None)
                    ?: sheet
            }
            StartingCashEvent.Start -> start()
            StartingCashEvent.Dismiss -> _state.update { sheet ->
                if (sheet != null && !sheet.saving) log(EVENT_PRACTICE_CASH_DISMISSED, sheet.request)
                null
            }
        }
    }

    private suspend fun open(request: TradeRequest) {
        val account =
            repository.account.first() ?: (repository.refreshAccount().first() as? Either.Right)?.b ?: return
        val choice = account.startingCashChoice
        if (choice == null) {
            _trades.send(request)
            return
        }
        _state.value = StartingCashUi(request, choice, choice.suggested)
        log(EVENT_PRACTICE_CASH_SHOWN, request)
    }

    private fun start() {
        val sheet = _state.value?.takeIf { !it.saving } ?: return
        val sent = sheet.copy(saving = true, notice = TradeNotice.None)
        _state.value = sent
        viewModelScope.launch {
            val result = repository.pickStartingCash(sheet.amount)
            if (result is Either.Right) {
                log(EVENT_PRACTICE_CASH_PICKED, sheet.request, mapOf("amount_usd" to sheet.amount.amount / 100.0))
                goOn(sent)
                return@launch
            }
            val account = (repository.refreshAccount().first() as? Either.Right)?.b
            if (account != null && account.startingCashChoice == null) {
                goOn(sent)
            } else {
                val offline = (result as? Either.Left)?.a == Failure.NetworkConnection
                val notice = if (offline) TradeNotice.Offline else TradeNotice.Failed
                _state.update { if (it === sent) sent.copy(saving = false, notice = notice) else it }
            }
        }
    }

    private suspend fun goOn(sent: StartingCashUi) {
        if (_state.value !== sent) return
        _state.value = null
        _trades.send(sent.request)
    }

    private fun log(event: String, request: TradeRequest, params: Map<String, Any> = emptyMap()) {
        analyticsLogger.logEvent(event, mapOf("ticker" to request.ticker, "source" to request.source) + params)
    }
}

internal const val EVENT_PRACTICE_CASH_SHOWN = "practice-starting-cash-shown"
internal const val EVENT_PRACTICE_CASH_PICKED = "practice-starting-cash-picked"
internal const val EVENT_PRACTICE_CASH_DISMISSED = "practice-starting-cash-dismissed"
