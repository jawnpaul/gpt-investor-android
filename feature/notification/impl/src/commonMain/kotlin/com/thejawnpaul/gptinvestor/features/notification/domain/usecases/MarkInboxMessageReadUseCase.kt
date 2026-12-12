package com.thejawnpaul.gptinvestor.features.notification.domain.usecases

import com.thejawnpaul.gptinvestor.core.baseusecase.BaseUseCase
import com.thejawnpaul.gptinvestor.core.di.IoDispatcher
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.features.notification.domain.repository.IInboxRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

@Factory
internal class MarkInboxMessageReadUseCase(
    @Provided @param:IoDispatcher private val dispatcher: CoroutineDispatcher,
    @Provided coroutineScope: CoroutineScope,
    private val repository: IInboxRepository
) : BaseUseCase<String, Unit>(
    coroutineScope,
    dispatcher
) {

    override suspend fun run(params: String): Flow<Either<Failure, Unit>> = repository.markRead(params)
}
