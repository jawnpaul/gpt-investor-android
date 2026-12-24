package com.thejawnpaul.gptinvestor.features.sections.presentation.state

import com.thejawnpaul.gptinvestor.features.practice.domain.TradeRequest
import com.thejawnpaul.gptinvestor.features.practice.domain.model.Money
import com.thejawnpaul.gptinvestor.features.sections.domain.model.StockItem

data class SectionCardsUi(
    val stocksByAnswer: Map<Long, List<SectionStockUi>> = emptyMap(),
    val intro: PracticeIntroUi? = null
)

data class SectionStockUi(val stock: StockItem, val line: SectionStockLine)

sealed interface SectionStockLine {
    data class Listed(val price: String?) : SectionStockLine

    data class Holding(val shares: String) : SectionStockLine

    data object BuyWaiting : SectionStockLine
}

data class PracticeIntroUi(val request: TradeRequest, val startingCash: Money?)

sealed interface SectionCardsEvent {
    data class StockShown(val messageId: Long, val stock: StockItem) : SectionCardsEvent

    data class ButtonTapped(val stock: StockItem) : SectionCardsEvent

    data object StartPractising : SectionCardsEvent

    data object DismissIntro : SectionCardsEvent
}
