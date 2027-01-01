package com.thejawnpaul.gptinvestor.features.practice.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.thejawnpaul.gptinvestor.core.api.KtorResponse
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.core.preferences.AppPreferences
import com.thejawnpaul.gptinvestor.features.practice.data.paging.PracticeLeaderboardPagingSource
import com.thejawnpaul.gptinvestor.features.practice.data.paging.PracticeTradesPagingSource
import com.thejawnpaul.gptinvestor.features.practice.data.remote.AccountResponse
import com.thejawnpaul.gptinvestor.features.practice.data.remote.CheckInAnswerRequest
import com.thejawnpaul.gptinvestor.features.practice.data.remote.CirclesInterestRequest
import com.thejawnpaul.gptinvestor.features.practice.data.remote.MoneyRemote
import com.thejawnpaul.gptinvestor.features.practice.data.remote.OrderRemote
import com.thejawnpaul.gptinvestor.features.practice.data.remote.OrderResponse
import com.thejawnpaul.gptinvestor.features.practice.data.remote.PickStartingCashRequest
import com.thejawnpaul.gptinvestor.features.practice.data.remote.PracticeApiService
import com.thejawnpaul.gptinvestor.features.practice.data.remote.PracticeErrorRemote
import com.thejawnpaul.gptinvestor.features.practice.data.remote.RealMoneyAskRemote
import com.thejawnpaul.gptinvestor.features.practice.data.remote.RealMoneyShownRequest
import com.thejawnpaul.gptinvestor.features.practice.data.remote.SaveReasonRequest
import com.thejawnpaul.gptinvestor.features.practice.data.remote.key
import com.thejawnpaul.gptinvestor.features.practice.data.remote.toDomain
import com.thejawnpaul.gptinvestor.features.practice.data.remote.toRemote
import com.thejawnpaul.gptinvestor.features.practice.domain.PracticeAvailability
import com.thejawnpaul.gptinvestor.features.practice.domain.model.CheckIn
import com.thejawnpaul.gptinvestor.features.practice.domain.model.CheckInAnswer
import com.thejawnpaul.gptinvestor.features.practice.domain.model.ExchangeRates
import com.thejawnpaul.gptinvestor.features.practice.domain.model.InvestorHolding
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardEntry
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardPage
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardPeriod
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardStanding
import com.thejawnpaul.gptinvestor.features.practice.domain.model.Money
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderPreview
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderRequest
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderSide
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PlacedOrder
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeAccess
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeAccount
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeFailure
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeOrder
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeSuggestion
import com.thejawnpaul.gptinvestor.features.practice.domain.model.RealMoneyAnswer
import com.thejawnpaul.gptinvestor.features.practice.domain.model.RealMoneyAsk
import com.thejawnpaul.gptinvestor.features.practice.domain.model.RealMoneyCountry
import com.thejawnpaul.gptinvestor.features.practice.domain.model.ShareCard
import com.thejawnpaul.gptinvestor.features.practice.domain.model.StockSearchSection
import com.thejawnpaul.gptinvestor.features.practice.domain.model.TradesPage
import com.thejawnpaul.gptinvestor.features.practice.domain.model.TradesSummary
import com.thejawnpaul.gptinvestor.features.practice.domain.repository.IPracticeRepository
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.koin.core.annotation.Singleton

@Singleton(binds = [IPracticeRepository::class, PracticeAvailability::class])
internal class PracticeRepository(private val apiService: PracticeApiService, private val preferences: AppPreferences) :
    IPracticeRepository {

    private val loadedAccess = MutableStateFlow<ForUser<PracticeAccess>?>(null)
    private val loadedAccount = MutableStateFlow<ForUser<PracticeAccount>?>(null)
    private val writes = MutableStateFlow(0)

    override val access: Flow<PracticeAccess> = combine(loadedAccess, preferences.userId) { loaded, userId ->
        loaded?.takeIf { it.userId == userId }?.value ?: PracticeAccess.Off
    }

    override val account: Flow<PracticeAccount?> = combine(loadedAccount, preferences.userId) { loaded, userId ->
        loaded?.takeIf { it.userId == userId }?.value
    }

    override suspend fun refreshAccess(): Flow<Either<Failure, PracticeAccess>> = flow {
        val userId = preferences.userId.first()
        val result = call({ apiService.getMarkets() }) { it.toDomain() }
        if (result is Either.Right) loadedAccess.value = ForUser(userId, result.b)
        emit(result)
    }

    override suspend fun refreshAccount(): Flow<Either<Failure, PracticeAccount>> = flow {
        emit(loadAccount())
    }

    override suspend fun getRates(): Flow<Either<Failure, ExchangeRates>> = flow {
        emit(call({ apiService.getRates() }) { it.toDomain() })
    }

    override suspend fun preview(request: OrderRequest): Flow<Either<Failure, OrderPreview>> = flow {
        emit(call({ apiService.preview(request.toRemote()) }) { it.preview.toDomain() })
    }

    override suspend fun placeOrder(request: OrderRequest, idempotencyKey: String): Flow<Either<Failure, PlacedOrder>> =
        flow {
            emit(write { apiService.placeOrder(request.toRemote(), idempotencyKey) })
        }

    override suspend fun cancelOrder(id: String): Flow<Either<Failure, PlacedOrder>> = flow {
        emit(write { apiService.cancelOrder(id) })
    }

    override suspend fun pickStartingCash(amount: Money): Either<Failure, Unit> =
        writeAccount { apiService.pickStartingCash(PickStartingCashRequest(amount.amount)) }

    override suspend fun saveReason(ticker: String, reasonId: String?): Either<Failure, Unit> =
        writeAccount { apiService.saveReason(ticker, SaveReasonRequest(reasonId)) }

    override suspend fun getCheckIn(ticker: String): Either<Failure, CheckIn> =
        call({ apiService.getCheckIn(ticker) }) { it.checkIn.toDomain() }

    override suspend fun answerCheckIn(
        ticker: String,
        answer: CheckInAnswer,
        reasonId: String?
    ): Either<Failure, CheckIn> {
        val userId = preferences.userId.first()
        val result = call({ apiService.answerCheckIn(ticker, CheckInAnswerRequest(answer.key, reasonId)) }) {
            it.checkIn.toDomain()
        }
        if (result is Either.Right) {
            writes.update { it + 1 }
            loadedAccount.update { loaded ->
                loaded?.takeIf { it.userId == userId }?.let { it.copy(value = it.value.withAnswered(result.b)) }
                    ?: loaded
            }
            if (loadedAccount.value?.userId != userId) loadAccount()
        }
        return result
    }

    private fun PracticeAccount.withAnswered(answered: CheckIn) = copy(
        checkIn = checkIn?.takeUnless { it.ticker == answered.ticker },
        holdings = holdings.map { if (it.ticker == answered.ticker) it.copy(reason = answered.reason) else it }
    )

    private suspend fun writeAccount(send: suspend () -> KtorResponse<AccountResponse>): Either<Failure, Unit> {
        val userId = preferences.userId.first()
        val writesBefore = writes.value
        val result = call(send) { it.account.toDomain() }
        return when (result) {
            is Either.Left -> result
            is Either.Right -> {
                val isLatest = writes.value == writesBefore
                writes.update { it + 1 }
                if (isLatest) loadedAccount.value = ForUser(userId, result.b) else loadAccount()
                Either.Right(Unit)
            }
        }
    }

    override suspend fun getTrades(side: OrderSide?, cursor: String?): Either<Failure, TradesPage> =
        call({ apiService.getTrades(side?.key, cursor) }) { it.toDomain() }

    override fun tradesPaged(side: OrderSide?, onSummary: (TradesSummary) -> Unit): Flow<PagingData<PracticeOrder>> =
        Pager(
            config = PagingConfig(
                pageSize = PracticeTradesPagingSource.PAGE_SIZE,
                enablePlaceholders = false,
                initialLoadSize = PracticeTradesPagingSource.PAGE_SIZE
            ),
            pagingSourceFactory = {
                PracticeTradesPagingSource(loadPage = { cursor -> getTrades(side, cursor) }, onSummary = onSummary)
            }
        ).flow

    override suspend fun getLeaderboard(period: LeaderboardPeriod, page: Int): Either<Failure, LeaderboardPage> =
        call({ apiService.getLeaderboard(period.key, page) }) { it.toDomain() }

    override fun leaderboardPaged(period: LeaderboardPeriod): Flow<PagingData<LeaderboardEntry>> = Pager(
        config = PagingConfig(
            pageSize = PracticeLeaderboardPagingSource.PAGE_SIZE,
            enablePlaceholders = false,
            initialLoadSize = PracticeLeaderboardPagingSource.PAGE_SIZE
        ),
        pagingSourceFactory = { PracticeLeaderboardPagingSource(loadPage = { page -> getLeaderboard(period, page) }) }
    ).flow

    override suspend fun getStanding(period: LeaderboardPeriod): Flow<Either<Failure, LeaderboardStanding>> = flow {
        emit(call({ apiService.getStanding(period.key) }) { it.toDomain() })
    }

    override suspend fun getInvestorHoldings(investorNumber: Long): Either<Failure, List<InvestorHolding>> =
        call({ apiService.getInvestorHoldings(investorNumber) }) { it.toDomain() }

    override suspend fun getShareCard(card: ShareCard): Either<Failure, ByteArray> = call(
        {
            when (card) {
                is ShareCard.Holding -> apiService.getHoldingShareCard(card.ticker)
                is ShareCard.Sale -> apiService.getSaleShareCard(card.orderId)
                is ShareCard.Results -> apiService.getResultsShareCard(card.period.key)
            }
        }
    ) { image -> image.takeIf { it.isNotEmpty() } }

    override suspend fun getSuggestions(): Flow<Either<Failure, List<PracticeSuggestion>>> = flow {
        emit(call({ apiService.getSuggestions() }) { it.toDomain() })
    }

    override suspend fun search(query: String): Either<Failure, List<StockSearchSection>> =
        call({ apiService.search(query) }) { it.toDomain() }

    override suspend fun markRealMoneyAskShown(orderId: String): Either<Failure, Unit> =
        call({ apiService.markRealMoneyShown(RealMoneyShownRequest(orderId)) }) { }

    override suspend fun saveCirclesInterest(optionId: String): Either<Failure, Unit> {
        val userId = preferences.userId.first()
        val result = call({ apiService.saveCirclesInterest(CirclesInterestRequest(optionId)) }) { }
        if (result is Either.Right) {
            writes.update { it + 1 }
            loadedAccount.update { loaded ->
                loaded?.takeIf { it.userId == userId }
                    ?.let { it.copy(value = it.value.copy(circlesQuestion = null)) }
                    ?: loaded
            }
        }
        return result
    }

    override suspend fun getRealMoneyCountries(): Either<Failure, List<RealMoneyCountry>> =
        call({ apiService.getSupportedCountries() }) { it.toDomain() }

    override suspend fun saveRealMoneyAnswer(answer: RealMoneyAnswer): Either<Failure, Unit> =
        call({ apiService.saveRealMoneyAnswer(answer.toRemote()) }) { }

    private suspend fun loadAccount(): Either<Failure, PracticeAccount> {
        val userId = preferences.userId.first()
        val writesBefore = writes.value
        val result = call({ apiService.getAccount() }) { it.account.toDomain() }
        if (result is Either.Right && writes.value == writesBefore) loadedAccount.value = ForUser(userId, result.b)
        return result
    }

    private suspend fun write(send: suspend () -> KtorResponse<OrderResponse>): Either<Failure, PlacedOrder> {
        val userId = preferences.userId.first()
        val first = sendWrite(send)
        val result = if (first is WriteResult.Busy) sendWrite(send) else first
        if (result is WriteResult.Accepted) writes.update { it + 1 }
        val account = (result as? WriteResult.Accepted)?.let { accepted ->
            accepted.account?.also { loadedAccount.value = ForUser(userId, it) }
                ?: (loadAccount() as? Either.Right)?.b
        }
        return when (result) {
            is WriteResult.Accepted -> result.order?.let {
                Either.Right(PlacedOrder(order = it, account = account, realMoneyAsk = result.realMoneyAsk))
            } ?: Either.Left(Failure.DataError)
            is WriteResult.Failed -> Either.Left(result.failure)
            WriteResult.Busy -> Either.Left(PracticeFailure.Busy)
        }
    }

    private suspend fun sendWrite(send: suspend () -> KtorResponse<OrderResponse>): WriteResult = try {
        val response = send()
        val body = response.body
        if (response.isSuccessful) {
            WriteResult.Accepted(
                order = body?.order?.toDomain(),
                account = body?.account?.toDomain(),
                realMoneyAsk = body?.realMoneyAsk()
            )
        } else {
            val error = parseError(response.errorBody)
            when (error?.error) {
                DUPLICATE_ORDER -> WriteResult.Accepted(order = error.order(), account = null)
                BUSY -> WriteResult.Busy
                else -> WriteResult.Failed(error.toFailure())
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        WriteResult.Failed(e.toFailure())
    }

    private suspend fun <R, T : Any> call(request: suspend () -> KtorResponse<R>, map: (R) -> T?): Either<Failure, T> =
        try {
            val response = request()
            val body = response.body
            if (response.isSuccessful && body != null) {
                map(body)?.let { Either.Right(it) } ?: Either.Left(Failure.DataError)
            } else {
                Either.Left(parseError(response.errorBody).toFailure())
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Either.Left(e.toFailure())
        }

    private fun Throwable.toFailure(): Failure =
        if (generateSequence(this) { it.cause }.any { it is SerializationException }) {
            Failure.DataError
        } else {
            Failure.NetworkConnection
        }

    private fun parseError(body: String?): PracticeErrorRemote? = body?.takeIf { it.isNotBlank() }?.let {
        runCatching { errorJson.decodeFromString<PracticeErrorRemote>(it) }.getOrNull()
    }

    private fun PracticeErrorRemote.order(): PracticeOrder? = order?.let {
        runCatching { errorJson.decodeFromJsonElement(OrderRemote.serializer(), it).toDomain() }.getOrNull()
    }

    private fun OrderResponse.realMoneyAsk(): RealMoneyAsk? = realMoneyAsk?.let {
        runCatching { errorJson.decodeFromJsonElement(RealMoneyAskRemote.serializer(), it).toDomain() }.getOrNull()
    }

    private fun PracticeErrorRemote?.toFailure(): Failure = when (this?.error) {
        "sign_up_required" -> PracticeFailure.SignUpRequired
        "invalid_order" -> PracticeFailure.InvalidOrder(message)
        "below_minimum" -> PracticeFailure.BelowMinimum(minimum?.toDomain(), sharePrice?.toDomain())
        "insufficient_cash" -> PracticeFailure.InsufficientCash(
            (available as? JsonObject)?.let {
                runCatching {
                    errorJson.decodeFromJsonElement(MoneyRemote.serializer(), it).toDomain()
                }.getOrNull()
            }
        )
        "insufficient_shares" -> PracticeFailure.InsufficientShares((available as? JsonPrimitive)?.content)
        "unknown_ticker" -> PracticeFailure.UnknownTicker
        "price_unavailable" -> PracticeFailure.PriceUnavailable
        "rate_unavailable" -> PracticeFailure.RateUnavailable
        "practice_paused" -> PracticeFailure.Paused
        "order_not_cancellable" -> PracticeFailure.NotCancellable(order())
        "invalid_answer" -> PracticeFailure.InvalidAnswer
        "not_found" -> PracticeFailure.NotFound
        "not_due" -> PracticeFailure.NotDue
        BUSY -> PracticeFailure.Busy
        else -> Failure.ServerError
    }

    private data class ForUser<T>(val userId: String?, val value: T)

    private sealed interface WriteResult {
        data class Accepted(
            val order: PracticeOrder?,
            val account: PracticeAccount?,
            val realMoneyAsk: RealMoneyAsk? = null
        ) : WriteResult

        data class Failed(val failure: Failure) : WriteResult

        data object Busy : WriteResult
    }

    private companion object {
        const val DUPLICATE_ORDER = "duplicate_order"
        const val BUSY = "busy"
        val errorJson = Json {
            ignoreUnknownKeys = true
            isLenient = true
        }
    }
}
