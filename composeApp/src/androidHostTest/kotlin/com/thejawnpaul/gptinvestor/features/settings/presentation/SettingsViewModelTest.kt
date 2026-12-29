package com.thejawnpaul.gptinvestor.features.settings.presentation

import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.features.authentication.domain.AuthenticationRepository
import com.thejawnpaul.gptinvestor.features.settings.data.remote.model.UpdateUserSettingsRequest
import com.thejawnpaul.gptinvestor.features.settings.data.remote.model.UserSettingsResponse
import com.thejawnpaul.gptinvestor.features.settings.domain.SettingsRepository
import com.thejawnpaul.gptinvestor.features.settings.presentation.state.MessageSetting
import com.thejawnpaul.gptinvestor.features.settings.presentation.state.MessageSwitch
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val authRepository: AuthenticationRepository = mockk(relaxed = true)
    private val settingsRepository: SettingsRepository = mockk()
    private val analyticsLogger: AnalyticsLogger = mockk(relaxed = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun buildViewModel() = SettingsViewModel(authRepository, settingsRepository, analyticsLogger)

    private fun SettingsViewModel.switch(setting: MessageSetting) = uiState.value.messages.getValue(setting)

    @Test
    fun `should lock the switches until the settings load, missing meaning on`() = runTest {
        coEvery { settingsRepository.getUserSettings() } returns
            Result.success(UserSettingsResponse(notifEmailMarketing = false))

        val viewModel = buildViewModel()
        viewModel.handleEvent(SettingsEvent.SetMessageSetting(MessageSetting.PUSH_NEWS, true))
        assertThat(viewModel.uiState.value.messages.values.map { it.enabled }).doesNotContain(true)
        advanceUntilIdle()

        assertThat(viewModel.switch(MessageSetting.EMAIL_NEWS)).isEqualTo(MessageSwitch(false, enabled = true))
        assertThat(viewModel.switch(MessageSetting.PUSH_NEWS)).isEqualTo(MessageSwitch(true, enabled = true))
        coVerify(exactly = 0) { settingsRepository.updateUserSettings(any()) }
    }

    @Test
    fun `should offer another try when the settings can't load`() = runTest {
        coEvery { settingsRepository.getUserSettings() } returnsMany
            listOf(Result.failure(Exception("offline")), Result.success(UserSettingsResponse()))
        val viewModel = buildViewModel()
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.messagesLoadFailed).isTrue()
        assertThat(viewModel.switch(MessageSetting.PUSH_NEWS).enabled).isFalse()

        viewModel.handleEvent(SettingsEvent.RetryLoad)
        advanceUntilIdle()
        assertThat(viewModel.uiState.value.messagesLoadFailed).isFalse()
        assertThat(viewModel.switch(MessageSetting.PUSH_NEWS).enabled).isTrue()
    }

    @Test
    fun `should change a switch only once the server confirms it`() = runTest {
        coEvery { settingsRepository.getUserSettings() } returns Result.success(UserSettingsResponse())
        coEvery { settingsRepository.updateUserSettings(any()) } returns
            Result.success(UserSettingsResponse(notifPushMarketing = false))
        val viewModel = buildViewModel()
        advanceUntilIdle()

        repeat(2) { viewModel.handleEvent(SettingsEvent.SetMessageSetting(MessageSetting.PUSH_NEWS, false)) }
        assertThat(viewModel.switch(MessageSetting.PUSH_NEWS)).isEqualTo(MessageSwitch(true, enabled = false))
        assertThat(viewModel.switch(MessageSetting.EMAIL_NEWS).enabled).isTrue()
        advanceUntilIdle()

        assertThat(viewModel.switch(MessageSetting.PUSH_NEWS)).isEqualTo(MessageSwitch(false, enabled = true))
        coVerify(exactly = 1) {
            settingsRepository.updateUserSettings(UpdateUserSettingsRequest(notifPushMarketing = false))
        }
        verify {
            analyticsLogger.logEvent(
                eventName = EVENT_MESSAGE_SETTING_CHANGED,
                params = mapOf("setting" to "notif_push_marketing", "enabled" to false)
            )
        }
    }

    @Test
    fun `should leave the switch alone and say so when a save fails`() = runTest {
        coEvery { settingsRepository.getUserSettings() } returns Result.success(UserSettingsResponse())
        coEvery { settingsRepository.updateUserSettings(any()) } returns Result.failure(Exception("offline"))
        val viewModel = buildViewModel()
        advanceUntilIdle()

        viewModel.handleEvent(SettingsEvent.SetMessageSetting(MessageSetting.EMAIL_REMINDERS, false))
        advanceUntilIdle()

        assertThat(viewModel.switch(MessageSetting.EMAIL_REMINDERS)).isEqualTo(
            MessageSwitch(checked = true, enabled = true, saveFailed = true)
        )
        assertThat(viewModel.uiState.value.messageSaveFailed).isTrue()
        verify(exactly = 0) { analyticsLogger.logEvent(any(), any()) }
    }

    @Test
    fun `should keep saying a save failed when another switch saves`() = runTest {
        coEvery { settingsRepository.getUserSettings() } returns Result.success(UserSettingsResponse())
        coEvery { settingsRepository.updateUserSettings(UpdateUserSettingsRequest(notifPushMarketing = false)) } returns
            Result.failure(Exception("offline"))
        coEvery {
            settingsRepository.updateUserSettings(UpdateUserSettingsRequest(notifEmailMarketing = false))
        } returns
            Result.success(UserSettingsResponse(notifEmailMarketing = false))
        val viewModel = buildViewModel()
        advanceUntilIdle()

        viewModel.handleEvent(SettingsEvent.SetMessageSetting(MessageSetting.PUSH_NEWS, false))
        viewModel.handleEvent(SettingsEvent.SetMessageSetting(MessageSetting.EMAIL_NEWS, false))
        advanceUntilIdle()

        assertThat(viewModel.switch(MessageSetting.EMAIL_NEWS).checked).isFalse()
        assertThat(viewModel.uiState.value.messageSaveFailed).isTrue()
    }
}
