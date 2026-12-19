package com.thejawnpaul.gptinvestor.features.practice.presentation.state

import com.thejawnpaul.gptinvestor.features.practice.domain.model.Money
import kotlin.time.Instant

data class PracticeTradeUiState(val sheet: TradeSheetUi? = null)

enum class TradeSide { Buy, Sell }

enum class TradeNotice { None, Failed, Offline }

data class TradeSheetUi(
    val ticker: String,
    val canSwitchSide: Boolean,
    val side: TradeSide,
    val input: String,
    val currency: String,
    val available: TradeAvailable,
    val overLimit: Boolean,
    val hint: TradeHint,
    val quickAmounts: List<QuickAmount>,
    val button: TradeButtonLabel,
    val closed: ClosedLine?,
    val canSubmit: Boolean,
    val placing: Boolean,
    val placed: Boolean,
    val notice: TradeNotice
)

sealed interface TradeAvailable {
    data class Cash(val amount: Money) : TradeAvailable

    data class Shares(val shares: String) : TradeAvailable
}

sealed interface TradeHint {
    val isError: Boolean get() = false

    data object None : TradeHint

    data class PerShare(val price: Money) : TradeHint

    data class BuyEstimate(val shares: String, val price: Money) : TradeHint

    data class SellEstimate(val total: Money, val price: Money) : TradeHint

    data class BelowMinimum(val minimum: Money?) : TradeHint {
        override val isError get() = true
    }

    data object OverLimit : TradeHint {
        override val isError get() = true
    }

    data object Invalid : TradeHint {
        override val isError get() = true
    }

    data object Unavailable : TradeHint {
        override val isError get() = true
    }
}

data class QuickAmount(
    val amount: Money,
    val input: String,
    val isMax: Boolean,
    val enabled: Boolean,
    val selected: Boolean
)

/**
 * The one line above the button while the market is closed: when the order fills and at which price,
 * in the phone's own time. Never inside the button (no times or conditions in buttons).
 * US orders fill at the next opening price; NGX orders at that day's closing price, once the close is in.
 * [time] is the exact fill time from the order quote; before a quote, the next open for US and none for NGX
 * (the app only learns the NGX fill time from the quote). [day] is the fill day, or the next session's day.
 */
data class ClosedLine(val side: TradeSide, val atClose: Boolean, val day: Instant, val time: Instant?)

sealed interface TradeButtonLabel {
    data object EnterAmount : TradeButtonLabel

    data object EnterShares : TradeButtonLabel

    data class Buy(val amount: Money, val ticker: String) : TradeButtonLabel

    data class Sell(val shares: String, val ticker: String) : TradeButtonLabel
}

sealed interface TradeOutcome {
    data class Bought(val shares: String, val ticker: String) : TradeOutcome

    data class Sold(val shares: String, val ticker: String, val total: Money) : TradeOutcome

    data class Queued(val side: TradeSide, val fillsAt: Instant?) : TradeOutcome

    data object Placed : TradeOutcome
}
