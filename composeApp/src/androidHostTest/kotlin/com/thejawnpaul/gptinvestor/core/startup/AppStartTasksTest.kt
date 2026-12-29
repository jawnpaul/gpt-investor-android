package com.thejawnpaul.gptinvestor.core.startup

import com.thejawnpaul.gptinvestor.core.preferences.AppPreferences
import com.thejawnpaul.gptinvestor.features.attribution.domain.usecases.TrackInstallSourceUseCase
import com.thejawnpaul.gptinvestor.features.notification.domain.TokenSyncManager
import com.thejawnpaul.gptinvestor.features.review.domain.ReviewPromptTracker
import com.thejawnpaul.gptinvestor.features.settings.data.remote.model.UserSettingsResponse
import com.thejawnpaul.gptinvestor.features.settings.data.remote.model.currentTimezoneSettings
import com.thejawnpaul.gptinvestor.features.settings.domain.SettingsRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppStartTasksTest {

    private val isLoggedIn = MutableStateFlow<Boolean?>(null)
    private val preferences: AppPreferences = mockk { every { isUserLoggedIn } returns isLoggedIn }
    private val tokenSyncManager: TokenSyncManager = mockk(relaxed = true)
    private val trackInstallSource: TrackInstallSourceUseCase = mockk(relaxed = true)
    private val reviewPromptTracker: ReviewPromptTracker = mockk(relaxed = true)
    private val settingsRepository: SettingsRepository = mockk()

    private val tasks =
        AppStartTasks(preferences, tokenSyncManager, trackInstallSource, reviewPromptTracker, settingsRepository)

    @Test
    fun `should run the launch work once and leave settings alone while signed out`() = runTest {
        backgroundScope.launch { tasks.run() }
        runCurrent()

        verify(exactly = 1) { tokenSyncManager.syncToken() }
        verify(exactly = 1) { trackInstallSource(Unit, any()) }
        verify(exactly = 1) { reviewPromptTracker.startSession() }
        coVerify(exactly = 0) { settingsRepository.getUserSettings() }
    }

    @Test
    fun `should send the time zone after signing in when the server has another one`() = runTest {
        coEvery { settingsRepository.getUserSettings() } returns
            Result.success(UserSettingsResponse(timezoneIana = "Elsewhere/Nowhere"))
        coEvery { settingsRepository.updateUserSettings(any()) } returns Result.success(UserSettingsResponse())
        backgroundScope.launch { tasks.run() }
        runCurrent()

        isLoggedIn.value = true
        runCurrent()

        coVerify(exactly = 1) { settingsRepository.updateUserSettings(currentTimezoneSettings()) }
    }

    @Test
    fun `should not send the time zone when the server already has it`() = runTest {
        val current = currentTimezoneSettings()
        coEvery { settingsRepository.getUserSettings() } returns Result.success(
            UserSettingsResponse(timezoneIana = current.timezoneIana, utcOffsetMinutes = current.utcOffsetMinutes)
        )
        isLoggedIn.value = true
        backgroundScope.launch { tasks.run() }
        runCurrent()

        coVerify(exactly = 0) { settingsRepository.updateUserSettings(any()) }
    }
}
