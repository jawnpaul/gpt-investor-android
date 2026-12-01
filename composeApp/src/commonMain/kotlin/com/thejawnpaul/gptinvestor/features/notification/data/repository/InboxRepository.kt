package com.thejawnpaul.gptinvestor.features.notification.data.repository

import com.thejawnpaul.gptinvestor.core.api.KtorApiService
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.core.preferences.AppPreferences
import com.thejawnpaul.gptinvestor.features.notification.data.remote.toDomain
import com.thejawnpaul.gptinvestor.features.notification.domain.model.Inbox
import com.thejawnpaul.gptinvestor.features.notification.domain.model.InboxMessage
import com.thejawnpaul.gptinvestor.features.notification.domain.repository.IInboxRepository
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import org.koin.core.annotation.Singleton

@Singleton(binds = [IInboxRepository::class])
class InboxRepository(private val apiService: KtorApiService, private val preferences: AppPreferences) :
    IInboxRepository {

    private val loaded = MutableStateFlow<LoadedInbox?>(null)
    private val hiddenIds = MutableStateFlow<Set<String>>(emptySet())

    override val inbox: Flow<Inbox?> = combine(loaded, hiddenIds, preferences.userId) { inbox, hidden, userId ->
        inbox?.takeIf { it.userId == userId }?.let {
            val hiddenUnread = it.messages.count { message -> message.id in hidden && !message.isRead }
            Inbox(
                messages = it.messages.filterNot { message -> message.id in hidden },
                unreadCount = (it.unreadCount - hiddenUnread).coerceAtLeast(0),
                hasMore = it.hasMore
            )
        }
    }

    override suspend fun refresh(): Flow<Either<Failure, Unit>> = flow { emit(loadPage(1)) }

    override suspend fun loadMore(): Flow<Either<Failure, Unit>> = flow {
        val current = loaded.value
        emit(if (current == null || !current.hasMore) Either.Right(Unit) else loadPage(current.page + 1))
    }

    override suspend fun markRead(id: String): Flow<Either<Failure, Unit>> = flow {
        val message = loaded.value?.messages?.firstOrNull { it.id == id }
        if (message == null || message.isRead) {
            emit(Either.Right(Unit))
            return@flow
        }
        loaded.update { inbox ->
            inbox?.copy(
                messages = inbox.messages.map { if (it.id == id) it.copy(isRead = true) else it },
                unreadCount = (inbox.unreadCount - 1).coerceAtLeast(0)
            )
        }
        emit(call { apiService.markInboxMessageRead(id).isSuccessful })
    }

    override suspend fun markAllRead(): Flow<Either<Failure, Unit>> = flow {
        loaded.update { inbox ->
            inbox?.copy(messages = inbox.messages.map { it.copy(isRead = true) }, unreadCount = 0)
        }
        emit(call { apiService.markAllInboxMessagesRead().isSuccessful })
    }

    override suspend fun delete(id: String): Flow<Either<Failure, Unit>> = flow {
        val result = call {
            val response = apiService.deleteInboxMessage(id)
            response.isSuccessful || response.code == NOT_FOUND
        }
        if (result is Either.Right) {
            loaded.update { inbox ->
                val message = inbox?.messages?.firstOrNull { it.id == id } ?: return@update inbox
                inbox.copy(
                    messages = inbox.messages - message,
                    unreadCount = if (message.isRead) inbox.unreadCount else (inbox.unreadCount - 1).coerceAtLeast(0)
                )
            }
        }
        unhide(id)
        emit(result)
    }

    override fun hide(id: String) {
        hiddenIds.update { it + id }
    }

    override fun unhide(id: String) {
        hiddenIds.update { it - id }
    }

    private suspend fun loadPage(page: Int): Either<Failure, Unit> = try {
        val userId = preferences.userId.first()
        val response = apiService.getInbox(page = page, pageSize = PAGE_SIZE)
        val body = response.body
        if (response.isSuccessful && body != null) {
            val items = body.items.map { it.toDomain() }
            loaded.update { current ->
                val earlier = if (page == 1 ||
                    current == null ||
                    current.userId != userId
                ) {
                    emptyList()
                } else {
                    current.messages
                }
                LoadedInbox(
                    userId = userId,
                    messages = (earlier + items).distinctBy { it.id },
                    unreadCount = body.unreadCount,
                    page = page,
                    hasMore = items.size >= PAGE_SIZE
                )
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

    private suspend fun call(request: suspend () -> Boolean): Either<Failure, Unit> = try {
        if (request()) Either.Right(Unit) else Either.Left(Failure.ServerError)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Either.Left(Failure.NetworkConnection)
    }

    private data class LoadedInbox(
        val userId: String?,
        val messages: List<InboxMessage>,
        val unreadCount: Int,
        val page: Int,
        val hasMore: Boolean
    )

    private companion object {
        const val PAGE_SIZE = 50
        const val NOT_FOUND = 404
    }
}
