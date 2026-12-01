package com.thejawnpaul.gptinvestor.features.notification.data

import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.core.api.KtorApiService
import com.thejawnpaul.gptinvestor.core.api.KtorResponse
import com.thejawnpaul.gptinvestor.core.preferences.AppPreferences
import com.thejawnpaul.gptinvestor.features.notification.data.remote.InboxAckResponse
import com.thejawnpaul.gptinvestor.features.notification.data.remote.InboxMessageRemote
import com.thejawnpaul.gptinvestor.features.notification.data.remote.InboxReadAllResponse
import com.thejawnpaul.gptinvestor.features.notification.data.remote.InboxResponse
import com.thejawnpaul.gptinvestor.features.notification.data.repository.InboxRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Test

class InboxRepositoryTest {
    private val api = mockk<KtorApiService>()
    private val preferences = mockk<AppPreferences> {
        every { userId } returns flowOf("user-1")
        every { isGuestLoggedIn } returns flowOf(false)
    }
    private val repository = InboxRepository(api, preferences)

    private fun message(id: Int, isRead: Boolean = false) = InboxMessageRemote(
        id = "m$id",
        title = "t",
        body = "b",
        createdAt = "2026-11-${(30 - id % 29).toString().padStart(2, '0')}T09:00:00+00:00",
        isRead = isRead
    )

    private fun page(ids: IntRange, unread: Int, isRead: Boolean = false) = KtorResponse(
        isSuccessful = true,
        body = InboxResponse(unreadCount = unread, items = ids.map { message(it, isRead) }),
        errorBody = null,
        code = 200
    )

    private suspend fun ids() = repository.inbox.first()?.messages?.map { it.id }

    @Test
    fun `should keep a message read when a reload returns it unread`() = runTest {
        coEvery { api.getInbox(1, 50) } returns page(1..3, unread = 3)
        coEvery { api.markInboxMessageRead("m1") } returns KtorResponse(true, InboxAckResponse(), null, 200)
        repository.refresh().first()

        repository.markRead("m1").first()
        repository.refresh().first()

        val inbox = repository.inbox.first()!!
        assertThat(inbox.messages.first { it.id == "m1" }.isRead).isTrue()
        assertThat(inbox.unreadCount).isEqualTo(2)
    }

    @Test
    fun `should keep everything read after mark all read when a reload returns them unread`() = runTest {
        coEvery { api.getInbox(1, 50) } returns page(1..3, unread = 3)
        coEvery { api.markAllInboxMessagesRead() } returns KtorResponse(true, InboxReadAllResponse(3), null, 200)
        repository.refresh().first()

        repository.markAllRead().first()
        repository.refresh().first()

        val inbox = repository.inbox.first()!!
        assertThat(inbox.messages.all { it.isRead }).isTrue()
        assertThat(inbox.unreadCount).isEqualTo(0)
    }

    @Test
    fun `should keep older pages when the first page reloads`() = runTest {
        coEvery { api.getInbox(1, 50) } returns page(1..50, unread = 0, isRead = true)
        coEvery { api.getInbox(2, 50) } returns page(51..60, unread = 0, isRead = true)
        repository.refresh().first()
        repository.loadMore().first()

        repository.refresh().first()

        assertThat(ids()).hasSize(60)
    }

    @Test
    fun `should not call the inbox for guests`() = runTest {
        every { preferences.isGuestLoggedIn } returns flowOf(true)

        repository.refresh().first()

        coVerify(exactly = 0) { api.getInbox(any(), any()) }
    }
}
