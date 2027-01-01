package com.thejawnpaul.gptinvestor.features.practice.presentation

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.features.practice.data.paging.PracticeLeaderboardPagingSource
import com.thejawnpaul.gptinvestor.features.practice.data.paging.PracticeTradesPagingSource
import com.thejawnpaul.gptinvestor.features.practice.domain.model.CheckIn
import com.thejawnpaul.gptinvestor.features.practice.domain.model.CheckInAnswer
import com.thejawnpaul.gptinvestor.features.practice.domain.model.ExchangeRates
import com.thejawnpaul.gptinvestor.features.practice.domain.model.Holding
import com.thejawnpaul.gptinvestor.features.practice.domain.model.InvestorHolding
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardEntry
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardPage
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardPeriod
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardStanding
import com.thejawnpaul.gptinvestor.features.practice.domain.model.Money
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderFill
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderPreview
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderRequest
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderSide
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderStatus
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PlacedOrder
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeAccess
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeAccount
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeMarket
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeOrder
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeSuggestion
import com.thejawnpaul.gptinvestor.features.practice.domain.model.RealMoneyAnswer
import com.thejawnpaul.gptinvestor.features.practice.domain.model.RealMoneyCountry
import com.thejawnpaul.gptinvestor.features.practice.domain.model.ShareCard
import com.thejawnpaul.gptinvestor.features.practice.domain.model.StockSearchSection
import com.thejawnpaul.gptinvestor.features.practice.domain.model.TradesPage
import com.thejawnpaul.gptinvestor.features.practice.domain.model.TradesSummary
import com.thejawnpaul.gptinvestor.features.practice.domain.model.Valuation
import com.thejawnpaul.gptinvestor.features.practice.domain.repository.IPracticeRepository
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update

internal class FakePracticeRepository : IPracticeRepository {
    override val access = MutableStateFlow(PracticeAccess(isOn = true, markets = listOf(usMarket)))
    override val account = MutableStateFlow<PracticeAccount?>(account())

    val previews = mutableListOf<OrderRequest>()
    val placed = mutableListOf<Placement>()
    var previewResult: (OrderRequest) -> Either<Failure, OrderPreview> = { Either.Right(Companion.preview(it)) }
    var placeResult: (OrderRequest) -> Either<Failure, PlacedOrder> = { Either.Right(filled(it)) }
    var refreshFailure: Failure? = null
    var refreshCount = 0
    var refreshResult: (() -> Either<Failure, PracticeAccount>)? = null
    var cancelResult: (String) -> Either<Failure, PlacedOrder> = { Either.Left(Failure.ServerError) }
    val cancelled = mutableListOf<String>()
    var suggestionsResult: Either<Failure, List<PracticeSuggestion>> = Either.Left(Failure.ServerError)
    var searchResult: (String) -> Either<Failure, List<StockSearchSection>> = { Either.Left(Failure.ServerError) }
    val searches = mutableListOf<String>()
    val shownOrders = mutableListOf<String>()
    val answers = mutableListOf<RealMoneyAnswer>()
    var answerResult: suspend (RealMoneyAnswer) -> Either<Failure, Unit> = { Either.Right(Unit) }
    var countriesResult: () -> Either<Failure, List<RealMoneyCountry>> = { Either.Left(Failure.ServerError) }
    var tradesResult: (
        OrderSide?,
        String?
    ) -> Either<Failure, TradesPage> = { _, _ -> Either.Left(Failure.ServerError) }
    val tradeRequests = mutableListOf<TradeRequest>()
    var boardResult: (LeaderboardPeriod, Int) -> Either<Failure, LeaderboardPage> = { _, _ ->
        Either.Left(Failure.ServerError)
    }
    val boardRequests = mutableListOf<BoardRequest>()
    var standingResult: (
        LeaderboardPeriod
    ) -> Either<Failure, LeaderboardStanding> = { Either.Left(Failure.ServerError) }
    val standingRequests = mutableListOf<LeaderboardPeriod>()

    override suspend fun refreshAccess(): Flow<Either<Failure, PracticeAccess>> = flowOf(Either.Right(access.value))

    override suspend fun refreshAccount(): Flow<Either<Failure, PracticeAccount>> {
        refreshCount++
        refreshResult?.let { return flowOf(it()) }
        val failure = refreshFailure
        return flowOf(
            when {
                failure != null -> Either.Left(failure)
                else -> account.value?.let { Either.Right(it) } ?: Either.Left(Failure.ServerError)
            }
        )
    }

    override suspend fun getRates(): Flow<Either<Failure, ExchangeRates>> = flowOf(Either.Left(Failure.ServerError))

    override suspend fun preview(request: OrderRequest): Flow<Either<Failure, OrderPreview>> {
        previews += request
        return flowOf(previewResult(request))
    }

    override suspend fun placeOrder(request: OrderRequest, idempotencyKey: String): Flow<Either<Failure, PlacedOrder>> {
        placed += Placement(request, idempotencyKey)
        return flowOf(placeResult(request))
    }

    override suspend fun cancelOrder(id: String): Flow<Either<Failure, PlacedOrder>> {
        cancelled += id
        return flowOf(cancelResult(id))
    }

    val pickedCash = mutableListOf<Money>()
    var pickCashResult: Either<Failure, Unit> = Either.Right(Unit)

    override suspend fun pickStartingCash(amount: Money): Either<Failure, Unit> {
        pickedCash += amount
        if (pickCashResult is Either.Right) account.update { it?.copy(startingCashChoice = null) }
        return pickCashResult
    }

    val savedReasons = mutableListOf<SavedReason>()
    var reasonResult: Either<Failure, Unit> = Either.Right(Unit)

    override suspend fun saveReason(ticker: String, reasonId: String?): Either<Failure, Unit> {
        savedReasons += SavedReason(ticker, reasonId)
        return reasonResult
    }

    val checkInAnswers = mutableListOf<SavedCheckIn>()
    var checkInResult: () -> Either<Failure, CheckIn> = { Either.Left(Failure.ServerError) }
    var checkInAnswerResult: suspend (SavedCheckIn) -> Either<Failure, CheckIn> = { Either.Left(Failure.ServerError) }

    override suspend fun getCheckIn(ticker: String): Either<Failure, CheckIn> = checkInResult()

    override suspend fun answerCheckIn(
        ticker: String,
        answer: CheckInAnswer,
        reasonId: String?
    ): Either<Failure, CheckIn> {
        val saved = SavedCheckIn(ticker, answer, reasonId)
        checkInAnswers += saved
        return checkInAnswerResult(saved)
    }

    override suspend fun getTrades(side: OrderSide?, cursor: String?): Either<Failure, TradesPage> {
        tradeRequests += TradeRequest(side, cursor)
        return tradesResult(side, cursor)
    }

    override fun tradesPaged(side: OrderSide?, onSummary: (TradesSummary) -> Unit): Flow<PagingData<PracticeOrder>> =
        Pager(config = PagingConfig(pageSize = PracticeTradesPagingSource.PAGE_SIZE, enablePlaceholders = false)) {
            PracticeTradesPagingSource(loadPage = { getTrades(side, it) }, onSummary = onSummary)
        }.flow

    override suspend fun getLeaderboard(period: LeaderboardPeriod, page: Int): Either<Failure, LeaderboardPage> {
        boardRequests += BoardRequest(period, page)
        return boardResult(period, page)
    }

    override fun leaderboardPaged(period: LeaderboardPeriod): Flow<PagingData<LeaderboardEntry>> =
        Pager(config = PagingConfig(pageSize = PracticeLeaderboardPagingSource.PAGE_SIZE, enablePlaceholders = false)) {
            PracticeLeaderboardPagingSource(loadPage = { getLeaderboard(period, it) })
        }.flow

    override suspend fun getStanding(period: LeaderboardPeriod): Flow<Either<Failure, LeaderboardStanding>> {
        standingRequests += period
        return flowOf(standingResult(period))
    }

    var holdingsResult: suspend (Long) -> Either<Failure, List<InvestorHolding>> = { Either.Left(Failure.ServerError) }
    val holdingsRequests = mutableListOf<Long>()

    override suspend fun getInvestorHoldings(investorNumber: Long): Either<Failure, List<InvestorHolding>> {
        holdingsRequests += investorNumber
        return holdingsResult(investorNumber)
    }

    var shareCardResult: suspend (ShareCard) -> Either<Failure, ByteArray> = { Either.Left(Failure.ServerError) }
    val shareCardRequests = mutableListOf<ShareCard>()

    override suspend fun getShareCard(card: ShareCard): Either<Failure, ByteArray> {
        shareCardRequests += card
        return shareCardResult(card)
    }

    override suspend fun getSuggestions(): Flow<Either<Failure, List<PracticeSuggestion>>> = flowOf(suggestionsResult)

    override suspend fun search(query: String): Either<Failure, List<StockSearchSection>> {
        searches += query
        return searchResult(query)
    }

    override suspend fun markRealMoneyAskShown(orderId: String): Either<Failure, Unit> {
        shownOrders += orderId
        return Either.Right(Unit)
    }

    val circlesAnswers = mutableListOf<String>()
    var circlesResult: suspend (String) -> Either<Failure, Unit> = {
        account.update { it?.copy(circlesQuestion = null) }
        Either.Right(Unit)
    }

    override suspend fun saveCirclesInterest(optionId: String): Either<Failure, Unit> {
        circlesAnswers += optionId
        return circlesResult(optionId)
    }

    override suspend fun getRealMoneyCountries(): Either<Failure, List<RealMoneyCountry>> = countriesResult()

    override suspend fun saveRealMoneyAnswer(answer: RealMoneyAnswer): Either<Failure, Unit> {
        answers += answer
        return answerResult(answer)
    }

    data class SavedCheckIn(val ticker: String, val answer: CheckInAnswer, val reasonId: String?)

    data class SavedReason(val ticker: String, val reasonId: String?)

    data class Placement(val request: OrderRequest, val key: String)

    data class TradeRequest(val side: OrderSide?, val cursor: String?)

    data class BoardRequest(val period: LeaderboardPeriod, val page: Int)

    companion object {
        val usMarket = PracticeMarket(
            market = "US",
            currency = "USD",
            fractionalShares = true,
            isOpen = true,
            nextOpen = null,
            minimumBuy = usd(100)
        )

        fun usd(amount: Long) = Money(amount, "USD")

        fun holding(ticker: String, shares: String) = Holding(
            ticker = ticker,
            name = ticker,
            market = "US",
            logoUrl = null,
            shares = shares,
            heldShares = "0",
            price = usd(25_000),
            priceAsOf = null,
            value = usd(50_000),
            valueLocal = null,
            cost = usd(45_000),
            costLocal = null,
            gain = usd(5_000),
            gainPct = 11.1
        )

        fun account(
            cash: Long = 1_000_000,
            holdings: List<Holding> = emptyList(),
            openOrders: List<PracticeOrder> = emptyList()
        ) = PracticeAccount(
            openedAt = null,
            startingCash = usd(1_000_000),
            cash = usd(cash),
            heldCash = usd(0),
            valuation = Valuation(total = usd(cash), gain = usd(0), returnPct = 0.0, rate = null, asOf = null),
            holdings = holdings,
            openOrders = openOrders
        )

        fun preview(request: OrderRequest, queued: Boolean = false) = OrderPreview(
            ticker = request.ticker,
            market = "US",
            side = if (request is OrderRequest.Buy) OrderSide.Buy else OrderSide.Sell,
            shares = "1.99",
            price = usd(25_120),
            rate = null,
            total = usd(50_000),
            totalLocal = null,
            leftOver = null,
            queued = queued,
            estimate = queued,
            fillsAt = if (queued) Instant.fromEpochSeconds(1_800_000_000) else null,
            cancellableUntil = null
        )

        fun filled(request: OrderRequest) = PlacedOrder(
            order = order(request, OrderStatus.Filled).copy(
                fill = OrderFill(
                    filledAt = null,
                    shares = "1.990445",
                    price = usd(25_120),
                    rate = null,
                    total = usd(50_000),
                    totalLocal = null,
                    leftOver = null,
                    gain = null,
                    gainLocal = null
                )
            ),
            account = null
        )

        fun order(request: OrderRequest, status: OrderStatus) = PracticeOrder(
            id = "o1",
            ticker = request.ticker,
            market = "US",
            name = request.ticker,
            logoUrl = null,
            side = if (request is OrderRequest.Buy) OrderSide.Buy else OrderSide.Sell,
            status = status,
            amount = (request as? OrderRequest.Buy)?.let { usd(it.amount) },
            sharesRequested = (request as? OrderRequest.Sell)?.shares,
            createdAt = null,
            fillsAt = if (status == OrderStatus.Queued) Instant.fromEpochSeconds(1_800_000_000) else null,
            cancellableUntil = null,
            fill = null,
            failure = null
        )
    }
}
