package com.thejawnpaul.gptinvestor.features.practice.data.repository

import com.thejawnpaul.gptinvestor.core.api.KtorResponse
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.core.preferences.AppPreferences
import com.thejawnpaul.gptinvestor.features.practice.data.remote.MoneyRemote
import com.thejawnpaul.gptinvestor.features.practice.data.remote.OrderResponse
import com.thejawnpaul.gptinvestor.features.practice.data.remote.PracticeApiService
import com.thejawnpaul.gptinvestor.features.practice.data.remote.PracticeErrorRemote
import com.thejawnpaul.gptinvestor.features.practice.data.remote.key
import com.thejawnpaul.gptinvestor.features.practice.data.remote.toBody
import com.thejawnpaul.gptinvestor.features.practice.data.remote.toDomain
import com.thejawnpaul.gptinvestor.features.practice.domain.PracticeAvailability
import com.thejawnpaul.gptinvestor.features.practice.domain.model.ExchangeRates
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardPage
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardPeriod
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardStanding
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderPreview
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderRequest
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderSide
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PlacedOrder
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeAccount
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeFailure
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeMarket
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeSuggestion
import com.thejawnpaul.gptinvestor.features.practice.domain.model.TradesPage
import com.thejawnpaul.gptinvestor.features.practice.domain.repository.IPracticeRepository
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.koin.core.annotation.Singleton

@Singleton(binds = [IPracticeRepository::class, PracticeAvailability::class])
internal class PracticeRepository(private val apiService: PracticeApiService, private val preferences: AppPreferences) :
    IPracticeRepository {

    private val loadedMarkets = MutableStateFlow<ForUser<List<PracticeMarket>>?>(null)
    private val loadedAccount = MutableStateFlow<ForUser<PracticeAccount>?>(null)

    override val markets: Flow<List<PracticeMarket>> = combine(loadedMarkets, preferences.userId) { loaded, userId ->
        loaded?.takeIf { it.userId == userId }?.value.orEmpty()
    }

    override val account: Flow<PracticeAccount?> = combine(loadedAccount, preferences.userId) { loaded, userId ->
        loaded?.takeIf { it.userId == userId }?.value
    }

    override suspend fun refreshMarkets(): Flow<Either<Failure, List<PracticeMarket>>> = flow {
        val userId = preferences.userId.first()
        val result = call({ apiService.getMarkets() }) { it.toDomain() }
        if (result is Either.Right) loadedMarkets.value = ForUser(userId, result.b)
        emit(result)
    }

    override suspend fun refreshAccount(): Flow<Either<Failure, PracticeAccount>> = flow {
        emit(loadAccount())
    }

    override suspend fun getRates(): Flow<Either<Failure, ExchangeRates>> = flow {
        emit(call({ apiService.getRates() }) { it.toDomain() })
    }

    override suspend fun preview(request: OrderRequest): Flow<Either<Failure, OrderPreview>> = flow {
        emit(call({ apiService.preview(request.toBody()) }) { it.preview.toDomain() })
    }

    override suspend fun placeOrder(request: OrderRequest, idempotencyKey: String): Flow<Either<Failure, PlacedOrder>> =
        flow {
            emit(write { apiService.placeOrder(request.toBody(), idempotencyKey) })
        }

    override suspend fun cancelOrder(id: String): Flow<Either<Failure, PlacedOrder>> = flow {
        emit(write { apiService.cancelOrder(id) })
    }

    override suspend fun getTrades(side: OrderSide?, cursor: String?, limit: Int): Either<Failure, TradesPage> =
        call({ apiService.getTrades(side?.key, cursor, limit) }) { it.toDomain() }

    override suspend fun getLeaderboard(
        period: LeaderboardPeriod,
        page: Int,
        pageSize: Int
    ): Either<Failure, LeaderboardPage> =
        call({ apiService.getLeaderboard(period.key, page, pageSize) }) { it.toDomain() }

    override suspend fun getStanding(period: LeaderboardPeriod): Flow<Either<Failure, LeaderboardStanding>> = flow {
        emit(call({ apiService.getStanding(period.key) }) { it.toDomain() })
    }

    override suspend fun getSuggestions(limit: Int): Flow<Either<Failure, List<PracticeSuggestion>>> = flow {
        emit(call({ apiService.getSuggestions(limit) }) { it.toDomain() })
    }

    private suspend fun loadAccount(): Either<Failure, PracticeAccount> {
        val userId = preferences.userId.first()
        val result = call({ apiService.getAccount() }) { it.account.toDomain() }
        if (result is Either.Right) loadedAccount.value = ForUser(userId, result.b)
        return result
    }

    private suspend fun write(send: suspend () -> KtorResponse<OrderResponse>): Either<Failure, PlacedOrder> {
        val userId = preferences.userId.first()
        val first = sendWrite(send)
        val result = if (first is WriteResult.Busy) sendWrite(send) else first
        return when (result) {
            is WriteResult.Done -> {
                val account = result.placed.account
                if (account != null) {
                    loadedAccount.value = ForUser(userId, account)
                } else {
                    loadAccount()
                }
                Either.Right(result.placed.copy(account = account ?: loadedAccount.value?.value))
            }
            is WriteResult.Failed -> Either.Left(result.failure)
            WriteResult.Busy -> Either.Left(PracticeFailure.Busy)
        }
    }

    private suspend fun sendWrite(send: suspend () -> KtorResponse<OrderResponse>): WriteResult = try {
        val response = send()
        val body = response.body
        val order = body?.order?.toDomain()
        when {
            response.isSuccessful && order != null ->
                WriteResult.Done(PlacedOrder(order = order, account = body.account?.toDomain()))
            response.isSuccessful -> WriteResult.Failed(Failure.DataError)
            else -> {
                val error = parseError(response.errorBody)
                val duplicate = error?.order?.toDomain()
                when {
                    error?.error == DUPLICATE_ORDER && duplicate != null ->
                        WriteResult.Done(PlacedOrder(order = duplicate, account = null))
                    error?.error == BUSY -> WriteResult.Busy
                    else -> WriteResult.Failed(error.toFailure())
                }
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        WriteResult.Failed(Failure.NetworkConnection)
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
            Either.Left(Failure.NetworkConnection)
        }

    private fun parseError(body: String?): PracticeErrorRemote? = body?.takeIf { it.isNotBlank() }?.let {
        runCatching { errorJson.decodeFromString<PracticeErrorRemote>(it) }.getOrNull()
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
        "order_not_cancellable" -> PracticeFailure.NotCancellable(order?.toDomain())
        "not_found" -> PracticeFailure.NotFound
        BUSY -> PracticeFailure.Busy
        else -> Failure.ServerError
    }

    private data class ForUser<T>(val userId: String?, val value: T)

    private sealed interface WriteResult {
        data class Done(val placed: PlacedOrder) : WriteResult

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
