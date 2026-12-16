package com.thejawnpaul.gptinvestor.features.authentication

import com.thejawnpaul.gptinvestor.core.navigation.Navigator

interface AuthenticationExit {
    fun onSignedIn(navigator: Navigator)

    fun onSignedUp(navigator: Navigator)

    fun onGuestSessionStarted(navigator: Navigator)
}
