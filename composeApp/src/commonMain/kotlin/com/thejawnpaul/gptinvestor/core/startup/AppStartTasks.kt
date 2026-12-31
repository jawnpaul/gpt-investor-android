package com.thejawnpaul.gptinvestor.core.startup

import com.thejawnpaul.gptinvestor.core.platform.isIos
import com.thejawnpaul.gptinvestor.core.preferences.AppPreferences
import com.thejawnpaul.gptinvestor.features.attribution.domain.usecases.TrackInstallSourceUseCase
import com.thejawnpaul.gptinvestor.features.notification.domain.TokenSyncManager
import com.thejawnpaul.gptinvestor.features.review.domain.ReviewPromptTracker
import com.thejawnpaul.gptinvestor.features.settings.data.remote.model.currentTimezoneSettings
import com.thejawnpaul.gptinvestor.features.settings.domain.SettingsRepository
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

@Factory
class AppStartTasks(
    @Provided private val preferences: AppPreferences,
    @Provided private val tokenSyncManager: TokenSyncManager,
    private val trackInstallSource: TrackInstallSourceUseCase,
    private val reviewPromptTracker: ReviewPromptTracker,
    private val settingsRepository: SettingsRepository
) {

    suspend fun run() {
        tokenSyncManager.syncToken()
        trackInstallSource(Unit)
        reviewPromptTracker.startSession()
        preferences.isUserLoggedIn.distinctUntilChanged().collectLatest { isLoggedIn ->
            if (isLoggedIn == true) syncTimezone()
        }
    }

    suspend fun replaceSystemTheme(themePreference: String?, systemDark: Boolean) {
        if (isIos && themePreference == "System") {
            preferences.setThemePreference(if (systemDark) "Dark" else "Light")
        }
    }

    private suspend fun syncTimezone() {
        val current = currentTimezoneSettings()
        val stored = settingsRepository.getUserSettings().getOrNull()
        if (stored?.timezoneIana != current.timezoneIana || stored?.utcOffsetMinutes != current.utcOffsetMinutes) {
            settingsRepository.updateUserSettings(current)
        }
    }
}
