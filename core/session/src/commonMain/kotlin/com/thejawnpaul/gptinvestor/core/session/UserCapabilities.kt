package com.thejawnpaul.gptinvestor.core.session

import kotlinx.coroutines.flow.Flow

data class UserCapabilities(
    val showSignInBanner: Boolean = false,
    val canUseNotifications: Boolean = true,
    val canOpenDigest: Boolean = true,
    val canGiveFeedback: Boolean = true,
    val canUseWatchlist: Boolean = true,
    val canViewFullBrief: Boolean = true,
    val canJoinWaitlist: Boolean = true,
    val hasPersonalizedFeed: Boolean = true,
    val hasAccount: Boolean = true,
    val canBeAskedForReview: Boolean = true,
    val canUpgradeToPremium: Boolean = true,
    val canBeAskedAlertsQuestion: Boolean = true,
    val canTradePractice: Boolean = true
)

interface CapabilityProvider {
    val capabilities: Flow<UserCapabilities>
}
