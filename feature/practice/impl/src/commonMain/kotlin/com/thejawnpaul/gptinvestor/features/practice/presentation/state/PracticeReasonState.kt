package com.thejawnpaul.gptinvestor.features.practice.presentation.state

data class PracticeReasonUiState(val sheet: ReasonSheetUi? = null)

data class ReasonSheetUi(
    val ticker: String,
    val reasons: List<ReasonChoice>,
    val canSave: Boolean,
    val saving: Boolean,
    val notice: TradeNotice
)
