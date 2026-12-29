package com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.features.practice.domain.model.DetailsRequest
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeAccount
import com.thejawnpaul.gptinvestor.features.practice.domain.repository.IPracticeRepository
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.TradeDetailsUiState
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.toDetails
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided

@KoinViewModel
internal class TradeDetailsViewModel(
    private val repository: IPracticeRepository,
    @Provided private val analyticsLogger: AnalyticsLogger
) : ViewModel() {

    private val request = MutableStateFlow<DetailsRequest?>(null)

    val state: StateFlow<TradeDetailsUiState?> =
        combine(request, repository.account, repository.access) { request, account, access ->
            val trade = when (request) {
                null -> null
                is DetailsRequest.Sale -> request.details
                is DetailsRequest.Holding -> account?.holding(request.ticker)?.toDetails()
            }
            trade?.let { TradeDetailsUiState(trade = it, canShare = access.shareCards) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    init {
        viewModelScope.launch {
            repository.account.collect { account ->
                request.update { it?.takeUnless { open -> open.isGoneFrom(account) } }
            }
        }
    }

    fun open(request: DetailsRequest) {
        viewModelScope.launch {
            val account = repository.account.first() ?: (repository.refreshAccount().first() as? Either.Right)?.b
            if (!request.isGoneFrom(account)) show(request)
        }
    }

    private fun show(request: DetailsRequest) {
        this.request.value = request
        analyticsLogger.logEvent(
            eventName = EVENT_PRACTICE_DETAILS_OPENED,
            params = when (request) {
                is DetailsRequest.Holding -> mapOf("ticker" to request.ticker, "kind" to "holding")
                is DetailsRequest.Sale -> mapOf("ticker" to request.details.ticker, "kind" to "sale")
            } + ("source" to request.source)
        )
    }

    fun close() {
        request.value = null
    }

    private fun DetailsRequest.isGoneFrom(account: PracticeAccount?): Boolean =
        this is DetailsRequest.Holding && account?.holding(ticker) == null

    private fun PracticeAccount.holding(ticker: String) =
        holdings.firstOrNull { it.ticker.equals(ticker, ignoreCase = true) }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

internal const val EVENT_PRACTICE_DETAILS_OPENED = "practice-details-opened"
