package com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.features.practice.domain.model.CheckIn
import com.thejawnpaul.gptinvestor.features.practice.domain.model.CheckInAnswer
import com.thejawnpaul.gptinvestor.features.practice.domain.model.CheckInStatus
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeFailure
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeReason
import com.thejawnpaul.gptinvestor.features.practice.domain.repository.IPracticeRepository
import com.thejawnpaul.gptinvestor.features.practice.presentation.isFlat
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.CheckInPerformanceUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.CheckInStep
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.PracticeCheckInUiState
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.ReasonChoice
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.TradeNotice
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided

sealed interface PracticeCheckInEvent {
    data object Back : PracticeCheckInEvent

    data object Retry : PracticeCheckInEvent

    data class Answer(val answer: CheckInAnswer) : PracticeCheckInEvent

    data class ToggleReason(val id: String) : PracticeCheckInEvent

    data object SaveReason : PracticeCheckInEvent

    data object AskWhatChanged : PracticeCheckInEvent

    data object OpenCompany : PracticeCheckInEvent

    data object Done : PracticeCheckInEvent
}

sealed interface PracticeCheckInAction {
    data object GoBack : PracticeCheckInAction

    data object ReasonSaved : PracticeCheckInAction

    data object SaveFailed : PracticeCheckInAction

    data class AskWhatChanged(val ticker: String, val name: String) : PracticeCheckInAction

    data class OpenCompany(val ticker: String) : PracticeCheckInAction

    data class NoCheckIn(val ticker: String) : PracticeCheckInAction
}

@KoinViewModel
internal class PracticeCheckInViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: IPracticeRepository,
    @Provided private val analyticsLogger: AnalyticsLogger
) : ViewModel() {

    private val ticker: String = savedStateHandle["ticker"] ?: ""
    private val source: String = savedStateHandle["source"] ?: ""
    private var closed = false
    private val draft = MutableStateFlow<Draft>(Draft.Loading)

    val state: StateFlow<PracticeCheckInUiState> = draft.map { it.toUi() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), PracticeCheckInUiState.Loading)

    private val _actions = Channel<PracticeCheckInAction>(Channel.BUFFERED)
    val actions: Flow<PracticeCheckInAction> = _actions.receiveAsFlow()

    init {
        load()
    }

    fun handleEvent(event: PracticeCheckInEvent) {
        when (event) {
            PracticeCheckInEvent.Back -> goBack()
            PracticeCheckInEvent.Retry -> load()
            is PracticeCheckInEvent.Answer -> answer(event.answer)
            is PracticeCheckInEvent.ToggleReason -> updateOpen { open ->
                if (open.sending != null) open else open.copy(picked = event.id.takeIf { it != open.picked })
            }
            PracticeCheckInEvent.SaveReason -> saveReason()
            PracticeCheckInEvent.AskWhatChanged -> askWhatChanged()
            PracticeCheckInEvent.OpenCompany -> _actions.trySend(PracticeCheckInAction.OpenCompany(ticker))
            PracticeCheckInEvent.Done -> close(PracticeCheckInAction.GoBack)
        }
    }

    private fun goBack() {
        val open = draft.value as? Draft.Open
        when {
            open?.choosing != true -> close(PracticeCheckInAction.GoBack)
            open.sending == null -> updateOpen { it.copy(choosing = false, picked = null, notice = TradeNotice.None) }
        }
    }

    private fun load() {
        draft.value = Draft.Loading
        viewModelScope.launch {
            when (val result = repository.getCheckIn(ticker)) {
                is Either.Right -> open(result.b)
                is Either.Left -> if (result.a in NO_CHECK_IN) leave() else draft.value = Draft.Failed
            }
        }
    }

    private suspend fun open(checkIn: CheckIn) {
        if (checkIn.status == CheckInStatus.Upcoming) {
            leave()
            return
        }
        val reasons = loadReasons()
        if (reasons.isEmpty()) {
            draft.value = Draft.Failed
            return
        }
        draft.value = Draft.Open(checkIn = checkIn, reasons = reasons)
        analyticsLogger.logEvent(
            eventName = EVENT_PRACTICE_CHECK_IN_VIEWED,
            params = mapOf("ticker" to checkIn.ticker, "source" to source)
        )
    }

    private suspend fun loadReasons(): List<PracticeReason> = repository.access.first().buyReasons.ifEmpty {
        (repository.refreshAccess().first() as? Either.Right)?.b?.buyReasons.orEmpty()
    }

    private fun leave() {
        close(PracticeCheckInAction.NoCheckIn(ticker))
    }

    private fun close(action: PracticeCheckInAction) {
        if (closed) return
        closed = true
        _actions.trySend(action)
    }

    private fun answer(answer: CheckInAnswer) {
        when (answer) {
            CheckInAnswer.Changed -> updateOpen { open ->
                if (open.sending != null) open else open.copy(choosing = true, notice = TradeNotice.None)
            }
            CheckInAnswer.StillTrue -> send(answer) { }
            CheckInAnswer.NotSure -> send(answer) { askWhatChanged() }
            CheckInAnswer.ReasonGiven -> Unit
        }
    }

    private fun saveReason() {
        val open = draft.value as? Draft.Open ?: return
        if (!open.canSave) return
        val answer = if (open.choosing) CheckInAnswer.Changed else CheckInAnswer.ReasonGiven
        send(answer, reasonId = open.picked) { close(PracticeCheckInAction.ReasonSaved) }
    }

    private fun send(answer: CheckInAnswer, reasonId: String? = null, onSaved: () -> Unit) {
        val open = draft.value as? Draft.Open ?: return
        if (open.sending != null) return
        draft.value = open.copy(sending = answer, notice = TradeNotice.None)
        viewModelScope.launch {
            when (val result = repository.answerCheckIn(ticker, answer, reasonId)) {
                is Either.Right -> {
                    analyticsLogger.logEvent(
                        eventName = EVENT_PRACTICE_CHECK_IN_ANSWERED,
                        params = buildMap {
                            put("ticker", ticker)
                            put("source", source)
                            put("answer", answer.key)
                            result.b.reason?.let { put("reason_id", it.id) }
                        }
                    )
                    if (reasonId == null) updateOpen { it.copy(checkIn = result.b, sending = null) }
                    onSaved()
                }
                is Either.Left -> if (result.a in NO_CHECK_IN) {
                    leave()
                } else {
                    val offline = result.a == Failure.NetworkConnection
                    updateOpen {
                        it.copy(sending = null, notice = if (offline) TradeNotice.Offline else TradeNotice.Failed)
                    }
                    _actions.trySend(PracticeCheckInAction.SaveFailed)
                }
            }
        }
    }

    private fun askWhatChanged() {
        val open = draft.value as? Draft.Open ?: return
        analyticsLogger.logEvent(
            eventName = EVENT_PRACTICE_CHECK_IN_ASKED,
            params = mapOf("ticker" to ticker, "source" to source)
        )
        _actions.trySend(PracticeCheckInAction.AskWhatChanged(ticker = ticker, name = open.checkIn.name))
    }

    private fun updateOpen(change: (Draft.Open) -> Draft.Open) {
        draft.update { if (it is Draft.Open) change(it) else it }
    }

    private sealed interface Draft {
        fun toUi(): PracticeCheckInUiState

        data object Loading : Draft {
            override fun toUi() = PracticeCheckInUiState.Loading
        }

        data object Failed : Draft {
            override fun toUi() = PracticeCheckInUiState.Error
        }

        data class Open(
            val checkIn: CheckIn,
            val reasons: List<PracticeReason>,
            val choosing: Boolean = false,
            val picked: String? = null,
            val sending: CheckInAnswer? = null,
            val notice: TradeNotice = TradeNotice.None
        ) : Draft {
            val canSave: Boolean get() = sending == null && picked != null

            override fun toUi(): PracticeCheckInUiState {
                val reason = checkIn.reason
                if (choosing && reason != null) {
                    return PracticeCheckInUiState.NewReason(
                        name = checkIn.name,
                        reason = reason.label,
                        picker = picker(),
                        notice = notice
                    )
                }
                return PracticeCheckInUiState.Review(
                    name = checkIn.name.removeSuffix("."),
                    reason = reason?.label,
                    performance = CheckInPerformanceUi(
                        value = checkIn.value,
                        gainPct = checkIn.gainPct,
                        returnInDollars = checkIn.market != MARKET_US,
                        benchmark = checkIn.benchmark
                    ),
                    step = step(),
                    notice = notice
                )
            }

            private fun step(): CheckInStep = when {
                checkIn.reason == null -> picker()
                checkIn.answer == CheckInAnswer.StillTrue -> CheckInStep.StillTrue
                checkIn.answer == CheckInAnswer.Changed || checkIn.answer == CheckInAnswer.ReasonGiven ->
                    CheckInStep.Saved
                else -> CheckInStep.Question(
                    selected = sending ?: checkIn.answer,
                    enabled = sending == null,
                    showDownNote = checkIn.gainPct?.let { it < 0 && !isFlat(it) } == true
                )
            }

            private fun picker() = CheckInStep.PickReason(
                reasons = reasons.filter { it.id != checkIn.reason?.id }
                    .map { ReasonChoice(id = it.id, label = it.label, selected = it.id == picked) },
                canSave = canSave,
                saving = sending != null
            )
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val MARKET_US = "US"
        val NO_CHECK_IN = setOf<Failure>(
            PracticeFailure.NotFound,
            PracticeFailure.NotDue,
            PracticeFailure.SignUpRequired
        )
    }
}

internal const val EVENT_PRACTICE_CHECK_IN_VIEWED = "practice-check-in-viewed"
internal const val EVENT_PRACTICE_CHECK_IN_ANSWERED = "practice-check-in-answered"
internal const val EVENT_PRACTICE_CHECK_IN_ASKED = "practice-check-in-asked"
