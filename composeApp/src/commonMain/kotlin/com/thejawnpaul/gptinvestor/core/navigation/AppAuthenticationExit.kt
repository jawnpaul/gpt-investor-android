package com.thejawnpaul.gptinvestor.core.navigation

import com.thejawnpaul.gptinvestor.features.authentication.AuthenticationExit
import com.thejawnpaul.gptinvestor.features.guest.presentation.GuestScreen
import org.koin.core.annotation.Singleton

@Singleton(binds = [AuthenticationExit::class])
class AppAuthenticationExit : AuthenticationExit {
    override fun onSignedIn(navigator: Navigator) {
        navigator.navigate(Screen.HomeTabScreen.route, NavigateOptions(clearBackStack = true))
    }

    override fun onGuestSessionStarted(navigator: Navigator) {
        navigator.navigate(GuestScreen.GuestHomeTab.route, NavigateOptions(clearBackStack = true))
    }
}
