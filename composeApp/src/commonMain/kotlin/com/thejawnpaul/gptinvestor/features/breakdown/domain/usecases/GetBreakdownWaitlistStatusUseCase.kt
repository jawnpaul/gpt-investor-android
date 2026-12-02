package com.thejawnpaul.gptinvestor.features.breakdown.domain.usecases

import com.thejawnpaul.gptinvestor.core.baseusecase.BaseUseCase
import com.thejawnpaul.gptinvestor.core.di.IoDispatcher
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.features.breakdown.domain.repository.IBreakdownRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

@Factory
class GetBreakdownWaitlistStatusUseCase(
    @Provided @param:IoDispatcher private val dispatcher: CoroutineDispatcher,
    @Provided coroutineScope: CoroutineScope,
    private val repository: IBreakdownRepository
) : BaseUseCase<Unit, Boolean>(
    coroutineScope,
    dispatcher
) {

    override suspend fun run(params: Unit): Flow<Either<Failure, Boolean>> = repository.isOnWaitlist()
}
