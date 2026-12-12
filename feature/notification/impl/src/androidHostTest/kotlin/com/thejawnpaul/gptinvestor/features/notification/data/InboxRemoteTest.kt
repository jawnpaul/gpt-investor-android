package com.thejawnpaul.gptinvestor.features.notification.data

import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.features.notification.data.remote.InboxMessageRemote
import com.thejawnpaul.gptinvestor.features.notification.data.remote.toDomain
import com.thejawnpaul.gptinvestor.features.notification.domain.model.InboxKind
import kotlin.time.Instant
import org.junit.Test

class InboxRemoteTest {
    private fun remote(
        category: String = "message",
        deepLink: String? = null,
        actionLabel: String? = null,
        imageUrl: String? = null,
        createdAt: String? = "2026-12-01T09:30:00.123456+00:00"
    ) = InboxMessageRemote(
        id = "1",
        title = "t",
        body = "b",
        category = category,
        imageUrl = imageUrl,
        deepLink = deepLink,
        actionLabel = actionLabel,
        createdAt = createdAt
    )

    @Test
    fun `should parse created_at with microseconds and an offset`() {
        assertThat(remote().toDomain().createdAt).isEqualTo(Instant.parse("2026-12-01T09:30:00.123456Z"))
    }

    @Test
    fun `should keep a message whose created_at cannot be parsed`() {
        assertThat(remote(createdAt = "yesterday").toDomain().createdAt).isNull()
    }

    @Test
    fun `should treat an empty deep link as no link and drop its action label`() {
        val message = remote(deepLink = "", actionLabel = "See more").toDomain()

        assertThat(message.deepLink).isNull()
        assertThat(message.actionLabel).isNull()
    }

    @Test
    fun `should keep only https images`() {
        assertThat(remote(imageUrl = "http://x.com/a.png").toDomain().imageUrl).isNull()
        assertThat(remote(imageUrl = "https://x.com/a.png").toDomain().imageUrl).isEqualTo("https://x.com/a.png")
    }

    @Test
    fun `should map unknown categories to message`() {
        assertThat(remote(category = "update").toDomain().kind).isEqualTo(InboxKind.Update)
        assertThat(remote(category = "promo").toDomain().kind).isEqualTo(InboxKind.Message)
    }
}
