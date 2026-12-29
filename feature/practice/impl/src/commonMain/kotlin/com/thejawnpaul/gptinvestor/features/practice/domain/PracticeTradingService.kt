package com.thejawnpaul.gptinvestor.features.practice.domain

import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.features.practice.domain.model.DetailsRequest
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderSide
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderStatus
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeAccess
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeAccount
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeOrder
import com.thejawnpaul.gptinvestor.features.practice.domain.model.ReasonRequest
import com.thejawnpaul.gptinvestor.features.practice.domain.model.ShareRequest
import com.thejawnpaul.gptinvestor.features.practice.domain.repository.IPracticeRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import org.koin.core.annotation.Singleton

@Singleton(binds = [PracticeTrading::class, PracticeTradingService::class])
internal class PracticeTradingService(private val repository: IPracticeRepository) : PracticeTrading {

    private val _requests = MutableSharedFlow<TradeRequest>(extraBufferCapacity = 1)
    val requests: SharedFlow<TradeRequest> = _requests.asSharedFlow()
    private val _reasonRequests = MutableSharedFlow<ReasonRequest>(extraBufferCapacity = 1)
    val reasonRequests: SharedFlow<ReasonRequest> = _reasonRequests.asSharedFlow()
    private val _detailsRequests = MutableSharedFlow<DetailsRequest>(extraBufferCapacity = 1)
    val detailsRequests: SharedFlow<DetailsRequest> = _detailsRequests.asSharedFlow()
    private val _shareRequests = MutableSharedFlow<ShareRequest>(extraBufferCapacity = 1)
    val shareRequests: SharedFlow<ShareRequest> = _shareRequests.asSharedFlow()
    private val _results = Channel<TradeMessage>(Channel.BUFFERED)
    override val results: Flow<TradeMessage> = _results.receiveAsFlow()
    private val _portfolioRequests = Channel<String>(Channel.CONFLATED)
    override val portfolioRequests: Flow<String> = _portfolioRequests.receiveAsFlow()

    override val portfolio: Flow<PortfolioSummary?> =
        combine(repository.access, repository.account) { access, account ->
            account?.takeIf { access.isOn }?.let(::portfolioSummary)
        }.distinctUntilChanged()

    override fun stock(ticker: String, market: String): Flow<PracticeStock> =
        combine(repository.access, repository.account) { access, account ->
            practiceStock(ticker, market, access, account)
        }.distinctUntilChanged()

    override suspend fun refresh() {
        val access = repository.refreshAccess().first()
        if (access is Either.Right && access.b.isOn) {
            repository.refreshAccount().first()
        }
    }

    override fun openTrade(request: TradeRequest) {
        _requests.tryEmit(request)
    }

    override fun openReason(ticker: String, source: String) {
        _reasonRequests.tryEmit(ReasonRequest(ticker, source))
    }

    override fun openHolding(ticker: String, source: String) = openDetails(DetailsRequest.Holding(ticker, source))

    fun openDetails(request: DetailsRequest) {
        _detailsRequests.tryEmit(request)
    }

    fun share(request: ShareRequest) {
        _shareRequests.tryEmit(request)
    }

    override fun openPortfolio(source: String) {
        _portfolioRequests.trySend(source)
    }

    fun report(message: TradeMessage) {
        _results.trySend(message)
    }
}

internal fun practiceStock(
    ticker: String,
    market: String,
    access: PracticeAccess,
    account: PracticeAccount?
): PracticeStock {
    if (!access.isOn || access.markets.none { it.market.equals(market, ignoreCase = true) }) {
        return PracticeStock.None
    }
    if (account == null) return PracticeStock.None.copy(canTrade = true)
    val holding = account.holdings.firstOrNull { it.ticker.equals(ticker, ignoreCase = true) }
    val waiting = account.openOrders.firstOrNull {
        it.ticker.equals(ticker, ignoreCase = true) && it.status == OrderStatus.Queued
    }
    return PracticeStock(
        canTrade = true,
        holding = holding?.let {
            HeldShares(
                shares = it.shares,
                gainPct = it.gainPct,
                value = it.value,
                boughtAt = it.boughtAt,
                reason = it.reason,
                canGiveReason = access.buyReasons.isNotEmpty()
            )
        },
        waitingOrder = waiting?.toWaitingOrder(),
        isNewPractiser = account.holdings.isEmpty() && account.openOrders.isEmpty(),
        startingCash = account.startingCash,
        canPickStartingCash = account.startingCashChoice != null
    )
}

internal fun portfolioSummary(account: PracticeAccount): PortfolioSummary = PortfolioSummary(
    total = account.valuation.total,
    returnPct = account.valuation.returnPct,
    waitingOrder = account.openOrders.firstNotNullOfOrNull { order ->
        order.takeIf { it.status == OrderStatus.Queued }?.toWaitingOrder()
    }
)

private fun PracticeOrder.toWaitingOrder(): WaitingOrder? = when (side) {
    OrderSide.Buy -> amount?.let { WaitingOrder.Buy(it, fillsAt) }
    OrderSide.Sell -> sharesRequested?.let { WaitingOrder.Sell(it, fillsAt) }
}
