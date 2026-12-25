package com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.format.NumberStyle
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.features.practice.domain.TradeRequest
import com.thejawnpaul.gptinvestor.features.practice.domain.model.Money
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderPreview
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderRequest
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderSide
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderStatus
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PlacedOrder
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeAccount
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeFailure
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeMarket
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeReason
import com.thejawnpaul.gptinvestor.features.practice.domain.repository.IPracticeRepository
import com.thejawnpaul.gptinvestor.features.practice.presentation.formatShares
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.ClosedLine
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.PracticeTradeUiState
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.QuickAmount
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.RealMoneyPrompt
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.ReasonChoice
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.TradeAvailable
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.TradeButtonLabel
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.TradeHint
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.TradeNotice
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.TradeOutcome
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.TradeSheetUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.TradeSide
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided

sealed interface PracticeTradeEvent {
    data class Open(val request: TradeRequest) : PracticeTradeEvent

    data object Dismiss : PracticeTradeEvent

    data class SelectSide(val side: TradeSide) : PracticeTradeEvent

    data class InputChanged(val value: String) : PracticeTradeEvent

    data class ToggleReason(val id: String) : PracticeTradeEvent

    data object Submit : PracticeTradeEvent
}

sealed interface PracticeTradeAction {
    data class Done(val outcome: TradeOutcome, val realMoney: RealMoneyPrompt? = null) : PracticeTradeAction
}

@OptIn(FlowPreview::class)
@KoinViewModel
internal class PracticeTradeViewModel(
    private val repository: IPracticeRepository,
    @Provided private val analyticsLogger: AnalyticsLogger
) : ViewModel() {

    private val draft = MutableStateFlow<Draft?>(null)
    private val previewOrder = MutableStateFlow<OrderRequest?>(null)
    private val account = repository.account.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val state: StateFlow<PracticeTradeUiState> = combine(draft, account) { draft, account ->
        PracticeTradeUiState(sheet = if (draft != null && account != null) draft.toUi(account) else null)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), PracticeTradeUiState())

    private val _actions = MutableSharedFlow<PracticeTradeAction>(extraBufferCapacity = 1)
    val actions: SharedFlow<PracticeTradeAction> = _actions.asSharedFlow()

    init {
        viewModelScope.launch {
            previewOrder.debounce(PREVIEW_DEBOUNCE_MS).collectLatest { order ->
                if (order != null) runPreview(order)
            }
        }
    }

    fun handleEvent(event: PracticeTradeEvent) {
        when (event) {
            is PracticeTradeEvent.Open -> open(event.request)
            PracticeTradeEvent.Dismiss -> {
                draft.value = null
                previewOrder.value = null
            }
            is PracticeTradeEvent.SelectSide -> edit { d ->
                if (d.side == event.side) d else d.copy(side = event.side, input = d.otherInput, otherInput = d.input)
            }
            is PracticeTradeEvent.InputChanged -> edit { d ->
                d.copy(input = cleanNumberInput(event.value, d.maxDecimals()))
            }
            is PracticeTradeEvent.ToggleReason -> draft.update { d ->
                if (d == null || d.placing || d.placed) d else d.copy(reasonId = event.id.takeIf { it != d.reasonId })
            }
            PracticeTradeEvent.Submit -> submit()
        }
    }

    private fun open(request: TradeRequest) {
        viewModelScope.launch {
            val access = repository.access.first()
            val market = access.markets
                .firstOrNull { it.market.equals(request.market, ignoreCase = true) } ?: return@launch
            val cached = account.value
            val account = cached ?: (repository.refreshAccount().first() as? Either.Right)?.b ?: return@launch
            val holds = account.holdingShares(request.ticker) != null
            previewOrder.value = null
            val opened = Draft(
                ticker = request.ticker,
                market = market,
                source = request.source,
                canSwitchSide = holds,
                side = TradeSide.Buy,
                key = newKey(),
                reasons = access.buyReasons
            )
            draft.value = opened
            log(EVENT_PRACTICE_TRADE_OPENED, opened, mapOf("source" to request.source))
            if (cached != null) repository.refreshAccount().first()
        }
    }

    private fun edit(change: (Draft) -> Draft) {
        val current = draft.value ?: return
        if (current.placing || current.placed) return
        val account = account.value ?: return
        val next = change(current)
        val order = next.order(account)
        val changed = order != current.order(account) || next.side != current.side
        draft.value = next.copy(
            notice = TradeNotice.None,
            check = when {
                !changed -> next.check
                order == null -> Check.Idle
                else -> Check.Pending(current.toUi(account).hint, current.queuedAt())
            },
            previewing = order,
            key = if (changed) newKey() else next.key
        )
        previewOrder.value = order
    }

    private suspend fun runPreview(order: OrderRequest) {
        repository.preview(order).collect { result ->
            val account = account.value ?: return@collect
            draft.update { d ->
                if (d == null || d.previewing != order || d.placing) {
                    d
                } else {
                    when (result) {
                        is Either.Right -> d.copy(check = Check.Ok(result.b))
                        is Either.Left -> d.copy(
                            check = result.a.toCheck(),
                            notice = if (result.a == Failure.NetworkConnection) TradeNotice.Offline else d.notice
                        )
                    }
                }
            }
        }
    }

    private fun submit() {
        val current = draft.value ?: return
        val account = account.value ?: return
        if (!current.canSubmit(account)) return
        val order = current.order(account)?.withReason(current.reasonToSend(account)) ?: return
        val firstTrade = account.holdings.isEmpty() && account.openOrders.isEmpty()
        draft.value = current.copy(placing = true, notice = TradeNotice.None)
        viewModelScope.launch {
            repository.placeOrder(order, current.key).collect { result ->
                when (result) {
                    is Either.Right -> placed(current, order, result.b, firstTrade)
                    is Either.Left -> if (result.a == Failure.DataError) {
                        placed(current, order, null, firstTrade)
                    } else {
                        failed(current, result.a)
                    }
                }
            }
        }
    }

    private suspend fun placed(attempt: Draft, request: OrderRequest, result: PlacedOrder?, firstTrade: Boolean) {
        val order = result?.order
        if (order?.status == OrderStatus.Failed || order?.status == OrderStatus.Cancelled) {
            failed(attempt, null, order.failure?.code ?: order.status.name.lowercase(), freshKey = true)
            return
        }
        val fill = order?.fill
        val outcome = when {
            order?.status == OrderStatus.Queued -> TradeOutcome.Queued(attempt.side, order.fillsAt)
            fill != null && order.side == OrderSide.Buy -> TradeOutcome.Bought(fill.shares, attempt.ticker)
            fill != null -> TradeOutcome.Sold(fill.shares, attempt.ticker, fill.total)
            else -> TradeOutcome.Placed
        }
        val usd = when (request) {
            is OrderRequest.Buy -> request.amount
            is OrderRequest.Sell -> fill?.total?.takeIf { it.currency == USD }?.amount
        }
        log(
            EVENT_PRACTICE_ORDER_PLACED,
            attempt,
            buildMap {
                put("status", order?.status?.name?.lowercase() ?: "placed")
                put("source", attempt.source)
                put("first_trade", firstTrade)
                usd?.let { put("amount_usd", it / 100.0) }
                order?.reason?.takeIf { attempt.side == TradeSide.Buy }?.let { put("reason_id", it.id) }
            }
        )
        if (firstTrade) {
            analyticsLogger.setUserPropertiesOnce(mapOf(PRACTICE_STARTED_AT to Clock.System.now().toString()))
        }
        draft.update { d -> if (d?.key == attempt.key) d.copy(placing = false, placed = true) else d }
        delay(PLACED_TICK_MS)
        draft.update { d -> if (d?.key == attempt.key) null else d }
        val realMoney = result?.realMoneyAsk?.let { RealMoneyPrompt(orderId = result.order.id, ask = it) }
        _actions.emit(PracticeTradeAction.Done(outcome, realMoney))
    }

    private fun failed(
        attempt: Draft,
        failure: Failure?,
        reason: String = failure.reason(),
        freshKey: Boolean = false
    ) {
        log(EVENT_PRACTICE_TRADE_FAILED, attempt, mapOf("reason" to reason))
        val check = failure?.toCheck()?.takeIf { it is Check.Blocked }
        draft.update { d ->
            if (d?.key != attempt.key) {
                d
            } else {
                d.copy(
                    placing = false,
                    key = if (freshKey) newKey() else d.key,
                    check = check ?: d.check,
                    notice = when {
                        check != null -> TradeNotice.None
                        failure == Failure.NetworkConnection -> TradeNotice.Offline
                        else -> TradeNotice.Failed
                    }
                )
            }
        }
    }

    private fun log(event: String, draft: Draft, extra: Map<String, Any>) {
        analyticsLogger.logEvent(
            eventName = event,
            params = mapOf(
                "ticker" to draft.ticker,
                "market" to draft.market.market,
                "side" to draft.side.name.lowercase()
            ) + extra
        )
    }

    @OptIn(ExperimentalUuidApi::class)
    private fun newKey(): String = Uuid.random().toString()

    private companion object {
        const val PREVIEW_DEBOUNCE_MS = 300L
        const val PLACED_TICK_MS = 450L
        const val STOP_TIMEOUT_MS = 5_000L
        const val USD = "USD"
        const val PRACTICE_STARTED_AT = "practice_started_at"
    }
}

internal const val EVENT_PRACTICE_TRADE_OPENED = "practice-trade-opened"
internal const val EVENT_PRACTICE_ORDER_PLACED = "practice-order-placed"
internal const val EVENT_PRACTICE_TRADE_FAILED = "practice-trade-failed"

internal sealed interface Check {
    data object Idle : Check

    data class Pending(val shown: TradeHint, val queuedAt: Instant?) : Check

    data class Ok(val preview: OrderPreview) : Check

    data class Blocked(val hint: TradeHint) : Check

    data object Unchecked : Check
}

internal data class Draft(
    val ticker: String,
    val market: PracticeMarket,
    val source: String,
    val canSwitchSide: Boolean,
    val side: TradeSide,
    val key: String,
    val reasons: List<PracticeReason> = emptyList(),
    val reasonId: String? = null,
    val input: String = "",
    val otherInput: String = "",
    val previewing: OrderRequest? = null,
    val check: Check = Check.Idle,
    val notice: TradeNotice = TradeNotice.None,
    val placing: Boolean = false,
    val placed: Boolean = false
) {
    fun maxDecimals(): Int = when {
        side == TradeSide.Buy -> 2
        market.fractionalShares -> SHARE_DECIMALS
        else -> 0
    }

    fun order(account: PracticeAccount): OrderRequest? = when (side) {
        TradeSide.Buy -> input.toMinorUnits()?.let { OrderRequest.Buy(ticker, it) }
        TradeSide.Sell -> input.toShareCount()?.let { typed ->
            val sellable = account.sellableShares(ticker)
            val all = sellable != null && formatShares(sellable, NumberStyle.English).replace(",", "") == typed
            OrderRequest.Sell(ticker, if (all) sellable else typed)
        }
    }

    fun reasonToSend(account: PracticeAccount): String? = reasonId.takeUnless { account.hasReason(ticker) }

    fun canSubmit(account: PracticeAccount): Boolean = order(account) != null &&
        !placing &&
        !placed &&
        check !is Check.Pending &&
        check !is Check.Blocked

    fun toUi(account: PracticeAccount): TradeSheetUi {
        val order = order(account)
        val queuedAt = queuedAt()
        return TradeSheetUi(
            ticker = ticker,
            canSwitchSide = canSwitchSide,
            side = side,
            input = input,
            currency = account.cash.currency,
            available = when (side) {
                TradeSide.Buy -> TradeAvailable.Cash(account.cash)
                TradeSide.Sell -> TradeAvailable.Shares(account.sellableShares(ticker) ?: "0")
            },
            overLimit = (check as? Check.Blocked)?.hint == TradeHint.OverLimit,
            hint = hint(account, order),
            quickAmounts = if (side == TradeSide.Buy) quickAmounts(account.cash, order) else emptyList(),
            reasons = if (side == TradeSide.Buy && (placing || placed || !account.hasReason(ticker))) {
                reasons.map { ReasonChoice(id = it.id, label = it.label, selected = it.id == reasonId) }
            } else {
                emptyList()
            },
            button = when (order) {
                null -> if (side == TradeSide.Buy) TradeButtonLabel.EnterAmount else TradeButtonLabel.EnterShares
                is OrderRequest.Buy -> TradeButtonLabel.Buy(Money(order.amount, account.cash.currency), ticker)
                is OrderRequest.Sell -> TradeButtonLabel.Sell(input.trimEnd('.'), ticker)
            },
            closed = closedLine(queuedAt),
            canSubmit = canSubmit(account),
            placing = placing,
            placed = placed,
            notice = notice
        )
    }

    private fun hint(account: PracticeAccount, order: OrderRequest?): TradeHint = when (val c = check) {
        is Check.Ok -> when (side) {
            TradeSide.Buy -> TradeHint.BuyEstimate(c.preview.shares, c.preview.price)
            TradeSide.Sell -> TradeHint.SellEstimate(c.preview.total, c.preview.price)
        }
        is Check.Blocked -> c.hint
        is Check.Pending -> c.shown
        Check.Idle, Check.Unchecked -> when {
            order != null -> TradeHint.None
            else -> account.holdings.firstOrNull { it.ticker.equals(ticker, ignoreCase = true) }
                ?.let { TradeHint.PerShare(it.price) }
                ?: TradeHint.None
        }
    }

    fun queuedAt(): Instant? = when (val c = check) {
        is Check.Ok -> c.preview.fillsAt.takeIf { c.preview.queued }
        is Check.Pending -> c.queuedAt
        else -> null
    }

    private fun closedLine(queuedAt: Instant?): ClosedLine? {
        if (queuedAt == null && (market.isOpen || (check as? Check.Ok)?.preview?.queued == false)) return null
        val atClose = market.fillsAtClose
        val day = queuedAt ?: market.nextOpen ?: return null
        return ClosedLine(side, atClose, day, queuedAt ?: market.nextOpen.takeIf { !atClose })
    }

    private fun quickAmounts(cash: Money, order: OrderRequest?): List<QuickAmount> {
        val typed = (order as? OrderRequest.Buy)?.amount
        val fixed = QUICK_AMOUNTS.map { amount ->
            QuickAmount(
                amount = Money(amount, cash.currency),
                input = amount.toInput(),
                isMax = false,
                enabled = amount <= cash.amount,
                selected = typed == amount
            )
        }
        val max = QuickAmount(
            amount = cash,
            input = cash.amount.toInput(),
            isMax = true,
            enabled = cash.amount > 0,
            selected = typed != null && typed == cash.amount && typed !in QUICK_AMOUNTS
        )
        return fixed + max
    }

    private companion object {
        const val SHARE_DECIMALS = 4
        val QUICK_AMOUNTS = listOf(5_000L, 10_000L, 50_000L)
    }
}

internal fun PracticeAccount.holdingShares(ticker: String): String? =
    holdings.firstOrNull { it.ticker.equals(ticker, ignoreCase = true) }?.shares

internal fun PracticeAccount.hasReason(ticker: String): Boolean =
    holdings.any { it.ticker.equals(ticker, ignoreCase = true) && it.reason != null } ||
        openOrders.any { it.ticker.equals(ticker, ignoreCase = true) && it.reason != null }

private fun OrderRequest.withReason(reasonId: String?): OrderRequest = when (this) {
    is OrderRequest.Buy -> copy(reasonId = reasonId)
    is OrderRequest.Sell -> this
}

internal fun PracticeAccount.sellableShares(ticker: String): String? {
    val holding = holdings.firstOrNull { it.ticker.equals(ticker, ignoreCase = true) } ?: return null
    val shares = holding.shares.toMicroShares() ?: return holding.shares
    val reserved = holding.heldShares.toMicroShares() ?: 0L
    return (shares - reserved).coerceAtLeast(0L).toShareString()
}

internal fun Failure.toCheck(): Check = when (this) {
    is PracticeFailure.BelowMinimum -> Check.Blocked(TradeHint.BelowMinimum(minimum))
    is PracticeFailure.InsufficientCash, is PracticeFailure.InsufficientShares -> Check.Blocked(TradeHint.OverLimit)
    is PracticeFailure.InvalidOrder -> Check.Blocked(TradeHint.Invalid)
    PracticeFailure.UnknownTicker,
    PracticeFailure.PriceUnavailable,
    PracticeFailure.RateUnavailable,
    PracticeFailure.Paused -> Check.Blocked(TradeHint.Unavailable)
    else -> Check.Unchecked
}

private fun Failure?.reason(): String = when (this) {
    is PracticeFailure -> code
    Failure.NetworkConnection -> "offline"
    Failure.DataError -> "data_error"
    else -> "server_error"
}
