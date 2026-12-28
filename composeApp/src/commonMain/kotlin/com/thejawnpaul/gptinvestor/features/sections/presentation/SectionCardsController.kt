package com.thejawnpaul.gptinvestor.features.sections.presentation

import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.preferences.AppPreferences
import com.thejawnpaul.gptinvestor.core.session.CapabilityProvider
import com.thejawnpaul.gptinvestor.core.session.LockedAction
import com.thejawnpaul.gptinvestor.core.session.LockedActionHandler
import com.thejawnpaul.gptinvestor.core.utility.DEFAULT_CURRENCY_SYMBOL
import com.thejawnpaul.gptinvestor.core.utility.toCurrency
import com.thejawnpaul.gptinvestor.features.conversation.domain.model.Conversation
import com.thejawnpaul.gptinvestor.features.conversation.domain.model.GenAiEntityMessage
import com.thejawnpaul.gptinvestor.features.conversation.domain.model.GenAiMessage
import com.thejawnpaul.gptinvestor.features.conversation.domain.model.GenAiTextMessage
import com.thejawnpaul.gptinvestor.features.conversation.domain.model.StructuredConversation
import com.thejawnpaul.gptinvestor.features.practice.EVENT_PRACTICE_ENTRY_TAPPED
import com.thejawnpaul.gptinvestor.features.practice.EVENT_PRACTICE_INTRO_DISMISSED
import com.thejawnpaul.gptinvestor.features.practice.EVENT_PRACTICE_INTRO_SHOWN
import com.thejawnpaul.gptinvestor.features.practice.EVENT_PRACTICE_OFFER_SHOWN
import com.thejawnpaul.gptinvestor.features.practice.EVENT_PRACTICE_SIGNUP_PROMPTED
import com.thejawnpaul.gptinvestor.features.practice.domain.PracticeStock
import com.thejawnpaul.gptinvestor.features.practice.domain.PracticeTrading
import com.thejawnpaul.gptinvestor.features.practice.domain.TradeRequest
import com.thejawnpaul.gptinvestor.features.practice.domain.WaitingOrder
import com.thejawnpaul.gptinvestor.features.practice.practiceSourceParams
import com.thejawnpaul.gptinvestor.features.sections.domain.model.Section
import com.thejawnpaul.gptinvestor.features.sections.domain.model.SectionAction
import com.thejawnpaul.gptinvestor.features.sections.domain.model.StockItem
import com.thejawnpaul.gptinvestor.features.sections.presentation.state.PracticeIntroUi
import com.thejawnpaul.gptinvestor.features.sections.presentation.state.SectionCardsEvent
import com.thejawnpaul.gptinvestor.features.sections.presentation.state.SectionCardsUi
import com.thejawnpaul.gptinvestor.features.sections.presentation.state.SectionStockLine
import com.thejawnpaul.gptinvestor.features.sections.presentation.state.SectionStockUi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

@OptIn(ExperimentalCoroutinesApi::class)
@Factory
class SectionCardsController(
    private val practiceTrading: PracticeTrading,
    private val appPreferences: AppPreferences,
    private val capabilityProvider: CapabilityProvider,
    private val lockedActionHandler: LockedActionHandler,
    @Provided private val analyticsLogger: AnalyticsLogger
) {
    private val _state = MutableStateFlow(SectionCardsUi())
    val state: StateFlow<SectionCardsUi> = _state.asStateFlow()

    private val _links = Channel<String>(Channel.BUFFERED)
    val links: Flow<String> = _links.receiveAsFlow()

    private val shown = mutableSetOf<SectionCardsEvent.StockShown>()

    private var tradeJob: Job? = null

    private lateinit var scope: CoroutineScope

    fun bind(scope: CoroutineScope, conversation: Flow<Conversation>, pageTicker: Flow<String?> = flowOf(null)) {
        this.scope = scope
        val answers = combine(conversation, pageTicker, ::answerStocks).distinctUntilChanged()
        scope.launch {
            answers.flatMapLatest { stocks ->
                positions(stocks).map { positions -> stocks.toUi(positions) }
            }.collect { cards -> _state.update { it.copy(stocksByAnswer = cards) } }
        }
        scope.launch {
            answers.map { it.trades() }.distinctUntilChanged().collect { trades ->
                if (trades.isNotEmpty()) practiceTrading.refresh()
            }
        }
    }

    fun handleEvent(event: SectionCardsEvent) {
        when (event) {
            is SectionCardsEvent.StockShown -> {
                val hasTrade = event.stock.button?.action is SectionAction.PracticeTrade
                if (hasTrade && shown.add(event)) log(EVENT_PRACTICE_OFFER_SHOWN, event.stock.ticker)
            }

            is SectionCardsEvent.ButtonTapped -> when (val action = event.stock.button?.action) {
                is SectionAction.PracticeTrade -> if (tradeJob?.isActive != true) {
                    tradeJob = scope.launch { trade(action) }
                }
                is SectionAction.OpenLink -> _links.trySend(action.link)
                null -> Unit
            }

            SectionCardsEvent.StartPractising -> closeIntro()?.let(practiceTrading::openTrade)

            SectionCardsEvent.DismissIntro -> closeIntro()?.let { log(EVENT_PRACTICE_INTRO_DISMISSED, it.ticker) }
        }
    }

    private suspend fun trade(action: SectionAction.PracticeTrade) {
        val request = TradeRequest(ticker = action.ticker, market = action.market, source = SOURCE)
        if (!capabilityProvider.capabilities.first().canTradePractice) {
            log(EVENT_PRACTICE_SIGNUP_PROMPTED, request.ticker)
            lockedActionHandler.onLockedAction(LockedAction.TradePractice(request.ticker, request.source))
            return
        }
        log(EVENT_PRACTICE_ENTRY_TAPPED, request.ticker)
        val position = practiceTrading.stock(request.ticker, request.market)
        if (position.first().startingCash == null) practiceTrading.refresh()
        val stock = position.first()
        when {
            !stock.canTrade || stock.startingCash == null ->
                _links.trySend(action.deepLink ?: "$COMPANY_LINK${action.ticker}")

            stock.isNewPractiser &&
                !stock.canPickStartingCash &&
                appPreferences.hasPracticeIntroSeen.first() != true -> {
                log(EVENT_PRACTICE_INTRO_SHOWN, request.ticker)
                _state.update { it.copy(intro = PracticeIntroUi(request, stock.startingCash)) }
            }

            else -> practiceTrading.openTrade(request)
        }
    }

    private fun closeIntro(): TradeRequest? {
        val request = _state.value.intro?.request ?: return null
        _state.update { it.copy(intro = null) }
        scope.launch { appPreferences.setHasPracticeIntroSeen(true) }
        return request
    }

    private fun positions(stocks: List<AnswerStock>): Flow<Map<SectionAction.PracticeTrade, PracticeStock>> {
        val trades = stocks.trades()
        if (trades.isEmpty()) return flowOf(emptyMap())
        return combine(trades.map { practiceTrading.stock(it.ticker, it.market) }) { positions ->
            trades.zip(positions).toMap()
        }
    }

    private fun log(event: String, ticker: String) {
        analyticsLogger.logEvent(event, practiceSourceParams(SOURCE) + ("ticker" to ticker))
    }

    private companion object {
        const val SOURCE = "chat"
        const val COMPANY_LINK = "app://gpt-investor/company_detail_screen/"
    }
}

private data class AnswerStock(val messageId: Long, val stock: StockItem, val price: String?)

private fun answerStocks(conversation: Conversation, pageTicker: String?): List<AnswerStock> {
    val messages = (conversation as? StructuredConversation)?.messageList.orEmpty()
    return messages.filterIsInstance<GenAiTextMessage>().flatMap { answer ->
        answer.sections.filterIsInstance<Section.StockList>()
            .flatMap { it.items }
            .filterNot { it.ticker.equals(pageTicker, ignoreCase = true) }
            .map { AnswerStock(messageId = answer.id, stock = it, price = messages.priceOf(it.ticker)) }
    }
}

private fun List<GenAiMessage>.priceOf(ticker: String): String? = filterIsInstance<GenAiEntityMessage>()
    .lastOrNull { it.entity?.ticker.equals(ticker, ignoreCase = true) }
    ?.entity
    ?.let { company -> company.price?.toCurrency(company.currencySymbol ?: DEFAULT_CURRENCY_SYMBOL) }

private fun List<AnswerStock>.trades(): List<SectionAction.PracticeTrade> =
    mapNotNull { it.stock.button?.action as? SectionAction.PracticeTrade }.distinct()

private fun List<AnswerStock>.toUi(
    positions: Map<SectionAction.PracticeTrade, PracticeStock>
): Map<Long, List<SectionStockUi>> = groupBy({ it.messageId }) { item ->
    val position = positions[item.stock.button?.action]
    val holding = position?.holding
    SectionStockUi(
        stock = item.stock,
        line = when {
            position?.waitingOrder is WaitingOrder.Buy -> SectionStockLine.BuyWaiting
            holding != null -> SectionStockLine.Holding(holding.shares)
            else -> SectionStockLine.Listed(item.price)
        }
    )
}
