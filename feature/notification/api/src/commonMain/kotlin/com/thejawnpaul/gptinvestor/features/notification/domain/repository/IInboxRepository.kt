package com.thejawnpaul.gptinvestor.features.notification.domain.repository

import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.features.notification.domain.model.Inbox
import kotlinx.coroutines.flow.Flow

interface IInboxRepository {

    val inbox: Flow<Inbox?>

    val deleteFailures: Flow<Unit>

    suspend fun refresh(): Flow<Either<Failure, Unit>>

    suspend fun loadMore(): Flow<Either<Failure, Unit>>

    suspend fun markRead(id: String): Flow<Either<Failure, Unit>>

    suspend fun markAllRead(): Flow<Either<Failure, Unit>>

    suspend fun delete(id: String): Flow<Either<Failure, Unit>>

    fun hide(id: String)

    fun unhide(id: String)
}
