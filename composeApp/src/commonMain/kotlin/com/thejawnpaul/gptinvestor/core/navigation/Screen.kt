package com.thejawnpaul.gptinvestor.core.navigation

import com.thejawnpaul.gptinvestor.features.news.presentation.NewsFilter
import io.ktor.http.encodeURLParameter

sealed class Screen(val route: String, val isTopLevel: Boolean) {
    data object HomeScreen : Screen("home_screen", false)
    data object CompanyDetailScreen : Screen("company_detail_screen/{ticker}?ask={ask}", false) {
        fun createRoute(ticker: String, ask: String? = null) = if (ask.isNullOrBlank()) {
            "company_detail_screen/$ticker"
        } else {
            "company_detail_screen/$ticker?ask=${ask.encodeURLParameter()}"
        }
    }

    data object WebViewScreen : Screen("web_view_screen/{url}", false) {
        fun createRoute(url: String): String = "web_view_screen/$url"
    }

    data object HistoryDetailScreen : Screen("history_detail_screen/{conversationId}", false) {
        fun createRoute(conversationId: Long) = "history_detail_screen/$conversationId"
    }

    data object TopPickDetailScreen : Screen("top_pick_detail_screen/{topPickId}", false) {
        fun createRoute(topPickId: String) = "top_pick_detail_screen/$topPickId"
    }

    data object AllTopPicksScreen : Screen("all_top_picks_screen", false)

    data object StoryScreen : Screen("story_screen/{storyId}", false) {
        fun createRoute(storyId: String) = "story_screen/${storyId.encodeURLParameter()}"
    }

    data object ExplainerScreen : Screen("explainer_screen/{storyId}", false) {
        fun createRoute(storyId: String) = "explainer_screen/${storyId.encodeURLParameter()}"
    }

    data object SavedTopPicksScreen : Screen("saved_top_picks", false)

    data object SettingsScreen : Screen("settings_screen", false)

    data object AuthenticationScreen : Screen("authentication_screen", false)

    data object ConversationScreen :
        Screen("conversation_screen?chatInput={chatInput}&title={title}&ticker={ticker}&storyId={storyId}", false) {

        fun createRoute(
            chatInput: String,
            title: String? = null,
            ticker: String? = null,
            storyId: String? = null
        ): String {
            val params = mutableListOf<String>()

            if (chatInput.isNotEmpty()) {
                params.add(
                    "chatInput=${chatInput.encodeURLParameter()}"
                )
            }

            if (title != null) {
                params.add("title=${title.encodeURLParameter()}")
            }

            ticker?.let { params.add("ticker=${it.encodeURLParameter()}") }
            storyId?.let { params.add("storyId=${it.encodeURLParameter()}") }

            return if (params.isEmpty()) {
                "conversation_screen"
            } else {
                "conversation_screen?${params.joinToString("&")}"
            }
        }
    }

    data object HomeTabScreen : Screen("home_tab_screen", true)
    data object DiscoverTabScreen : Screen("discover_home_tab_screen", true)
    data object BrowseStocksScreen : Screen("discover_tab_screen?sector={sector}", false) {
        const val DEEP_LINK = "app://gpt-investor/discover_tab_screen"
        fun createRoute(sectorKey: String? = null) =
            if (sectorKey != null) "discover_tab_screen?sector=$sectorKey" else "discover_tab_screen"
    }
    data object HistoryTabScreen : Screen("history_tab_screen", false)
    data object WatchlistTabScreen : Screen("watchlist_tab_screen", true)
    data object ProfileTabScreen : Screen("profile_tab_screen", true)

    data object TidbitDetailScreen : Screen("tidbit_detail_screen/{tidbitId}", false) {
        fun createRoute(tidbitId: String) = "tidbit_detail_screen/$tidbitId"
    }

    data object TidbitScreen : Screen("tidbit_screen", false)
    data object SavedTidbitScreen : Screen("saved_tidbits_screen", false)

    data object DefaultAuthenticationScreen : Screen("default_authentication_screen", false)
    data object SignUpScreen : Screen("sign_up_screen", false)
    data object LoginScreen : Screen("login_screen", false) {
        const val ROUTE_PATTERN = "login_screen?email={email}"
        fun createRoute(email: String) = "login_screen?email=${email.encodeURLParameter()}"
    }
    data object ForgotPasswordScreen : Screen("forgot_password_screen?email={email}", false) {
        fun createRoute(email: String) = "forgot_password_screen?email=${email.encodeURLParameter()}"
    }
    data object OnboardingScreen : Screen("onboarding_screen", false)
    data object SearchScreen : Screen("search_screen", false)
    data object AllTrendingScreen : Screen("all_trending_screen", false)
    data object DigestDetailScreen : Screen("digest_detail_screen", false)
    data object NewsFeedScreen : Screen("news_feed_screen?guest={guest}&filter={filter}&topic={topic}", false) {
        fun createRoute(isGuest: Boolean, filter: NewsFilter = NewsFilter.All): String {
            val topic = (filter as? NewsFilter.Topic)?.topic?.label
            return buildString {
                append("news_feed_screen?guest=$isGuest")
                if (filter != NewsFilter.All) append("&filter=${filter.id.encodeURLParameter()}")
                if (topic != null) append("&topic=${topic.encodeURLParameter()}")
            }
        }
    }
    data object BreakdownScreen : Screen("breakdown_screen", false)
    data object InboxScreen : Screen("inbox_screen", false)
    data object InboxMessageScreen : Screen("inbox_message_screen/{messageId}", false) {
        fun createRoute(messageId: String) = "inbox_message_screen/$messageId"
    }
}
