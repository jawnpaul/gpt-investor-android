package com.thejawnpaul.gptinvestor.core.navigation

import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.core.session.UserCapabilities
import com.thejawnpaul.gptinvestor.features.notification.NotificationRoutes
import org.junit.Test

class DeepLinkRoutingTest {

    private val noAccount = UserCapabilities(canOpenDigest = false, canUseNotifications = false)

    private fun route(link: String, capabilities: UserCapabilities = UserCapabilities()) =
        getNavigationRouteFromDeepLink(link, capabilities)

    @Test
    fun `price alert link opens company detail for the ticker`() {
        assertThat(route("app://gpt-investor/company_detail_screen/AAPL"))
            .isEqualTo(Screen.CompanyDetailScreen.createRoute("AAPL"))
    }

    @Test
    fun `company link opens the same company detail without an account`() {
        assertThat(route("app://gpt-investor/company_detail_screen/AAPL", noAccount))
            .isEqualTo(Screen.CompanyDetailScreen.createRoute("AAPL"))
    }

    @Test
    fun `check-in link opens the check-in for the ticker`() {
        assertThat(route("app://gpt-investor/company_detail_screen/BRK.B/check_in"))
            .isEqualTo("practice_check_in/BRK.B?source=link")
    }

    @Test
    fun `company link without a ticker falls back to home`() {
        assertThat(route("app://gpt-investor/company_detail_screen/")).isEqualTo(Screen.HomeTabScreen.route)
    }

    @Test
    fun `digest link opens digest detail`() {
        assertThat(route("digest_detail_screen")).isEqualTo(Screen.DigestDetailScreen.route)
    }

    @Test
    fun `digest link goes home when the session cannot open the digest`() {
        assertThat(route("digest_detail_screen", noAccount)).isEqualTo(Screen.HomeTabScreen.route)
    }

    @Test
    fun `old tidbit link opens the news feed`() {
        assertThat(route("app://gpt-investor/tidbit_detail_screen/42")).isEqualTo(Screen.NewsFeedScreen.createRoute())
    }

    @Test
    fun `inbox push opens its message`() {
        assertThat(route("app://gpt-investor/inbox_message_screen/abc123"))
            .isEqualTo(NotificationRoutes.inboxMessage("abc123"))
    }

    @Test
    fun `inbox link without an id opens the inbox`() {
        assertThat(route("app://gpt-investor/inbox_message_screen/")).isEqualTo(NotificationRoutes.INBOX)
    }

    @Test
    fun `inbox links go home when the session has no notifications`() {
        assertThat(route("app://gpt-investor/inbox_message_screen/abc123", noAccount))
            .isEqualTo(Screen.HomeTabScreen.route)
        assertThat(route("app://gpt-investor/inbox_screen", noAccount)).isEqualTo(Screen.HomeTabScreen.route)
    }

    @Test
    fun `shared brief link opens the brief by its id`() {
        assertThat(route("https://gptinvestorapp.com/brief/6b2c14ebc3c649dafedb06d3"))
            .isEqualTo(Screen.SharedBriefScreen.createRoute("6b2c14ebc3c649dafedb06d3"))
        assertThat(route("https://www.gptinvestorapp.com/brief/6b2c14ebc3c649dafedb06d3?utm_source=x", noAccount))
            .isEqualTo(Screen.SharedBriefScreen.createRoute("6b2c14ebc3c649dafedb06d3"))
    }

    @Test
    fun `shared news link opens the story with its id decoded`() {
        assertThat(route("https://gptinvestorapp.com/news/abc%20123"))
            .isEqualTo(Screen.StoryScreen.createRoute("abc 123"))
        assertThat(route("https://gptinvestorapp.com/news/abc/")).isEqualTo(Screen.StoryScreen.createRoute("abc"))
    }

    @Test
    fun `old shared tidbit link opens the news feed`() {
        assertThat(route("https://gptinvestorapp.com/tidbit/42")).isEqualTo(Screen.NewsFeedScreen.createRoute())
    }

    @Test
    fun `only brief, tidbit and news pages on our site map to the app`() {
        assertThat(appLinkFromWebLink("https://gptinvestorapp.com/single-pick/7")).isNull()
        assertThat(appLinkFromWebLink("https://gptinvestorapp.com/privacy")).isNull()
        assertThat(appLinkFromWebLink("https://example.com/brief/AAPL")).isNull()
        assertThat(appLinkFromWebLink("http://gptinvestorapp.com/brief/AAPL")).isNull()
        assertThat(route("https://gptinvestorapp.com/single-pick/7")).isEqualTo(Screen.HomeTabScreen.route)
    }

    @Test
    fun `malformed or unknown site links fall back to home`() {
        assertThat(route("https://gptinvestorapp.com/news/50%off")).isEqualTo(Screen.HomeTabScreen.route)
        assertThat(route("https://gptinvestorapp.com/news/markets/discover")).isEqualTo(Screen.HomeTabScreen.route)
        assertThat(route("https://gptinvestorapp.com/brief/AAPL/x")).isEqualTo(Screen.HomeTabScreen.route)
    }

    @Test
    fun `news feed link opens the full feed`() {
        assertThat(route("app://gpt-investor/news_feed_screen")).isEqualTo(Screen.NewsFeedScreen.createRoute())
        assertThat(Screen.NewsFeedScreen.createRoute()).isEqualTo("news_feed_screen")
    }
}
