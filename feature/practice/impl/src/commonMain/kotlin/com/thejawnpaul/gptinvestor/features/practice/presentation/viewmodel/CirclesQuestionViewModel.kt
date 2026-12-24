package com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.features.practice.domain.repository.IPracticeRepository
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.CirclesQuestionUiState
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.CirclesSheetUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.TradeNotice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided

sealed interface CirclesQuestionEvent {
    data object CardShown : CirclesQuestionEvent

    data object Open : CirclesQuestionEvent

    data class Choose(val id: String) : CirclesQuestionEvent

    data object Dismiss : CirclesQuestionEvent
}

@KoinViewModel
internal class CirclesQuestionViewModel(
    private val repository: IPracticeRepository,
    @Provided private val analyticsLogger: AnalyticsLogger
) : ViewModel() {

    private val draft = MutableStateFlow(Draft())
    private var shownLogged = false

    init {
        viewModelScope.launch {
            repository.account.filter { it == null }.collect { draft.value = Draft() }
        }
    }

    val state: StateFlow<CirclesQuestionUiState> = combine(repository.account, draft) { account, draft ->
        CirclesQuestionUiState(
            showCard = account?.circlesQuestion != null,
            sheet = draft.step.takeIf { draft.isOpen }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CirclesQuestionUiState())

    fun handleEvent(event: CirclesQuestionEvent) {
        when (event) {
            CirclesQuestionEvent.CardShown -> {
                if (shownLogged) return
                shownLogged = true
                log(EVENT_CIRCLE_INTEREST_SHOWN)
            }
            CirclesQuestionEvent.Open -> open()
            is CirclesQuestionEvent.Choose -> choose(event.id)
            CirclesQuestionEvent.Dismiss -> dismiss()
        }
    }

    private fun open() {
        viewModelScope.launch {
            val question = repository.account.first()?.circlesQuestion ?: return@launch
            if (draft.value.isOpen) return@launch
            draft.update { Draft(isOpen = true, step = it.step ?: CirclesSheetUi.Question(question.options)) }
            log(EVENT_CIRCLE_INTEREST_TAPPED)
        }
    }

    private fun choose(id: String) {
        val question = draft.value.step as? CirclesSheetUi.Question ?: return
        if (question.savingId != null) return
        val sent = question.copy(savingId = id, notice = TradeNotice.None)
        draft.update { it.copy(step = sent) }
        viewModelScope.launch {
            val result = repository.saveCirclesInterest(id)
            draft.update { current ->
                when {
                    current.step !== sent -> current
                    result is Either.Left -> current.copy(
                        step = sent.copy(
                            savingId = null,
                            notice = if (result.a == Failure.NetworkConnection) {
                                TradeNotice.Offline
                            } else {
                                TradeNotice.Failed
                            }
                        )
                    )
                    current.isOpen -> current.copy(step = CirclesSheetUi.Thanks)
                    else -> Draft()
                }
            }
        }
    }

    private fun dismiss() {
        val closed = draft.value
        if (!closed.isOpen) return
        val isSaving = (closed.step as? CirclesSheetUi.Question)?.savingId != null
        draft.value = if (isSaving) closed.copy(isOpen = false) else Draft()
        if (closed.step is CirclesSheetUi.Question && !isSaving) log(EVENT_CIRCLE_INTEREST_DISMISSED)
    }

    private fun log(event: String) = analyticsLogger.logEvent(eventName = event, params = emptyMap())

    private data class Draft(val isOpen: Boolean = false, val step: CirclesSheetUi? = null)

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

internal const val EVENT_CIRCLE_INTEREST_SHOWN = "circle-interest-shown"
internal const val EVENT_CIRCLE_INTEREST_TAPPED = "circle-interest-tapped"
internal const val EVENT_CIRCLE_INTEREST_DISMISSED = "circle-interest-dismissed"
