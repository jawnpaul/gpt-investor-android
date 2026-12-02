package com.thejawnpaul.gptinvestor.features.breakdown.domain.repository

import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import kotlinx.coroutines.flow.Flow

interface IBreakdownRepository {

    suspend fun isOnWaitlist(): Flow<Either<Failure, Boolean>>

    suspend fun joinWaitlist(): Flow<Either<Failure, Unit>>
}
