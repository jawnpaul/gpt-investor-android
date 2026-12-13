package com.thejawnpaul.gptinvestor.features.guest.domain

import com.thejawnpaul.gptinvestor.core.preferences.AppPreferences
import com.thejawnpaul.gptinvestor.core.session.CapabilityProvider
import com.thejawnpaul.gptinvestor.core.session.SessionKind
import com.thejawnpaul.gptinvestor.core.session.SessionKindProvider
import com.thejawnpaul.gptinvestor.core.session.UserCapabilities
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton

internal val GuestCapabilities = UserCapabilities(
    showSignInBanner = true,
    canUseNotifications = false,
    canOpenDigest = false,
    canGiveFeedback = false,
    canUseWatchlist = false,
    canViewFullBrief = false,
    canJoinWaitlist = false,
    hasPersonalizedFeed = false,
    hasAccount = false,
    canBeAskedForReview = false,
    canUpgradeToPremium = false,
    canBeAskedAlertsQuestion = false
)

@Singleton(binds = [SessionKindProvider::class])
internal class PreferencesSessionKindProvider(@Provided private val preferences: AppPreferences) :
    SessionKindProvider {
    override val sessionKind: Flow<SessionKind> =
        combine(preferences.isUserLoggedIn, preferences.isGuestLoggedIn) { isRegistered, isGuest ->
            when {
                isRegistered == true -> SessionKind.Registered
                isGuest == true -> SessionKind.Guest
                else -> SessionKind.Onboarding
            }
        }.distinctUntilChanged()
}

@Singleton(binds = [CapabilityProvider::class])
internal class GuestCapabilityProvider(@Provided private val preferences: AppPreferences) : CapabilityProvider {
    override val capabilities: Flow<UserCapabilities> = preferences.isGuestLoggedIn
        .map { isGuest -> if (isGuest == true) GuestCapabilities else UserCapabilities() }
        .distinctUntilChanged()
}
