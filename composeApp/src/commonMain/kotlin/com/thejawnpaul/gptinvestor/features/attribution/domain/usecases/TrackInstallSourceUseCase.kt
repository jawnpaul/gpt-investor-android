package com.thejawnpaul.gptinvestor.features.attribution.domain.usecases

import com.thejawnpaul.gptinvestor.core.baseusecase.BaseUseCase
import com.thejawnpaul.gptinvestor.core.di.IoDispatcher
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.features.attribution.domain.repository.IInstallSourceRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

@Factory
class TrackInstallSourceUseCase(
    @Provided @param:IoDispatcher private val dispatcher: CoroutineDispatcher,
    @Provided coroutineScope: CoroutineScope,
    private val repository: IInstallSourceRepository
) : BaseUseCase<Unit, Unit>(
    coroutineScope,
    dispatcher
) {

    override suspend fun run(params: Unit): Flow<Either<Failure, Unit>> = repository.trackInstallSource()
}
