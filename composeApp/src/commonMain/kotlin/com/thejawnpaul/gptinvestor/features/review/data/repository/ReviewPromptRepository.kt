package com.thejawnpaul.gptinvestor.features.review.data.repository

import com.thejawnpaul.gptinvestor.core.api.KtorApiService
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.features.review.domain.repository.IReviewPromptRepository
import kotlin.coroutines.cancellation.CancellationException
import org.koin.core.annotation.Singleton

@Singleton(binds = [IReviewPromptRepository::class])
class ReviewPromptRepository(private val apiService: KtorApiService) : IReviewPromptRepository {

    override suspend fun getActiveMoments(): Either<Failure, Set<String>> = try {
        val response = apiService.getReviewPrompt()
        val body = response.body
        if (response.isSuccessful && body != null) {
            Either.Right(body.moments.orEmpty().toSet())
        } else {
            Either.Left(Failure.ServerError)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Either.Left(Failure.NetworkConnection)
    }

    override suspend fun markShown(): Either<Failure, Unit> = try {
        if (apiService.markReviewPromptShown().isSuccessful) Either.Right(Unit) else Either.Left(Failure.ServerError)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Either.Left(Failure.NetworkConnection)
    }
}
