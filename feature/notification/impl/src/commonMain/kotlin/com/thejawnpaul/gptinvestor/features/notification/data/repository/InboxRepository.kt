package com.thejawnpaul.gptinvestor.features.notification.data.repository

import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.core.preferences.AppPreferences
import com.thejawnpaul.gptinvestor.features.notification.data.remote.NotificationApiService
import com.thejawnpaul.gptinvestor.features.notification.data.remote.toDomain
import com.thejawnpaul.gptinvestor.features.notification.domain.model.Inbox
import com.thejawnpaul.gptinvestor.features.notification.domain.model.InboxMessage
import com.thejawnpaul.gptinvestor.features.notification.domain.repository.IInboxRepository
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import org.koin.core.annotation.Singleton

@Singleton(binds = [IInboxRepository::class])
internal class InboxRepository(
    private val apiService: NotificationApiService,
    private val preferences: AppPreferences
) : IInboxRepository {

    private val loaded = MutableStateFlow<LoadedInbox?>(null)
    private val hiddenIds = MutableStateFlow<Set<String>>(emptySet())

    override val inbox: Flow<Inbox?> = combine(loaded, hiddenIds, preferences.userId) { inbox, hidden, userId ->
        inbox?.takeIf { it.userId == userId }?.let {
            val messages = it.messages.map { message ->
                if (!message.isRead && it.isReadLocally(message)) message.copy(isRead = true) else message
            }
            val readLocally = it.messages.count { message -> !message.isRead && it.isReadLocally(message) }
            val hiddenUnread = messages.count { message -> message.id in hidden && !message.isRead }
            val unreadCount = if (it.allReadAt != null) {
                messages.count { message -> !message.isRead }
            } else {
                it.unreadCount - readLocally
            }
            Inbox(
                messages = messages.filterNot { message -> message.id in hidden },
                unreadCount = (unreadCount - hiddenUnread).coerceAtLeast(0),
                hasMore = it.hasMore
            )
        }
    }

    private val _deleteFailures = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    override val deleteFailures: Flow<Unit> = _deleteFailures.asSharedFlow()

    override suspend fun refresh(): Flow<Either<Failure, Unit>> = flow { emit(loadPage(page = 1, isLoadMore = false)) }

    override suspend fun loadMore(): Flow<Either<Failure, Unit>> = flow {
        val current = loaded.value
        if (current == null || !current.hasMore) {
            emit(Either.Right(Unit))
        } else {
            emit(loadPage(page = current.messages.size / PAGE_SIZE + 1, isLoadMore = true))
        }
    }

    override suspend fun markRead(id: String): Flow<Either<Failure, Unit>> = flow {
        val current = loaded.value
        val message = current?.messages?.firstOrNull { it.id == id }
        if (message == null || message.isRead || current.isReadLocally(message)) {
            emit(Either.Right(Unit))
            return@flow
        }
        loaded.update { inbox -> inbox?.copy(readIds = inbox.readIds + id) }
        emit(sendMarkRead(id))
    }

    override suspend fun markAllRead(): Flow<Either<Failure, Unit>> = flow {
        loaded.update { inbox -> inbox?.copy(allReadAt = inbox.messages.mapNotNull { it.createdAt }.maxOrNull()) }
        emit(sendMarkAllRead())
    }

    override suspend fun delete(id: String): Flow<Either<Failure, Unit>> = flow {
        val result = sendDelete(id)
        if (result is Either.Right) {
            loaded.update { inbox ->
                val message = inbox?.messages?.firstOrNull { it.id == id } ?: return@update inbox
                inbox.copy(
                    messages = inbox.messages - message,
                    unreadCount = if (message.isRead || inbox.isReadLocally(message)) {
                        inbox.unreadCount
                    } else {
                        (inbox.unreadCount - 1).coerceAtLeast(0)
                    }
                )
            }
        }
        unhide(id)
        if (result is Either.Left) _deleteFailures.tryEmit(Unit)
        emit(result)
    }

    override fun hide(id: String) {
        hiddenIds.update { it + id }
    }

    override fun unhide(id: String) {
        hiddenIds.update { it - id }
    }

    private suspend fun loadPage(page: Int, isLoadMore: Boolean): Either<Failure, Unit> = try {
        if (preferences.isGuestLoggedIn.first() == true) return Either.Right(Unit)
        val userId = preferences.userId.first()
        val response = apiService.getInbox(page = page, pageSize = PAGE_SIZE)
        val body = response.body
        if (response.isSuccessful && body != null) {
            val items = body.items.map { it.toDomain() }
            val isFullPage = items.size >= PAGE_SIZE
            loaded.update { current ->
                when {
                    current == null || current.userId != userId -> if (isLoadMore) {
                        current
                    } else {
                        LoadedInbox(userId, items, body.unreadCount, hasMore = isFullPage)
                    }
                    else -> current.copy(
                        messages = (items + current.messages).distinctBy { it.id }
                            .sortedByDescending { it.createdAt },
                        unreadCount = body.unreadCount,
                        hasMore = if (isLoadMore || current.messages.size <= PAGE_SIZE) isFullPage else current.hasMore
                    )
                }
            }
            Either.Right(Unit)
        } else {
            Either.Left(Failure.ServerError)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Either.Left(Failure.NetworkConnection)
    }

    private suspend fun sendMarkRead(id: String): Either<Failure, Unit> = try {
        if (apiService.markInboxMessageRead(id).isSuccessful) Either.Right(Unit) else Either.Left(Failure.ServerError)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Either.Left(Failure.NetworkConnection)
    }

    private suspend fun sendMarkAllRead(): Either<Failure, Unit> = try {
        if (apiService.markAllInboxMessagesRead().isSuccessful) Either.Right(Unit) else Either.Left(Failure.ServerError)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Either.Left(Failure.NetworkConnection)
    }

    private suspend fun sendDelete(id: String): Either<Failure, Unit> = try {
        val response = apiService.deleteInboxMessage(id)
        if (response.isSuccessful ||
            response.code == NOT_FOUND
        ) {
            Either.Right(Unit)
        } else {
            Either.Left(Failure.ServerError)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Either.Left(Failure.NetworkConnection)
    }

    private data class LoadedInbox(
        val userId: String?,
        val messages: List<InboxMessage>,
        val unreadCount: Int,
        val hasMore: Boolean,
        val readIds: Set<String> = emptySet(),
        val allReadAt: Instant? = null
    ) {
        fun isReadLocally(message: InboxMessage): Boolean = message.id in readIds ||
            (allReadAt != null && message.createdAt?.let { it <= allReadAt } == true)
    }

    private companion object {
        const val PAGE_SIZE = 50
        const val NOT_FOUND = 404
    }
}
