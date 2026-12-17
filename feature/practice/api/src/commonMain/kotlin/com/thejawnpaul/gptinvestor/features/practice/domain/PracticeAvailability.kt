package com.thejawnpaul.gptinvestor.features.practice.domain

import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeAccess
import kotlinx.coroutines.flow.Flow

interface PracticeAvailability {

    val access: Flow<PracticeAccess>

    suspend fun refreshAccess(): Flow<Either<Failure, PracticeAccess>>
}
