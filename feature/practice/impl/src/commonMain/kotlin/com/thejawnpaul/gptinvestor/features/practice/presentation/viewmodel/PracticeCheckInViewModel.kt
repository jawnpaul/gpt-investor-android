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
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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

    val state: StateFlow<PracticeCheckInUiState> = combine(draft, repository.access) { draft, access ->
        draft.toUi(access.buyReasons)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), PracticeCheckInUiState.Loading)

    private val _actions = Channel<PracticeCheckInAction>(Channel.BUFFERED)
    val actions: Flow<PracticeCheckInAction> = _actions.receiveAsFlow()

    init {
        load()
        viewModelScope.launch {
            repository.account.map { account -> account?.holdings?.firstOrNull { it.ticker == ticker }?.reason }
                .distinctUntilChanged()
                .drop(1)
                .filterNotNull()
                .collect(::showReason)
        }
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
            PracticeCheckInEvent.AskWhatChanged -> if (!isSending()) askWhatChanged()
            PracticeCheckInEvent.OpenCompany -> if (!isSending()) {
                _actions.trySend(
                    PracticeCheckInAction.OpenCompany(ticker)
                )
            }
            PracticeCheckInEvent.Done -> close(PracticeCheckInAction.GoBack)
        }
    }

    private fun goBack() {
        val open = draft.value as? Draft.Open
        if (open?.choosing == true && open.sending == null) {
            updateOpen { it.copy(choosing = false, picked = null, notice = TradeNotice.None) }
        } else {
            close(PracticeCheckInAction.GoBack)
        }
    }

    private fun showReason(reason: PracticeReason) = updateOpen { open ->
        if (open.sending != null || open.checkIn.reason == reason) {
            open
        } else {
            open.copy(
                checkIn = open.checkIn.copy(reason = reason),
                choosing = false,
                picked = null,
                notice = TradeNotice.None
            )
        }
    }

    private fun isSending() = (draft.value as? Draft.Open)?.sending != null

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
        if (checkIn.reason == null && loadReasons() != null) {
            draft.value = Draft.Failed
            return
        }
        draft.value = Draft.Open(checkIn = checkIn)
        analyticsLogger.logEvent(
            eventName = EVENT_PRACTICE_CHECK_IN_VIEWED,
            params = mapOf("ticker" to checkIn.ticker, "source" to source)
        )
    }

    private suspend fun loadReasons(): Failure? {
        if (repository.access.first().buyReasons.isNotEmpty()) return null
        return when (val result = repository.refreshAccess().first()) {
            is Either.Right -> Failure.DataError.takeIf { result.b.buyReasons.isEmpty() }
            is Either.Left -> result.a
        }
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
            CheckInAnswer.Changed -> chooseReason()
            CheckInAnswer.StillTrue -> send(answer) { }
            CheckInAnswer.NotSure -> send(answer) { askWhatChanged() }
            CheckInAnswer.ReasonGiven -> Unit
        }
    }

    private fun chooseReason() {
        if (isSending()) return
        updateOpen { it.copy(sending = CheckInAnswer.Changed, notice = TradeNotice.None) }
        viewModelScope.launch {
            val failure = loadReasons()
            if (failure == null) updateOpen { it.copy(choosing = true, sending = null) } else showFailure(failure)
        }
    }

    private fun showFailure(failure: Failure) {
        val notice = if (failure == Failure.NetworkConnection) TradeNotice.Offline else TradeNotice.Failed
        updateOpen { it.copy(sending = null, notice = notice) }
        if (!closed) _actions.trySend(PracticeCheckInAction.SaveFailed)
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
            val result = withContext(NonCancellable) {
                repository.answerCheckIn(ticker, answer, reasonId).also {
                    if (it is Either.Right) logAnswer(answer, it.b)
                }
            }
            ensureActive()
            when (result) {
                is Either.Right -> {
                    if (reasonId == null) updateOpen { it.copy(checkIn = result.b, sending = null) }
                    onSaved()
                }
                is Either.Left -> if (result.a in NO_CHECK_IN) leave() else showFailure(result.a)
            }
        }
    }

    private fun logAnswer(answer: CheckInAnswer, saved: CheckIn) {
        analyticsLogger.logEvent(
            eventName = EVENT_PRACTICE_CHECK_IN_ANSWERED,
            params = buildMap {
                put("ticker", ticker)
                put("source", source)
                put("answer", answer.key)
                saved.reason?.let { put("reason_id", it.id) }
            }
        )
    }

    private fun askWhatChanged() {
        if (closed) return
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
        fun toUi(reasons: List<PracticeReason>): PracticeCheckInUiState

        data object Loading : Draft {
            override fun toUi(reasons: List<PracticeReason>) = PracticeCheckInUiState.Loading
        }

        data object Failed : Draft {
            override fun toUi(reasons: List<PracticeReason>) = PracticeCheckInUiState.Error
        }

        data class Open(
            val checkIn: CheckIn,
            val choosing: Boolean = false,
            val picked: String? = null,
            val sending: CheckInAnswer? = null,
            val notice: TradeNotice = TradeNotice.None
        ) : Draft {
            val canSave: Boolean get() = sending == null && picked != null

            override fun toUi(reasons: List<PracticeReason>): PracticeCheckInUiState {
                val reason = checkIn.reason
                if (choosing && reason != null) {
                    return PracticeCheckInUiState.NewReason(
                        name = checkIn.name,
                        reason = reason.label,
                        picker = picker(reasons),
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
                    step = step(reasons),
                    notice = notice
                )
            }

            private fun step(reasons: List<PracticeReason>): CheckInStep = when {
                checkIn.reason == null -> picker(reasons)
                checkIn.answer == CheckInAnswer.StillTrue -> CheckInStep.StillTrue
                checkIn.answer == CheckInAnswer.Changed || checkIn.answer == CheckInAnswer.ReasonGiven ->
                    CheckInStep.Saved
                else -> CheckInStep.Question(
                    selected = sending ?: checkIn.answer,
                    enabled = sending == null,
                    showDownNote = checkIn.gainPct?.let { it < 0 && !isFlat(it) } == true
                )
            }

            private fun picker(reasons: List<PracticeReason>) = CheckInStep.PickReason(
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
