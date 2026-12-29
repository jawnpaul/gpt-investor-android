package com.thejawnpaul.gptinvestor.features.practice.presentation.state

import com.thejawnpaul.gptinvestor.features.practice.domain.TradeRequest
import com.thejawnpaul.gptinvestor.features.practice.domain.model.Money
import com.thejawnpaul.gptinvestor.features.practice.domain.model.StartingCashChoice

data class StartingCashUi(
    val request: TradeRequest,
    val choice: StartingCashChoice,
    val amount: Money,
    val saving: Boolean = false,
    val notice: TradeNotice = TradeNotice.None
)

internal fun StartingCashChoice.nearest(cents: Long): Money {
    val steps = (cents - min.amount + step.amount / 2) / step.amount
    return min.copy(amount = (min.amount + steps * step.amount).coerceIn(min.amount, max.amount))
}
