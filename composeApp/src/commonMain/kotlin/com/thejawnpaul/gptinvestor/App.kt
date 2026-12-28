package com.thejawnpaul.gptinvestor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.request.crossfade
import com.thejawnpaul.gptinvestor.core.navigation.Screen
import com.thejawnpaul.gptinvestor.core.navigation.SetUpNavGraph
import com.thejawnpaul.gptinvestor.core.platform.AppLanguage
import com.thejawnpaul.gptinvestor.core.platform.ProvideAppLanguage
import com.thejawnpaul.gptinvestor.core.platform.ProvideAppNightMode
import com.thejawnpaul.gptinvestor.core.platform.isIos
import com.thejawnpaul.gptinvestor.core.preferences.AppPreferences
import com.thejawnpaul.gptinvestor.core.session.CapabilityProvider
import com.thejawnpaul.gptinvestor.core.session.SessionKindProvider
import com.thejawnpaul.gptinvestor.core.session.UserCapabilities
import com.thejawnpaul.gptinvestor.core.session.hasSession
import com.thejawnpaul.gptinvestor.features.attribution.domain.usecases.TrackInstallSourceUseCase
import com.thejawnpaul.gptinvestor.features.authentication.AuthenticationRoutes
import com.thejawnpaul.gptinvestor.features.notification.NotificationRoutes
import com.thejawnpaul.gptinvestor.features.notification.domain.TokenSyncManager
import com.thejawnpaul.gptinvestor.features.review.domain.ReviewPromptTracker
import com.thejawnpaul.gptinvestor.features.settings.data.remote.model.UpdateUserSettingsRequest
import com.thejawnpaul.gptinvestor.features.settings.domain.SettingsRepository
import com.thejawnpaul.gptinvestor.features.splash.BlankStartScreen
import com.thejawnpaul.gptinvestor.features.splash.CoinStartScreen
import com.thejawnpaul.gptinvestor.theme.GPTInvestorTheme
import com.thejawnpaul.gptinvestor.theme.GiEasing
import com.thejawnpaul.gptinvestor.theme.GiMotion
import io.ktor.http.decodeURLPart
import kotlin.time.Clock
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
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
    val settingsRepository: SettingsRepository = koinInject()
    val trackInstallSource: TrackInstallSourceUseCase = koinInject()
    val reviewPromptTracker: ReviewPromptTracker = koinInject()
    val sessionKindProvider: SessionKindProvider = koinInject()
    val capabilityProvider: CapabilityProvider = koinInject()

    val themePreference by remember(preferences) {
        preferences.themePreference.map { it ?: "System" }
    }.collectAsState(initial = null)
    val languageChoice by remember(preferences) {
        preferences.languagePreference.map { LanguageChoice(AppLanguage.fromCode(it)) }
    }.collectAsState(initial = null)
    val isUserSignedIn by preferences.isUserLoggedIn.collectAsState(initial = false)
    val hasSession by remember(sessionKindProvider) {
        sessionKindProvider.sessionKind.map { it.hasSession }
    }.collectAsState(initial = null)

    var opensOnHome by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var startScreenDone by rememberSaveable { mutableStateOf(false) }
    var coinsShown by remember { mutableStateOf(false) }
    val startScreenState = remember { MutableTransitionState(!startScreenDone) }
    startScreenState.targetState = !startScreenDone
    val startScreenOnTop = opensOnHome == null ||
        (opensOnHome == true && (startScreenState.currentState || !startScreenState.isIdle))
    val systemDark = isSystemInDarkTheme()
    var isNavGraphReady by remember { mutableStateOf(false) }

    val navController = rememberNavController()

    val currentOnDeepLinkConsume by rememberUpdatedState(onDeepLinkConsume)
    val currentOnReady by rememberUpdatedState(onReady)

    SideEffect {
        if (opensOnHome == null && hasSession != null) opensOnHome = hasSession
    }

    LaunchedEffect(themePreference, languageChoice != null, opensOnHome) {
        if (themePreference != null && languageChoice != null && opensOnHome != null) {
            withFrameNanos { }
            withFrameNanos { }
            currentOnReady()
        }
    }

    LaunchedEffect(themePreference) {
        if (isIos && themePreference == "System") {
            preferences.setThemePreference(if (systemDark) "Dark" else "Light")
        }
    }

    LaunchedEffect(coinsShown) {
        if (coinsShown) {
            delay(START_SCREEN_HOLD_MS)
            startScreenDone = true
        }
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

    LaunchedEffect(deepLinkRoute, isNavGraphReady, hasSession) {
        if (deepLinkRoute != null && isNavGraphReady && hasSession == true) {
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
                currentOnDeepLinkConsume()
            }
        }
    }

    SingletonImageLoader.setSafe { context ->
        ImageLoader.Builder(context)
            .crossfade(true)
            .build()
    }

    val language = languageChoice ?: return
    if (themePreference == null) return

    ProvideAppLanguage(language.language) {
        ProvideAppNightMode(
            isDark = when (themePreference) {
                "Light" -> false
                "Dark" -> true
                else -> null
            }
        ) {
            val onAuthEntry by remember(navController) {
                navController.currentBackStackEntryFlow
                    .map { it.destination.route in AuthenticationRoutes.entryRoutes }
                    .distinctUntilChanged()
            }.collectAsState(initial = false)
            GPTInvestorTheme(
                userThemePreference = themePreference,
                systemBarsDark = when {
                    onAuthEntry -> true
                    startScreenOnTop -> systemDark
                    else -> null
                }
            ) {
                Box(modifier = modifier.fillMaxSize()) {
                    val session = hasSession
                    val opensOn = opensOnHome
                    if (opensOn == null) {
                        BlankStartScreen(isDark = systemDark)
                    } else if (session != null && (!opensOn || startScreenDone)) {
                        SetUpNavGraph(
                            navController = navController,
                            opensOnHome = opensOn,
                            hasSession = session,
                            onAuthEntry = onAuthEntry
                        )

                        LaunchedEffect(Unit) {
                            isNavGraphReady = true
                        }
                    }

                    if (opensOnHome == true) {
                        AnimatedVisibility(
                            visibleState = startScreenState,
                            enter = EnterTransition.None,
                            exit = fadeOut(tween(GiMotion.SLOW, easing = GiEasing.standard))
                        ) {
                            CoinStartScreen(
                                isDark = systemDark,
                                leaving = transition.targetState != EnterExitState.Visible,
                                onCoinsAppear = { coinsShown = true }
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class LanguageChoice(val language: AppLanguage?)

private const val START_SCREEN_HOLD_MS = 800L

internal fun currentTimezoneSettings(): UpdateUserSettingsRequest {
    val timeZone = TimeZone.currentSystemDefault()
    return UpdateUserSettingsRequest(
        timezoneIana = timeZone.id,
        utcOffsetMinutes = timeZone.offsetAt(Clock.System.now()).totalSeconds / 60
    )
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
        if (ticker == null) Screen.HomeTabScreen.route else Screen.CompanyDetailScreen.createRoute(ticker)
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
