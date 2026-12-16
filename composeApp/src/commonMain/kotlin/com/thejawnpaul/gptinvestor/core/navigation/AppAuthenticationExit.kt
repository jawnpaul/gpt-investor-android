package com.thejawnpaul.gptinvestor.core.navigation

import com.thejawnpaul.gptinvestor.features.authentication.AuthenticationExit
import org.koin.core.annotation.Singleton

@Singleton(binds = [AuthenticationExit::class])
class AppAuthenticationExit : AuthenticationExit {
    override fun onSignedIn(navigator: Navigator) {
        navigator.navigate(Screen.HomeTabScreen.route, NavigateOptions(clearBackStack = true))
    }

    override fun onSignedUp(navigator: Navigator) {
        navigator.navigate(Screen.OnboardingScreen.route, NavigateOptions(clearBackStack = true))
    }

    override fun onGuestSessionStarted(navigator: Navigator) {
        navigator.navigate(Screen.OnboardingScreen.route, NavigateOptions(clearBackStack = true))
    }
}
