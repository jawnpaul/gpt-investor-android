package com.thejawnpaul.gptinvestor.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.navigation.NavHostController
import com.thejawnpaul.gptinvestor.core.session.CapabilityProvider
import com.thejawnpaul.gptinvestor.core.session.UserCapabilities
import com.thejawnpaul.gptinvestor.features.notification.NotificationRoutes
import com.thejawnpaul.gptinvestor.features.practice.PracticeRoutes
import io.ktor.http.decodeURLPart
import kotlinx.coroutines.flow.first
import org.koin.compose.koinInject

@Composable
internal fun DeepLinkEffect(
    deepLinkRoute: String?,
    navController: NavHostController,
    isReady: Boolean,
    onConsume: () -> Unit
) {
    val capabilityProvider: CapabilityProvider = koinInject()
    val currentOnConsume by rememberUpdatedState(onConsume)
    LaunchedEffect(deepLinkRoute, isReady) {
        if (deepLinkRoute != null && isReady) {
            try {
                val navigationRoute = getNavigationRouteFromDeepLink(
                    deepLinkRoute,
                    capabilityProvider.capabilities.first()
                )
                if (navigationRoute.startsWith("inbox_message_screen/")) {
                    navController.navigate(route = Screen.HomeTabScreen.route) {
                        popUpTo(navController.graph.startDestinationId) { inclusive = false }
                        launchSingleTop = true
                    }
                    navController.navigate(route = NotificationRoutes.INBOX)
                    navController.navigate(route = navigationRoute)
                } else if (navigationRoute == Screen.DigestDetailScreen.route) {
                    // Digest detail reads its state from the Home tab's ViewModel, so Home must be on the stack.
                    navController.navigate(route = Screen.HomeTabScreen.route) {
                        popUpTo(navController.graph.startDestinationId) { inclusive = false }
                        launchSingleTop = true
                    }
                    navController.navigate(route = navigationRoute)
                } else {
                    navController.navigate(route = navigationRoute) {
                        popUpTo(navController.graph.startDestinationId) { inclusive = false }
                    }
                }
            } finally {
                currentOnConsume()
            }
        }
    }
}

internal fun getNavigationRouteFromDeepLink(deepLink: String, capabilities: UserCapabilities): String {
    if (deepLink.startsWith("https://")) {
        val link = appLinkFromWebLink(deepLink) ?: return Screen.HomeTabScreen.route
        return routeFromAppLink(link, capabilities)
    }
    return routeFromAppLink(deepLink, capabilities)
}

internal fun appLinkFromWebLink(webLink: String): String? {
    val match = WEB_LINK.matchEntire(webLink) ?: return null
    val (page, id) = match.destructured
    val screen = WEB_LINK_SCREENS[page] ?: return null
    return "app://gpt-investor/$screen/$id"
}

private val WEB_LINK = Regex("""https://(?:www\.)?gptinvestorapp\.com/([a-z-]+)/([^/?#]+)/?(?:[?#].*)?""")

private val WEB_LINK_SCREENS = mapOf(
    "brief" to "shared_brief_screen",
    "tidbit" to "tidbit_detail_screen",
    "news" to "story_screen"
)

private fun routeFromAppLink(deepLink: String, capabilities: UserCapabilities): String = when {
    deepLink.contains("tidbit_detail_screen") -> Screen.NewsFeedScreen.createRoute()

    deepLink.contains("story_screen") -> {
        val storyId = extractIdFromDeepLink(deepLink, screen = "story_screen")
            ?.let { runCatching { it.decodeURLPart() }.getOrNull() }
        if (storyId == null) Screen.HomeTabScreen.route else Screen.StoryScreen.createRoute(storyId)
    }

    deepLink.contains("news_feed_screen") -> Screen.NewsFeedScreen.createRoute()

    deepLink.contains("company_detail_screen") -> {
        val ticker = extractIdFromDeepLink(deepLink, screen = "company_detail_screen")
        when {
            ticker == null -> Screen.HomeTabScreen.route
            deepLink.endsWith("/$ticker/check_in") ->
                PracticeRoutes.checkIn(ticker, PracticeRoutes.CHECK_IN_SOURCE_LINK)
            else -> Screen.CompanyDetailScreen.createRoute(ticker)
        }
    }

    deepLink.contains("shared_brief_screen") -> {
        val briefId = extractIdFromDeepLink(deepLink, screen = "shared_brief_screen")
        if (briefId == null) Screen.HomeTabScreen.route else Screen.SharedBriefScreen.createRoute(briefId)
    }

    deepLink.contains("digest_detail_screen") -> {
        if (capabilities.canOpenDigest) Screen.DigestDetailScreen.route else Screen.HomeTabScreen.route
    }

    deepLink.contains("inbox_message_screen") -> {
        val messageId = extractIdFromDeepLink(deepLink, screen = "inbox_message_screen")
        when {
            !capabilities.canUseNotifications -> Screen.HomeTabScreen.route
            messageId == null -> NotificationRoutes.INBOX
            else -> NotificationRoutes.inboxMessage(messageId)
        }
    }

    deepLink.contains("inbox_screen") -> {
        if (capabilities.canUseNotifications) NotificationRoutes.INBOX else Screen.HomeTabScreen.route
    }

    deepLink.contains("discover") -> Screen.DiscoverTabScreen.route

    else -> Screen.HomeTabScreen.route
}

// Deep links look like app://gpt-investor/<screen>/<id>.
private fun extractIdFromDeepLink(deepLink: String, screen: String): String? {
    val parts = deepLink.split("/")
    return if (parts.size >= 5 && parts[3] == screen) parts[4].takeIf { it.isNotBlank() } else null
}
