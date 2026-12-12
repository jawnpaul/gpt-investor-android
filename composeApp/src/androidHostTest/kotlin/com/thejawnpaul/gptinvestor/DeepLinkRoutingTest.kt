package com.thejawnpaul.gptinvestor

import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.core.navigation.Screen
import com.thejawnpaul.gptinvestor.features.guest.presentation.GuestScreen
import com.thejawnpaul.gptinvestor.features.notification.NotificationRoutes
import org.junit.Test

class DeepLinkRoutingTest {

    @Test
    fun `price alert link opens company detail for the ticker`() {
        val route = getNavigationRouteFromDeepLink("app://gpt-investor/company_detail_screen/AAPL", isGuest = false)

        assertThat(route).isEqualTo(Screen.CompanyDetailScreen.createRoute("AAPL"))
    }

    @Test
    fun `price alert link opens guest company detail for guests`() {
        val route = getNavigationRouteFromDeepLink("app://gpt-investor/company_detail_screen/AAPL", isGuest = true)

        assertThat(route).isEqualTo(GuestScreen.GuestCompanyDetail.createRoute("AAPL"))
    }

    @Test
    fun `company link without a ticker falls back to home`() {
        val route = getNavigationRouteFromDeepLink("app://gpt-investor/company_detail_screen/", isGuest = false)

        assertThat(route).isEqualTo(Screen.HomeTabScreen.route)
    }

    @Test
    fun `digest link opens digest detail`() {
        val route = getNavigationRouteFromDeepLink("digest_detail_screen", isGuest = false)

        assertThat(route).isEqualTo(Screen.DigestDetailScreen.route)
    }

    @Test
    fun `digest link sends guests home`() {
        val route = getNavigationRouteFromDeepLink("digest_detail_screen", isGuest = true)

        assertThat(route).isEqualTo(GuestScreen.GuestHomeTab.route)
    }

    @Test
    fun `tidbit link still opens tidbit detail`() {
        val route = getNavigationRouteFromDeepLink("app://gpt-investor/tidbit_detail_screen/42", isGuest = false)

        assertThat(route).isEqualTo(Screen.TidbitDetailScreen.createRoute(tidbitId = "42"))
    }

    @Test
    fun `inbox push opens its message`() {
        val route = getNavigationRouteFromDeepLink("app://gpt-investor/inbox_message_screen/abc123", isGuest = false)

        assertThat(route).isEqualTo(NotificationRoutes.inboxMessage("abc123"))
    }

    @Test
    fun `inbox link without an id opens the inbox`() {
        val route = getNavigationRouteFromDeepLink("app://gpt-investor/inbox_message_screen/", isGuest = false)

        assertThat(route).isEqualTo(NotificationRoutes.INBOX)
    }

    @Test
    fun `inbox links send guests home`() {
        assertThat(getNavigationRouteFromDeepLink("app://gpt-investor/inbox_message_screen/abc123", isGuest = true))
            .isEqualTo(GuestScreen.GuestHomeTab.route)
        assertThat(getNavigationRouteFromDeepLink("app://gpt-investor/inbox_screen", isGuest = true))
            .isEqualTo(GuestScreen.GuestHomeTab.route)
    }

    @Test
    fun `shared brief link opens company detail`() {
        assertThat(getNavigationRouteFromDeepLink("https://gptinvestorapp.com/brief/AAPL", isGuest = false))
            .isEqualTo(Screen.CompanyDetailScreen.createRoute("AAPL"))
        assertThat(
            getNavigationRouteFromDeepLink("https://www.gptinvestorapp.com/brief/AAPL?utm_source=x", isGuest = true)
        )
            .isEqualTo(GuestScreen.GuestCompanyDetail.createRoute("AAPL"))
    }

    @Test
    fun `shared news link opens the story with its id decoded`() {
        assertThat(getNavigationRouteFromDeepLink("https://gptinvestorapp.com/news/abc%20123", isGuest = false))
            .isEqualTo(Screen.StoryScreen.createRoute("abc 123"))
        assertThat(getNavigationRouteFromDeepLink("https://gptinvestorapp.com/news/abc/", isGuest = true))
            .isEqualTo(GuestScreen.GuestStory.createRoute("abc"))
    }

    @Test
    fun `shared tidbit link opens tidbit detail for members and guests`() {
        assertThat(getNavigationRouteFromDeepLink("https://gptinvestorapp.com/tidbit/42", isGuest = false))
            .isEqualTo(Screen.TidbitDetailScreen.createRoute("42"))
        assertThat(getNavigationRouteFromDeepLink("https://gptinvestorapp.com/tidbit/42", isGuest = true))
            .isEqualTo(GuestScreen.GuestTidbitDetail.createRoute("42"))
    }

    @Test
    fun `only brief, tidbit and news pages on our site map to the app`() {
        assertThat(appLinkFromWebLink("https://gptinvestorapp.com/single-pick/7")).isNull()
        assertThat(appLinkFromWebLink("https://gptinvestorapp.com/privacy")).isNull()
        assertThat(appLinkFromWebLink("https://example.com/brief/AAPL")).isNull()
        assertThat(appLinkFromWebLink("http://gptinvestorapp.com/brief/AAPL")).isNull()
        assertThat(getNavigationRouteFromDeepLink("https://gptinvestorapp.com/single-pick/7", isGuest = false))
            .isEqualTo(Screen.HomeTabScreen.route)
    }

    @Test
    fun `malformed or unknown site links fall back to home`() {
        assertThat(getNavigationRouteFromDeepLink("https://gptinvestorapp.com/news/50%off", isGuest = false))
            .isEqualTo(Screen.HomeTabScreen.route)
        assertThat(getNavigationRouteFromDeepLink("https://gptinvestorapp.com/news/markets/discover", isGuest = false))
            .isEqualTo(Screen.HomeTabScreen.route)
        assertThat(getNavigationRouteFromDeepLink("https://gptinvestorapp.com/brief/AAPL/x", isGuest = true))
            .isEqualTo(GuestScreen.GuestHomeTab.route)
    }

    @Test
    fun `news feed link opens the full feed`() {
        assertThat(getNavigationRouteFromDeepLink("app://gpt-investor/news_feed_screen", isGuest = false))
            .isEqualTo(Screen.NewsFeedScreen.createRoute(isGuest = false))
        assertThat(getNavigationRouteFromDeepLink("app://gpt-investor/news_feed_screen", isGuest = true))
            .isEqualTo(Screen.NewsFeedScreen.createRoute(isGuest = true))
    }
}
