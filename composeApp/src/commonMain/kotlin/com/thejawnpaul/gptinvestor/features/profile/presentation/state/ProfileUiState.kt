package com.thejawnpaul.gptinvestor.features.profile.presentation.state

import com.thejawnpaul.gptinvestor.Res
import com.thejawnpaul.gptinvestor.features.onboarding.domain.model.InvestingExperience
import com.thejawnpaul.gptinvestor.system
import org.jetbrains.compose.resources.StringResource

data class ProfileUiState(
    val userName: String = "",
    val queryCount: Int = 0,
    val watchingCount: Int = 0,
    val savedCompaniesCount: Int = 0,
    val savedPicksCount: Int = 0,
    val savedTidbitsCount: Int = 0,
    val showSignOutConfirmation: Boolean = false,
    val isPremiumUser: Boolean = false,
    val hasAccount: Boolean = true,
    val canUseNotifications: Boolean = true,
    val isNotificationsEnabled: Boolean = false,
    val requestNotificationPermission: Boolean = false,
    val currentTheme: StringResource = Res.string.system,
    val themeList: List<StringResource> = emptyList(),
    val appVersion: String = "",
    val experience: InvestingExperience? = null,
    val showExperienceSheet: Boolean = false
) {
    val savedPicksCountString: String = savedPicksCount.toString()
    val savedTidbitsCountString: String = savedTidbitsCount.toString()
    val canTurnOnNotifications: Boolean get() = !isNotificationsEnabled && canUseNotifications
}
