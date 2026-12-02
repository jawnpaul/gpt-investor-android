package com.thejawnpaul.gptinvestor.features.breakdown.data.repository

import com.thejawnpaul.gptinvestor.core.api.KtorApiService
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.core.preferences.AppPreferences
import com.thejawnpaul.gptinvestor.features.breakdown.data.remote.BreakdownJoinRequest
import com.thejawnpaul.gptinvestor.features.breakdown.domain.repository.IBreakdownRepository
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import org.koin.core.annotation.Singleton

@Singleton(binds = [IBreakdownRepository::class])
class BreakdownRepository(private val apiService: KtorApiService, private val preferences: AppPreferences) :
    IBreakdownRepository {

    override suspend fun isOnWaitlist(): Flow<Either<Failure, Boolean>> = flow { emit(fetchWaitlistStatus()) }

    override suspend fun joinWaitlist(): Flow<Either<Failure, Unit>> = flow { emit(addToWaitlist()) }

    private suspend fun fetchWaitlistStatus(): Either<Failure, Boolean> = try {
        val response = apiService.getBreakdownStatus()
        val body = response.body
        if (response.isSuccessful && body != null) {
            Either.Right(body.joined)
        } else {
            Either.Left(Failure.ServerError)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Either.Left(Failure.NetworkConnection)
    }

    private suspend fun addToWaitlist(): Either<Failure, Unit> = try {
        val userId = preferences.userId.first()
        when {
            userId.isNullOrBlank() -> Either.Left(Failure.ServerError)
            apiService.joinBreakdown(BreakdownJoinRequest(userId = userId)).isSuccessful -> Either.Right(Unit)
            else -> Either.Left(Failure.ServerError)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Either.Left(Failure.NetworkConnection)
    }
}
