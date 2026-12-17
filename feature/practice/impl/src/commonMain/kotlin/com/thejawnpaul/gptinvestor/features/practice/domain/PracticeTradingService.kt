package com.thejawnpaul.gptinvestor.features.practice.domain

import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderSide
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderStatus
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeAccess
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeAccount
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
    private val _results = Channel<TradeMessage>(Channel.BUFFERED)
    override val results: Flow<TradeMessage> = _results.receiveAsFlow()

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
        holding = holding?.let { HeldShares(shares = it.shares, gainPct = it.gainPct) },
        waitingOrder = waiting?.let { order ->
            when (order.side) {
                OrderSide.Buy -> order.amount?.let { WaitingOrder.Buy(it, order.fillsAt) }
                OrderSide.Sell -> order.sharesRequested?.let { WaitingOrder.Sell(it, order.fillsAt) }
            }
        },
        isNewPractiser = account.holdings.isEmpty() && account.openOrders.isEmpty()
    )
}
