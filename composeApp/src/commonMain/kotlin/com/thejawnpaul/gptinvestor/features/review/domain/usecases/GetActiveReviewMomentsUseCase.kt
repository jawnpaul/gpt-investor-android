package com.thejawnpaul.gptinvestor.features.review.domain.usecases

import com.thejawnpaul.gptinvestor.core.baseusecase.BaseUseCase
import com.thejawnpaul.gptinvestor.core.di.IoDispatcher
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.features.review.domain.repository.IReviewPromptRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

@Factory
class GetActiveReviewMomentsUseCase(
    @Provided @param:IoDispatcher private val dispatcher: CoroutineDispatcher,
    @Provided coroutineScope: CoroutineScope,
    private val repository: IReviewPromptRepository
) : BaseUseCase<GetActiveReviewMomentsUseCase.None, Set<String>>(coroutineScope, dispatcher) {

    class None

    override suspend fun run(params: None): Flow<Either<Failure, Set<String>>> = flow {
        emit(repository.getActiveMoments())
    }
}
