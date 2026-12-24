package com.thejawnpaul.gptinvestor.features.practice.presentation.state

import com.thejawnpaul.gptinvestor.features.practice.domain.model.CirclesOption

data class CirclesQuestionUiState(val showCard: Boolean = false, val sheet: CirclesSheetUi? = null)

sealed interface CirclesSheetUi {
    data class Question(
        val options: List<CirclesOption>,
        val savingId: String? = null,
        val notice: TradeNotice = TradeNotice.None
    ) : CirclesSheetUi

    data object Thanks : CirclesSheetUi
}
