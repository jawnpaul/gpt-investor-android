package com.thejawnpaul.gptinvestor.features.practice.presentation.state

import com.thejawnpaul.gptinvestor.features.practice.domain.model.Benchmark
import com.thejawnpaul.gptinvestor.features.practice.domain.model.CheckInAnswer
import com.thejawnpaul.gptinvestor.features.practice.domain.model.Money

sealed interface PracticeCheckInUiState {
    data object Loading : PracticeCheckInUiState

    data object Error : PracticeCheckInUiState

    data class Review(
        val name: String,
        val reason: String?,
        val performance: CheckInPerformanceUi,
        val step: CheckInStep,
        val notice: TradeNotice
    ) : PracticeCheckInUiState

    data class NewReason(
        val name: String,
        val reason: String,
        val picker: CheckInStep.PickReason,
        val notice: TradeNotice
    ) : PracticeCheckInUiState
}

data class CheckInPerformanceUi(
    val value: Money,
    val gainPct: Double?,
    val returnInDollars: Boolean,
    val benchmark: Benchmark?
)

sealed interface CheckInStep {
    data class Question(val selected: CheckInAnswer?, val enabled: Boolean, val showDownNote: Boolean) : CheckInStep

    data class PickReason(val reasons: List<ReasonChoice>, val canSave: Boolean, val saving: Boolean) : CheckInStep

    data object StillTrue : CheckInStep

    data object Saved : CheckInStep
}
