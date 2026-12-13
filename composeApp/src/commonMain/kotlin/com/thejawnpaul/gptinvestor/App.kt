package com.thejawnpaul.gptinvestor

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.request.crossfade
import com.thejawnpaul.gptinvestor.core.navigation.Screen
import com.thejawnpaul.gptinvestor.core.navigation.SetUpNavGraph
import com.thejawnpaul.gptinvestor.core.navigation.navigateClearingBackStack
import com.thejawnpaul.gptinvestor.core.platform.ProvideAppNightMode
import com.thejawnpaul.gptinvestor.core.preferences.AppPreferences
import com.thejawnpaul.gptinvestor.core.session.GuestRateLimitNotifier
import com.thejawnpaul.gptinvestor.core.session.GuestSessionEvent
import com.thejawnpaul.gptinvestor.core.session.GuestSessionNotifier
import com.thejawnpaul.gptinvestor.core.session.GuestSessionReason
import com.thejawnpaul.gptinvestor.core.session.GuestSessionSource
import com.thejawnpaul.gptinvestor.core.session.JwtExpiryChecker
import com.thejawnpaul.gptinvestor.features.attribution.domain.usecases.TrackInstallSourceUseCase
import com.thejawnpaul.gptinvestor.features.authentication.AuthenticationRoutes
import com.thejawnpaul.gptinvestor.features.conversation.presentation.ui.GuestRateLimitBottomSheet
import com.thejawnpaul.gptinvestor.features.guest.presentation.GuestScreen
import com.thejawnpaul.gptinvestor.features.guest.presentation.GuestSessionExpiredSheet
import com.thejawnpaul.gptinvestor.features.notification.NotificationRoutes
import com.thejawnpaul.gptinvestor.features.notification.domain.TokenSyncManager
import com.thejawnpaul.gptinvestor.features.review.domain.ReviewPromptTracker
import com.thejawnpaul.gptinvestor.features.settings.data.remote.model.UpdateUserSettingsRequest
import com.thejawnpaul.gptinvestor.features.settings.domain.SettingsRepository
import com.thejawnpaul.gptinvestor.features.splash.AnimatedSplashScreen
import com.thejawnpaul.gptinvestor.remote.TokenStorage
import com.thejawnpaul.gptinvestor.theme.GPTInvestorTheme
import com.thejawnpaul.gptinvestor.theme.GiMotion
import io.ktor.http.decodeURLPart
import kotlin.time.Clock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.TimeZone
import kotlinx.datetime.offsetAt
import org.koin.compose.koinInject

@Composable
fun App(
    modifier: Modifier = Modifier,
    deepLinkRoute: String? = null,
    onDeepLinkConsume: () -> Unit = {},
    onReady: () -> Unit = {}
) {
    val preferences: AppPreferences = koinInject()
    val tokenSyncManager: TokenSyncManager = koinInject()
    val guestRateLimitNotifier: GuestRateLimitNotifier = koinInject()
    val guestSessionNotifier: GuestSessionNotifier = koinInject()
    val tokenStorage: TokenStorage = koinInject()
    val settingsRepository: SettingsRepository = koinInject()
    val trackInstallSource: TrackInstallSourceUseCase = koinInject()
    val reviewPromptTracker: ReviewPromptTracker = koinInject()

    val themePreference by remember(preferences) {
        preferences.themePreference.map { it ?: "System" }
    }.collectAsState(initial = null)
    val isUserSignedIn by preferences.isUserLoggedIn.collectAsState(initial = false)
    val isGuestSignedIn by preferences.isGuestLoggedIn.collectAsState(initial = false)
    val hasCompletedOnboarding by preferences.hasCompletedOnboarding.collectAsState(initial = null)

    var showSplash by remember { mutableStateOf(true) }
    var isNavGraphReady by remember { mutableStateOf(false) }
    var showGuestRateLimitSheet by remember { mutableStateOf(false) }
    var showGuestSessionSheet by remember { mutableStateOf(false) }
    var guestSessionReason by remember { mutableStateOf(GuestSessionReason.Expired) }
    var pendingReturnTicker by remember { mutableStateOf<String?>(null) }

    val navController = rememberNavController()

    val currentOnDeepLinkConsume by rememberUpdatedState(onDeepLinkConsume)
    val currentOnReady by rememberUpdatedState(onReady)

    LaunchedEffect(themePreference) {
        if (themePreference != null) currentOnReady()
    }

    LaunchedEffect(Unit) {
        tokenSyncManager.syncToken()
        trackInstallSource(Unit)
        reviewPromptTracker.startSession()
    }

    LaunchedEffect(isUserSignedIn) {
        if (isUserSignedIn == true) {
            val current = currentTimezoneSettings()
            val stored = settingsRepository.getUserSettings().getOrNull()
            if (stored?.timezoneIana != current.timezoneIana || stored?.utcOffsetMinutes != current.utcOffsetMinutes) {
                settingsRepository.updateUserSettings(current)
            }
        }
    }

    LaunchedEffect(Unit) {
        guestRateLimitNotifier.signal.collect {
            if (!showGuestRateLimitSheet && isGuestSignedIn == true) showGuestRateLimitSheet = true
        }
    }

    LaunchedEffect(Unit) {
        guestSessionNotifier.signal.collect { event ->
            if (!showGuestSessionSheet && isGuestSignedIn == true) {
                guestSessionReason = event.reason
                pendingReturnTicker = event.ticker
                showGuestSessionSheet = true
            }
        }
    }

    // Check guest token expiry at app start, once after splash
    LaunchedEffect(showSplash) {
        if (!showSplash) {
            val isGuest = preferences.isGuestLoggedIn.first() == true
            if (isGuest) {
                val token = tokenStorage.getAccessToken()
                if (token != null) {
                    val nowSeconds = Clock.System.now().epochSeconds
                    if (JwtExpiryChecker.isExpired(token, nowSeconds)) {
                        guestSessionNotifier.notify(
                            GuestSessionEvent(
                                reason = GuestSessionReason.Expired,
                                source = GuestSessionSource.Launch
                            )
                        )
                    }
                }
            }
        }
    }

    // After sign-in, return to context (company screen) if we have a pending ticker
    LaunchedEffect(isUserSignedIn, isNavGraphReady) {
        if (isNavGraphReady && isUserSignedIn == true) {
            val ticker = pendingReturnTicker
            if (ticker != null) {
                pendingReturnTicker = null
                navController.navigate(Screen.CompanyDetailScreen.createRoute(ticker))
            }
        }
    }

    LaunchedEffect(deepLinkRoute, isNavGraphReady, isUserSignedIn, isGuestSignedIn) {
        if (deepLinkRoute != null &&
            isNavGraphReady &&
            (isUserSignedIn == true || isGuestSignedIn == true)
        ) {
            try {
                val navigationRoute = getNavigationRouteFromDeepLink(deepLinkRoute, isGuest = isGuestSignedIn == true)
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
                currentOnDeepLinkConsume()
            }
        }
    }

    SingletonImageLoader.setSafe { context ->
        ImageLoader.Builder(context)
            .crossfade(true)
            .build()
    }

    if (themePreference == null) return

    ProvideAppNightMode(
        isDark = when (themePreference) {
            "Light" -> false
            "Dark" -> true
            else -> null
        }
    ) {
        GPTInvestorTheme(userThemePreference = themePreference) {
            AnimatedContent(
                targetState = showSplash,
                transitionSpec = {
                    fadeIn(tween(GiMotion.BASE)) togetherWith fadeOut(tween(GiMotion.FAST))
                },
                label = "appLaunch"
            ) { splash ->
                if (splash) {
                    AnimatedSplashScreen(
                        modifier = modifier,
                        onSplashFinish = {
                            showSplash = false
                        }
                    )
                } else {
                    SetUpNavGraph(
                        navController = navController,
                        isUserSignedIn = isUserSignedIn == true,
                        isGuestSignedIn = isGuestSignedIn == true,
                        hasCompletedOnboarding = hasCompletedOnboarding ?: false
                    )

                    if (showGuestRateLimitSheet) {
                        GuestRateLimitBottomSheet(
                            onDismiss = { showGuestRateLimitSheet = false },
                            onSignIn = {
                                showGuestRateLimitSheet = false
                                navController.navigateClearingBackStack(AuthenticationRoutes.SIGN_UP)
                            }
                        )
                    }

                    if (showGuestSessionSheet) {
                        GuestSessionExpiredSheet(
                            reason = guestSessionReason,
                            onDismiss = { showGuestSessionSheet = false },
                            onSignUp = {
                                showGuestSessionSheet = false
                                navController.navigateClearingBackStack(AuthenticationRoutes.SIGN_UP)
                            },
                            onLogin = {
                                showGuestSessionSheet = false
                                navController.navigateClearingBackStack(AuthenticationRoutes.LOGIN)
                            }
                        )
                    }

                    LaunchedEffect(Unit) {
                        isNavGraphReady = true
                    }
                }
            }
        }
    }
}

internal fun currentTimezoneSettings(): UpdateUserSettingsRequest {
    val timeZone = TimeZone.currentSystemDefault()
    return UpdateUserSettingsRequest(
        timezoneIana = timeZone.id,
        utcOffsetMinutes = timeZone.offsetAt(Clock.System.now()).totalSeconds / 60
    )
}

internal fun getNavigationRouteFromDeepLink(deepLink: String, isGuest: Boolean): String {
    if (deepLink.startsWith("https://")) {
        val link = appLinkFromWebLink(deepLink) ?: return homeRoute(isGuest)
        return routeFromAppLink(link, isGuest)
    }
    return routeFromAppLink(deepLink, isGuest)
}

internal fun appLinkFromWebLink(webLink: String): String? {
    val match = WEB_LINK.matchEntire(webLink) ?: return null
    val (page, id) = match.destructured
    val screen = WEB_LINK_SCREENS[page] ?: return null
    return "app://gpt-investor/$screen/$id"
}

private val WEB_LINK = Regex("""https://(?:www\.)?gptinvestorapp\.com/([a-z-]+)/([^/?#]+)/?(?:[?#].*)?""")

private val WEB_LINK_SCREENS = mapOf(
    "brief" to "company_detail_screen",
    "tidbit" to "tidbit_detail_screen",
    "news" to "story_screen"
)

private fun routeFromAppLink(deepLink: String, isGuest: Boolean): String = when {
    deepLink.contains("tidbit_detail_screen") -> {
        val tidbitId = extractIdFromDeepLink(deepLink, screen = "tidbit_detail_screen")
        when {
            tidbitId == null && isGuest -> GuestScreen.GuestTidbitScreen.route
            tidbitId == null -> Screen.TidbitScreen.route
            isGuest -> GuestScreen.GuestTidbitDetail.createRoute(tidbitId)
            else -> Screen.TidbitDetailScreen.createRoute(tidbitId = tidbitId)
        }
    }

    deepLink.contains("story_screen") -> {
        val storyId = extractIdFromDeepLink(deepLink, screen = "story_screen")
            ?.let { runCatching { it.decodeURLPart() }.getOrNull() }
        when {
            storyId == null -> homeRoute(isGuest)
            isGuest -> GuestScreen.GuestStory.createRoute(storyId)
            else -> Screen.StoryScreen.createRoute(storyId)
        }
    }

    deepLink.contains("news_feed_screen") -> Screen.NewsFeedScreen.createRoute(isGuest)

    deepLink.contains("company_detail_screen") -> {
        val ticker = extractIdFromDeepLink(deepLink, screen = "company_detail_screen")
        when {
            ticker == null -> homeRoute(isGuest)
            isGuest -> GuestScreen.GuestCompanyDetail.createRoute(ticker)
            else -> Screen.CompanyDetailScreen.createRoute(ticker)
        }
    }

    deepLink.contains("digest_detail_screen") -> {
        if (isGuest) homeRoute(isGuest = true) else Screen.DigestDetailScreen.route
    }

    deepLink.contains("inbox_message_screen") -> {
        val messageId = extractIdFromDeepLink(deepLink, screen = "inbox_message_screen")
        when {
            isGuest -> homeRoute(isGuest = true)
            messageId == null -> NotificationRoutes.INBOX
            else -> NotificationRoutes.inboxMessage(messageId)
        }
    }

    deepLink.contains("inbox_screen") -> {
        if (isGuest) homeRoute(isGuest = true) else NotificationRoutes.INBOX
    }

    deepLink.contains("discover") -> {
        if (isGuest) GuestScreen.GuestDiscoverTab.createRoute() else Screen.DiscoverTabScreen.route
    }

    else -> homeRoute(isGuest)
}

private fun homeRoute(isGuest: Boolean): String =
    if (isGuest) GuestScreen.GuestHomeTab.route else Screen.HomeTabScreen.route

// Deep links look like app://gpt-investor/<screen>/<id>.
private fun extractIdFromDeepLink(deepLink: String, screen: String): String? {
    val parts = deepLink.split("/")
    return if (parts.size >= 5 && parts[3] == screen) parts[4].takeIf { it.isNotBlank() } else null
}
