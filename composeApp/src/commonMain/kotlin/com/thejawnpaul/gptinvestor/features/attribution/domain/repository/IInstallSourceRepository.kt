package com.thejawnpaul.gptinvestor.features.attribution.domain.repository

import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import kotlinx.coroutines.flow.Flow

interface IInstallSourceRepository {

    suspend fun trackInstallSource(): Flow<Either<Failure, Unit>>
}
