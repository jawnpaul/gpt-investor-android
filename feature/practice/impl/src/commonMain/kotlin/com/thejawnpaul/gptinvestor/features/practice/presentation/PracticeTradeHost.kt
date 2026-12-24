package com.thejawnpaul.gptinvestor.features.practice.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.thejawnpaul.gptinvestor.core.navigation.AppOverlay
import com.thejawnpaul.gptinvestor.core.navigation.PageScope
import com.thejawnpaul.gptinvestor.features.practice.domain.PracticeTradingService
import com.thejawnpaul.gptinvestor.features.practice.domain.TradeMessage
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.TradeOutcome
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.TradeSide
import com.thejawnpaul.gptinvestor.features.practice.presentation.ui.PracticeReasonSheet
import com.thejawnpaul.gptinvestor.features.practice.presentation.ui.PracticeTradeSheet
import com.thejawnpaul.gptinvestor.features.practice.presentation.ui.RealMoneySheet
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeReasonEvent
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeReasonViewModel
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeTradeAction
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeTradeEvent
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeTradeViewModel
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.RealMoneyAction
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.RealMoneyEvent
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.RealMoneyViewModel
import com.thejawnpaul.gptinvestor.practice.Res
import com.thejawnpaul.gptinvestor.practice.practice_bought
import com.thejawnpaul.gptinvestor.practice.practice_buys_when
import com.thejawnpaul.gptinvestor.practice.practice_order_placed
import com.thejawnpaul.gptinvestor.practice.practice_real_money_answered
import com.thejawnpaul.gptinvestor.practice.practice_sells_when
import com.thejawnpaul.gptinvestor.practice.practice_sold
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.Single

@Single(binds = [AppOverlay::class])
internal class PracticeTradeHost(private val trading: PracticeTradingService) : AppOverlay {

    @Composable
    override fun PageScope.Content() {
        val viewModel = koinViewModel<PracticeTradeViewModel>()
        val state by viewModel.state.collectAsState()
        var tradePageId by remember { mutableStateOf<String?>(null) }
        val realMoneyViewModel = koinViewModel<RealMoneyViewModel>()
        val realMoneyState by realMoneyViewModel.state.collectAsState()

        val reasonViewModel = koinViewModel<PracticeReasonViewModel>()
        val reasonState by reasonViewModel.state.collectAsState()

        LaunchedEffect(reasonViewModel) {
            trading.reasonRequests.collect { reasonViewModel.handleEvent(PracticeReasonEvent.Open(it)) }
        }

        LaunchedEffect(viewModel) {
            trading.requests.collect {
                tradePageId = navigator.currentPageId()
                viewModel.handleEvent(PracticeTradeEvent.Open(it))
            }
        }

        LaunchedEffect(viewModel) {
            viewModel.actions.collect { action ->
                when (action) {
                    is PracticeTradeAction.Done -> {
                        trading.report(
                            TradeMessage(
                                text = outcomeMessage(action.outcome),
                                isQueued = action.outcome is TradeOutcome.Queued
                            )
                        )
                        action.realMoney?.let { prompt ->
                            val pageId = tradePageId
                            launch {
                                delay(TRADE_TOAST_MS)
                                val stillThere = navigator.currentPageId() == pageId
                                val sheetOpen =
                                    viewModel.state.value.sheet != null || reasonViewModel.state.value.sheet != null
                                if (stillThere && !sheetOpen) {
                                    realMoneyViewModel.handleEvent(RealMoneyEvent.Offer(prompt))
                                }
                            }
                        }
                    }
                }
            }
        }

        LaunchedEffect(realMoneyViewModel) {
            realMoneyViewModel.actions.collect { action ->
                when (action) {
                    RealMoneyAction.ThankForAnswer -> trading.report(
                        TradeMessage(text = getString(Res.string.practice_real_money_answered), isQueued = false)
                    )
                }
            }
        }

        state.sheet?.let { sheet ->
            PracticeTradeSheet(
                sheet = sheet,
                onDismiss = { viewModel.handleEvent(PracticeTradeEvent.Dismiss) },
                onSelectSide = { viewModel.handleEvent(PracticeTradeEvent.SelectSide(it)) },
                onInputChange = { viewModel.handleEvent(PracticeTradeEvent.InputChanged(it)) },
                onToggleReason = { viewModel.handleEvent(PracticeTradeEvent.ToggleReason(it)) },
                onSubmit = { viewModel.handleEvent(PracticeTradeEvent.Submit) }
            )
        }

        reasonState.sheet?.let { sheet ->
            PracticeReasonSheet(
                sheet = sheet,
                onToggle = { reasonViewModel.handleEvent(PracticeReasonEvent.Toggle(it)) },
                onSave = { reasonViewModel.handleEvent(PracticeReasonEvent.Save) },
                onDismiss = { reasonViewModel.handleEvent(PracticeReasonEvent.Dismiss) }
            )
        }

        realMoneyState.sheet?.let { sheet ->
            RealMoneySheet(sheet = sheet, onEvent = realMoneyViewModel::handleEvent)
        }
    }
}

private suspend fun outcomeMessage(outcome: TradeOutcome): String = when (outcome) {
    is TradeOutcome.Bought -> getString(Res.string.practice_bought, formatShares(outcome.shares), outcome.ticker)
    is TradeOutcome.Sold -> getString(
        Res.string.practice_sold,
        formatShares(outcome.shares),
        outcome.ticker,
        formatMoney(outcome.total)
    )
    is TradeOutcome.Queued -> outcome.fillsAt?.let {
        getString(
            if (outcome.side == TradeSide.Buy) Res.string.practice_buys_when else Res.string.practice_sells_when,
            fillTimeString(it)
        )
    } ?: getString(Res.string.practice_order_placed)
    TradeOutcome.Placed -> getString(Res.string.practice_order_placed)
}

private const val TRADE_TOAST_MS = 2_000L
