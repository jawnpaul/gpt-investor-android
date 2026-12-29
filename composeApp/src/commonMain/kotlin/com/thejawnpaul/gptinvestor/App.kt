package com.thejawnpaul.gptinvestor

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.request.crossfade
import com.thejawnpaul.gptinvestor.core.navigation.DeepLinkEffect
import com.thejawnpaul.gptinvestor.core.navigation.SetUpNavGraph
import com.thejawnpaul.gptinvestor.core.platform.AppLanguage
import com.thejawnpaul.gptinvestor.core.platform.ProvideAppLanguage
import com.thejawnpaul.gptinvestor.core.platform.ProvideAppNightMode
import com.thejawnpaul.gptinvestor.core.preferences.AppPreferences
import com.thejawnpaul.gptinvestor.core.session.SessionKindProvider
import com.thejawnpaul.gptinvestor.core.session.hasSession
import com.thejawnpaul.gptinvestor.core.startup.AppStartTasks
import com.thejawnpaul.gptinvestor.features.authentication.AuthenticationRoutes
import com.thejawnpaul.gptinvestor.features.splash.StartScreenHost
import com.thejawnpaul.gptinvestor.features.splash.rememberStartScreenState
import com.thejawnpaul.gptinvestor.theme.GPTInvestorTheme
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.koin.compose.koinInject

@Composable
fun App(
    modifier: Modifier = Modifier,
    deepLinkRoute: String? = null,
    onDeepLinkConsume: () -> Unit = {},
    onReady: () -> Unit = {}
) {
    val preferences: AppPreferences = koinInject()
    val sessionKindProvider: SessionKindProvider = koinInject()
    val startTasks: AppStartTasks = koinInject()

    val themePreference by remember(preferences) {
        preferences.themePreference.map { it ?: "System" }
    }.collectAsState(initial = null)
    val languageChoice by remember(preferences) {
        preferences.languagePreference.map { LanguageChoice(AppLanguage.fromCode(it)) }
    }.collectAsState(initial = null)
    val hasSession by remember(sessionKindProvider) {
        sessionKindProvider.sessionKind.map { it.hasSession }
    }.collectAsState(initial = null)

    val systemDark = isSystemInDarkTheme()
    val navController = rememberNavController()
    val startScreen = rememberStartScreenState(hasSession)
    var isNavGraphReady by remember { mutableStateOf(false) }
    val currentOnReady by rememberUpdatedState(onReady)

    val isReady = themePreference != null && languageChoice != null && startScreen.opensOnHome != null
    LaunchedEffect(isReady) {
        if (isReady) {
            withFrameNanos { }
            withFrameNanos { }
            currentOnReady()
        }
    }

    LaunchedEffect(startTasks) { startTasks.run() }

    LaunchedEffect(themePreference) { startTasks.replaceSystemTheme(themePreference, systemDark) }

    DeepLinkEffect(
        deepLinkRoute = deepLinkRoute,
        navController = navController,
        isReady = isNavGraphReady && hasSession == true,
        onConsume = onDeepLinkConsume
    )

    SingletonImageLoader.setSafe { context ->
        ImageLoader.Builder(context)
            .crossfade(true)
            .build()
    }

    val language = languageChoice ?: return
    val theme = themePreference ?: return

    AppAppearance(language = language.language, themePreference = theme) {
        val onAuthEntry by remember(navController) {
            navController.currentBackStackEntryFlow
                .map { it.destination.route in AuthenticationRoutes.entryRoutes }
                .distinctUntilChanged()
        }.collectAsState(initial = false)
        GPTInvestorTheme(
            userThemePreference = theme,
            systemBarsDark = when {
                onAuthEntry -> true
                startScreen.isOnTop -> systemDark
                else -> null
            }
        ) {
            StartScreenHost(state = startScreen, isDark = systemDark, modifier = modifier) { opensOnHome ->
                val session = hasSession ?: return@StartScreenHost
                SetUpNavGraph(
                    navController = navController,
                    opensOnHome = opensOnHome,
                    hasSession = session,
                    onAuthEntry = onAuthEntry
                )

                LaunchedEffect(Unit) {
                    isNavGraphReady = true
                }
            }
        }
    }
}

@Composable
private fun AppAppearance(language: AppLanguage?, themePreference: String, content: @Composable () -> Unit) {
    ProvideAppLanguage(language) {
        ProvideAppNightMode(
            isDark = when (themePreference) {
                "Light" -> false
                "Dark" -> true
                else -> null
            },
            content = content
        )
    }
}

private data class LanguageChoice(val language: AppLanguage?)
