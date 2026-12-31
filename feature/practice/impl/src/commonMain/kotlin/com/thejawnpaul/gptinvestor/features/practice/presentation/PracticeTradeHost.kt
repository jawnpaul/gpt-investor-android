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
import com.thejawnpaul.gptinvestor.features.practice.domain.TradeMessageAction
import com.thejawnpaul.gptinvestor.features.practice.domain.TradeRequest
import com.thejawnpaul.gptinvestor.features.practice.domain.model.ShareRequest
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.TradeOutcome
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.TradeSide
import com.thejawnpaul.gptinvestor.features.practice.presentation.ui.PracticeReasonSheet
import com.thejawnpaul.gptinvestor.features.practice.presentation.ui.PracticeShareSheet
import com.thejawnpaul.gptinvestor.features.practice.presentation.ui.PracticeTradeSheet
import com.thejawnpaul.gptinvestor.features.practice.presentation.ui.RealMoneySheet
import com.thejawnpaul.gptinvestor.features.practice.presentation.ui.StartingCashSheet
import com.thejawnpaul.gptinvestor.features.practice.presentation.ui.TradeDetailsSheet
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeReasonEvent
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeReasonViewModel
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeShareAction
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeShareEvent
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeShareViewModel
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeTradeAction
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeTradeEvent
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeTradeViewModel
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.RealMoneyAction
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.RealMoneyEvent
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.RealMoneyViewModel
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.StartingCashEvent
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.StartingCashViewModel
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.TradeDetailsViewModel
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

        val detailsViewModel = koinViewModel<TradeDetailsViewModel>()
        val detailsState by detailsViewModel.state.collectAsState()
        val shareViewModel = koinViewModel<PracticeShareViewModel>()
        val shareState by shareViewModel.state.collectAsState()

        LaunchedEffect(detailsViewModel) { trading.detailsRequests.collect(detailsViewModel::open) }

        LaunchedEffect(shareViewModel) {
            trading.shareRequests.collect { shareViewModel.handleEvent(PracticeShareEvent.Open(it)) }
        }

        LaunchedEffect(shareViewModel) {
            shareViewModel.actions.collect { action ->
                when (action) {
                    is PracticeShareAction.ShareImage -> shareImage(action.png, SHARE_LINK)
                }
            }
        }

        LaunchedEffect(reasonViewModel) {
            trading.reasonRequests.collect { reasonViewModel.handleEvent(PracticeReasonEvent.Open(it)) }
        }

        val cashViewModel = koinViewModel<StartingCashViewModel>()
        val cashSheet by cashViewModel.state.collectAsState()

        LaunchedEffect(cashViewModel) {
            trading.requests.collect { cashViewModel.handleEvent(StartingCashEvent.Open(it)) }
        }

        LaunchedEffect(viewModel, cashViewModel) {
            cashViewModel.trades.collect {
                tradePageId = navigator.currentPageId()
                viewModel.handleEvent(PracticeTradeEvent.Open(it))
            }
        }

        LaunchedEffect(viewModel) {
            viewModel.actions.collect { action ->
                when (action) {
                    is PracticeTradeAction.Done -> {
                        val outcome = action.outcome
                        val pageId = tradePageId
                        launch {
                            val message = TradeMessage(
                                text = outcomeMessage(outcome),
                                isQueued = outcome is TradeOutcome.Queued,
                                action = messageAction(trading, outcome)
                            )
                            if (outcome is TradeOutcome.Bought && action.realMoney == null) {
                                reasonViewModel.askAfterBuying(outcome.ticker) { trading.report(message) }
                            } else {
                                trading.report(message)
                            }
                            action.realMoney?.let { prompt ->
                                delay(TRADE_TOAST_MS)
                                val stillThere = navigator.currentPageId() == pageId
                                val sheetOpen = viewModel.state.value.sheet != null ||
                                    reasonViewModel.state.value.sheet != null ||
                                    detailsViewModel.state.value != null ||
                                    shareViewModel.state.value != null ||
                                    cashViewModel.state.value != null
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

        cashSheet?.let { sheet ->
            StartingCashSheet(
                sheet = sheet,
                onMove = { cashViewModel.handleEvent(StartingCashEvent.Move(it)) },
                onStart = { cashViewModel.handleEvent(StartingCashEvent.Start) },
                onDismiss = { cashViewModel.handleEvent(StartingCashEvent.Dismiss) }
            )
        }

        state.sheet?.let { sheet ->
            PracticeTradeSheet(
                sheet = sheet,
                onDismiss = { viewModel.handleEvent(PracticeTradeEvent.Dismiss) },
                onSelectSide = { viewModel.handleEvent(PracticeTradeEvent.SelectSide(it)) },
                onInputChange = { viewModel.handleEvent(PracticeTradeEvent.InputChanged(it)) },
                onSubmit = { viewModel.handleEvent(PracticeTradeEvent.Submit) }
            )
        }

        detailsState?.let { state ->
            val trade = state.trade
            TradeDetailsSheet(
                state = state,
                onSell = {
                    detailsViewModel.close()
                    trading.openTrade(TradeRequest(trade.ticker, trade.market, SOURCE_DETAILS, sell = true))
                },
                onShare = {
                    detailsViewModel.close()
                    trading.share(ShareRequest(trade.shareCard, SOURCE_DETAILS))
                },
                onDismiss = detailsViewModel::close
            )
        }

        shareState?.let { share ->
            PracticeShareSheet(
                state = share,
                onShare = { shareViewModel.handleEvent(PracticeShareEvent.Confirm) },
                onRetry = { shareViewModel.handleEvent(PracticeShareEvent.Retry) },
                onDismiss = { shareViewModel.handleEvent(PracticeShareEvent.Dismiss) }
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

private fun messageAction(trading: PracticeTradingService, outcome: TradeOutcome): TradeMessageAction? =
    when (outcome) {
        is TradeOutcome.Sold -> outcome.shareCard?.let { card ->
            TradeMessageAction.Share { trading.share(ShareRequest(card, SOURCE_TRADE_MESSAGE)) }
        } ?: TradeMessageAction.ViewPortfolio
        else -> TradeMessageAction.ViewPortfolio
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
private const val SHARE_LINK = "https://gptinvestorapp.com"
private const val SOURCE_DETAILS = "details"
private const val SOURCE_TRADE_MESSAGE = "trade_message"
