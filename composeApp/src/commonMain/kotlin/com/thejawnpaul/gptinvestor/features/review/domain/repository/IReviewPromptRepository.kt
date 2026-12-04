package com.thejawnpaul.gptinvestor.features.review.domain.repository

import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure

interface IReviewPromptRepository {

    suspend fun getActiveMoments(): Either<Failure, Set<String>>

    suspend fun markShown(): Either<Failure, Unit>
}
