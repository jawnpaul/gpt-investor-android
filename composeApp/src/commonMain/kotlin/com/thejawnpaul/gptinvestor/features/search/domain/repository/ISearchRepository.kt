package com.thejawnpaul.gptinvestor.features.search.domain.repository

import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.features.sections.domain.model.Section
import kotlinx.coroutines.flow.Flow

interface ISearchRepository {
    suspend fun search(query: String?): Flow<Either<Failure, List<Section>>>
    suspend fun clearHistory(): Flow<Either<Failure, Unit>>
}
