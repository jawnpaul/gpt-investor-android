package com.thejawnpaul.gptinvestor

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.window.ComposeUIViewController
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.analytics.mixpanel.MixpanelProvider
import com.thejawnpaul.gptinvestor.analytics.mixpanel.mixpanelProviderModule
import com.thejawnpaul.gptinvestor.core.di.GPTKoinApp
import com.thejawnpaul.gptinvestor.core.platform.AppleSignInProvider
import com.thejawnpaul.gptinvestor.core.platform.GoogleSignInProvider
import com.thejawnpaul.gptinvestor.core.platform.IosNotificationBridge
import com.thejawnpaul.gptinvestor.core.platform.StoreReviewProvider
import com.thejawnpaul.gptinvestor.core.platform.YoutubePlayerProvider
import com.thejawnpaul.gptinvestor.core.platform.appleSignInProviderModule
import com.thejawnpaul.gptinvestor.core.platform.storeReviewProviderModule
import com.thejawnpaul.gptinvestor.core.platform.youtubePlayerProviderModule
import com.thejawnpaul.gptinvestor.features.authentication.domain.googleSignInProviderModule
import org.koin.compose.KoinApplication
import org.koin.compose.koinInject
import org.koin.plugin.module.dsl.koinConfiguration
import platform.UIKit.UIViewController

/**
 * Entry point called by the Swift iosApp.
 *
 * [mixpanelProvider], [youtubePlayerProvider], and [googleSignInProvider] are Swift-side
 * implementations of their respective KMP interfaces, injected into the Koin graph here
 * so they override the default no-op bindings registered by @ComponentScan.
 *
 * Passing providers as constructor arguments (rather than calling loadKoinModules()
 * from Swift) avoids the race condition where the Koin context does not exist until
 * the first composition.
 */
fun mainViewController(
    mixpanelProvider: MixpanelProvider,
    youtubePlayerProvider: YoutubePlayerProvider,
    googleSignInProvider: GoogleSignInProvider,
    appleSignInProvider: AppleSignInProvider,
    storeReviewProvider: StoreReviewProvider
): UIViewController = ComposeUIViewController {
    KoinApplication(
        configuration = koinConfiguration<GPTKoinApp> {
            printLogger()
            allowOverride(true)
            modules(
                mixpanelProviderModule(mixpanelProvider),
                youtubePlayerProviderModule(youtubePlayerProvider),
                googleSignInProviderModule(googleSignInProvider),
                appleSignInProviderModule(appleSignInProvider),
                storeReviewProviderModule(storeReviewProvider)
            )
        }
    ) {
        val analyticsLogger: AnalyticsLogger = koinInject()
        LaunchedEffect(analyticsLogger) { IosNotificationBridge.attachAnalytics(analyticsLogger) }
        val deepLinkRoute by IosNotificationBridge.pendingDeepLink.collectAsState()
        val focusManager = LocalFocusManager.current
        Box(
            Modifier.fillMaxSize().pointerInput(Unit) {
                detectTapGestures(onTap = { focusManager.clearFocus() })
            }
        ) {
            App(deepLinkRoute = deepLinkRoute, onDeepLinkConsume = IosNotificationBridge::consumeDeepLink)
        }
    }
}
