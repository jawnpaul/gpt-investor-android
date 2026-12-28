package com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.features.practice.domain.model.ShareCard
import com.thejawnpaul.gptinvestor.features.practice.domain.model.ShareRequest
import com.thejawnpaul.gptinvestor.features.practice.domain.repository.IPracticeRepository
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.PracticeShareUi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided

sealed interface PracticeShareEvent {
    data class Open(val request: ShareRequest) : PracticeShareEvent

    data object Retry : PracticeShareEvent

    data object Confirm : PracticeShareEvent

    data object Dismiss : PracticeShareEvent
}

sealed interface PracticeShareAction {
    class ShareImage(val png: ByteArray) : PracticeShareAction
}

@KoinViewModel
internal class PracticeShareViewModel(
    private val repository: IPracticeRepository,
    @Provided private val analyticsLogger: AnalyticsLogger
) : ViewModel() {

    private val _state = MutableStateFlow<PracticeShareUi?>(null)
    val state: StateFlow<PracticeShareUi?> = _state.asStateFlow()

    private val _actions = MutableSharedFlow<PracticeShareAction>(extraBufferCapacity = 1)
    val actions: SharedFlow<PracticeShareAction> = _actions.asSharedFlow()

    private var request: ShareRequest? = null
    private var download: Job? = null

    fun handleEvent(event: PracticeShareEvent) {
        when (event) {
            is PracticeShareEvent.Open -> if (_state.value == null) {
                request = event.request
                load(event.request)
            }
            PracticeShareEvent.Retry -> if (_state.value == PracticeShareUi.Failed) request?.let(::load)
            PracticeShareEvent.Confirm -> confirm()
            PracticeShareEvent.Dismiss -> close()
        }
    }

    private fun load(request: ShareRequest) {
        download?.cancel()
        _state.value = PracticeShareUi.Loading
        download = viewModelScope.launch {
            _state.value = when (val result = repository.getShareCard(request.card)) {
                is Either.Right -> PracticeShareUi.Ready(result.b)
                is Either.Left -> PracticeShareUi.Failed
            }
        }
    }

    private fun confirm() {
        val image = (_state.value as? PracticeShareUi.Ready)?.image ?: return
        val shared = request ?: return
        close()
        analyticsLogger.logEvent(eventName = EVENT_PRACTICE_SHARED, params = shared.params())
        _actions.tryEmit(PracticeShareAction.ShareImage(image))
    }

    private fun close() {
        download?.cancel()
        request = null
        _state.value = null
    }

    private fun ShareRequest.params(): Map<String, Any> = when (card) {
        is ShareCard.Holding -> mapOf("kind" to "holding", "ticker" to card.ticker)
        is ShareCard.Sale -> mapOf("kind" to "sale", "ticker" to card.ticker)
        is ShareCard.Results -> mapOf("kind" to "results", "period" to card.period.key)
    } + ("source" to source)
}

internal const val EVENT_PRACTICE_SHARED = "practice-shared"
