package com.thejawnpaul.gptinvestor.features.practice.domain

import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeMarket
import kotlinx.coroutines.flow.Flow

interface PracticeAvailability {

    val markets: Flow<List<PracticeMarket>>

    suspend fun refreshMarkets(): Flow<Either<Failure, List<PracticeMarket>>>
}
