package com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeFailure
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeReason
import com.thejawnpaul.gptinvestor.features.practice.domain.model.ReasonRequest
import com.thejawnpaul.gptinvestor.features.practice.domain.repository.IPracticeRepository
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.PracticeReasonUiState
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.ReasonChoice
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.ReasonSheetUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.TradeNotice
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

sealed interface PracticeReasonEvent {
    data class Open(val request: ReasonRequest) : PracticeReasonEvent

    data class Toggle(val id: String) : PracticeReasonEvent

    data object Save : PracticeReasonEvent

    data object Dismiss : PracticeReasonEvent
}

@KoinViewModel
internal class PracticeReasonViewModel(
    private val repository: IPracticeRepository,
    @Provided private val analyticsLogger: AnalyticsLogger
) : ViewModel() {

    private val draft = MutableStateFlow<ReasonDraft?>(null)

    val state: StateFlow<PracticeReasonUiState> = combine(draft, repository.account) { draft, account ->
        PracticeReasonUiState(sheet = draft?.takeIf { account?.holdingShares(it.ticker) != null }?.toUi())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), PracticeReasonUiState())

    fun handleEvent(event: PracticeReasonEvent) {
        when (event) {
            is PracticeReasonEvent.Open -> viewModelScope.launch { open(event.request.ticker, event.request.source) }
            is PracticeReasonEvent.Toggle -> draft.update { d ->
                if (d == null || d.saving) d else d.copy(picked = event.id.takeIf { it != d.picked })
            }
            PracticeReasonEvent.Save -> save()
            PracticeReasonEvent.Dismiss -> draft.value = null
        }
    }

    fun askAfterBuying(ticker: String, onDone: () -> Unit) {
        viewModelScope.launch {
            askAndWait(ticker)
            onDone()
        }
    }

    private suspend fun askAndWait(ticker: String) {
        if (holding(ticker)?.reason != null || !open(ticker, SOURCE_AFTER_BUY)) return
        analyticsLogger.logEvent(eventName = EVENT_PRACTICE_REASON_ASKED, params = mapOf("ticker" to ticker))
        draft.first { it == null }
    }

    private suspend fun holding(ticker: String) = repository.account.first()?.holdings
        ?.firstOrNull { it.ticker.equals(ticker, ignoreCase = true) }

    private suspend fun open(ticker: String, source: String): Boolean {
        val holding = holding(ticker) ?: return false
        val reasons = repository.access.first().buyReasons
        if (reasons.isEmpty()) return false
        draft.value = ReasonDraft(
            ticker = holding.ticker,
            source = source,
            reasons = reasons,
            saved = holding.reason?.id,
            picked = holding.reason?.id
        )
        return true
    }

    private fun save() {
        val current = draft.value ?: return
        if (!current.canSave) return
        val sent = current.copy(saving = true, notice = TradeNotice.None)
        draft.value = sent
        viewModelScope.launch {
            val result = repository.saveReason(current.ticker, current.picked)
            if (result is Either.Right) {
                analyticsLogger.logEvent(
                    eventName = EVENT_PRACTICE_REASON_SAVED,
                    params = buildMap {
                        put("ticker", current.ticker)
                        put("source", current.source)
                        current.picked?.let { put("reason_id", it) }
                    }
                )
            }
            if (result is Either.Left && result.a == PracticeFailure.NotFound) repository.refreshAccount().first()
            draft.update { d ->
                when {
                    d !== sent -> d
                    result is Either.Left -> d.copy(
                        saving = false,
                        notice = if (result.a == Failure.NetworkConnection) TradeNotice.Offline else TradeNotice.Failed
                    )
                    else -> null
                }
            }
        }
    }

    private data class ReasonDraft(
        val ticker: String,
        val source: String,
        val reasons: List<PracticeReason>,
        val saved: String?,
        val picked: String?,
        val saving: Boolean = false,
        val notice: TradeNotice = TradeNotice.None
    ) {
        val canSave: Boolean get() = !saving && picked != saved

        fun toUi() = ReasonSheetUi(
            ticker = ticker,
            reasons = reasons.map { ReasonChoice(id = it.id, label = it.label, selected = it.id == picked) },
            canSave = canSave,
            saving = saving,
            notice = notice
        )
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val SOURCE_AFTER_BUY = "after_buy"
    }
}

internal const val EVENT_PRACTICE_REASON_ASKED = "practice-reason-asked"
internal const val EVENT_PRACTICE_REASON_SAVED = "practice-reason-saved"
