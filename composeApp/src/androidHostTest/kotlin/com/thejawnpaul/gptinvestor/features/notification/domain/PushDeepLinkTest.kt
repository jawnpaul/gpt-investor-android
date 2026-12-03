package com.thejawnpaul.gptinvestor.features.notification.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class PushDeepLinkTest {
    @Test
    fun `should open the inbox message when the push carries one`() {
        assertThat(pushDeepLink(inboxMessageId = "abc", deepLink = "app://gpt-investor/discover"))
            .isEqualTo("app://gpt-investor/inbox_message_screen/abc")
    }

    @Test
    fun `should follow the deep link otherwise`() {
        assertThat(pushDeepLink(inboxMessageId = null, deepLink = "app://gpt-investor/discover"))
            .isEqualTo("app://gpt-investor/discover")
    }

    @Test
    fun `should treat missing or empty links as no link`() {
        assertThat(pushDeepLink(inboxMessageId = null, deepLink = "")).isNull()
        assertThat(pushDeepLink(inboxMessageId = "", deepLink = null)).isNull()
    }
}
