package com.thejawnpaul.gptinvestor.features.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.features.authentication.domain.AuthenticationRepository
import com.thejawnpaul.gptinvestor.features.settings.data.remote.model.TIER_PREMIUM
import com.thejawnpaul.gptinvestor.features.settings.data.remote.model.UpdateUserSettingsRequest
import com.thejawnpaul.gptinvestor.features.settings.data.remote.model.UserSettingsResponse
import com.thejawnpaul.gptinvestor.features.settings.data.remote.model.currentTimezoneSettings
import com.thejawnpaul.gptinvestor.features.settings.domain.SettingsRepository
import com.thejawnpaul.gptinvestor.features.settings.presentation.state.MessageSetting
import com.thejawnpaul.gptinvestor.features.settings.presentation.state.MessageSwitch
import com.thejawnpaul.gptinvestor.features.settings.presentation.state.SettingsView
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided

@KoinViewModel
class SettingsViewModel(
    private val authenticationRepository: AuthenticationRepository,
    private val settingsRepository: SettingsRepository,
    @Provided private val analyticsLogger: AnalyticsLogger
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsView())
    val uiState get() = _uiState

    private val _actions = MutableSharedFlow<SettingsAction>()
    val actions get() = _actions

    private var loading: Job? = null

    init {
        loadSettings()
    }

    private fun loadSettings() {
        if (loading?.isActive == true) return
        loading = viewModelScope.launch {
            settingsRepository.getUserSettings()
                .onSuccess { settings ->
                    _uiState.update {
                        it.copy(
                            isPremium = settings.tier == TIER_PREMIUM,
                            digestDeliveryHour = settings.digestDeliveryHour,
                            digestDeliveryHourLabel = settings.digestDeliveryHour?.let(::formatHour),
                            isDigestDeliveryHourDefault = settings.digestDeliveryHourIsDefault == true,
                            messages = MessageSetting.entries.associateWith { setting -> settings.switch(setting) },
                            messagesLoadFailed = false
                        )
                    }
                }
                .onFailure { _uiState.update { it.copy(messagesLoadFailed = true) } }
        }
    }

    private fun setMessageSetting(setting: MessageSetting, enabled: Boolean) {
        val current = _uiState.value.messages.getValue(setting)
        if (!current.enabled) return
        showSwitch(setting, current.copy(enabled = false, saveFailed = false))
        viewModelScope.launch {
            settingsRepository.updateUserSettings(setting.request(enabled))
                .onSuccess { settings ->
                    showSwitch(setting, settings.switch(setting))
                    analyticsLogger.logEvent(
                        eventName = EVENT_MESSAGE_SETTING_CHANGED,
                        params = mapOf("setting" to setting.analyticsName, "enabled" to enabled)
                    )
                }
                .onFailure { showSwitch(setting, current.copy(saveFailed = true)) }
        }
    }

    private fun showSwitch(setting: MessageSetting, switch: MessageSwitch) {
        _uiState.update { it.copy(messages = it.messages + (setting to switch)) }
    }

    private fun updateDigestTime(hour: Int) {
        _uiState.update { it.copy(showTimePicker = false) }
        viewModelScope.launch {
            settingsRepository.updateUserSettings(
                currentTimezoneSettings().copy(digestDeliveryHour = hour)
            ).onSuccess { settings ->
                _uiState.update {
                    it.copy(
                        digestDeliveryHour = settings.digestDeliveryHour,
                        digestDeliveryHourLabel = settings.digestDeliveryHour?.let(::formatHour),
                        isDigestDeliveryHourDefault = settings.digestDeliveryHourIsDefault == true
                    )
                }
            }
        }
    }

    private fun formatHour(hour: Int): String = "${hour.toString().padStart(2, '0')}:00"

    private fun deleteAccount() {
        _uiState.update { it.copy(showDeleteDialog = false) }
        viewModelScope.launch {
            authenticationRepository.deleteAccount()
        }
    }

    fun handleEvent(event: SettingsEvent) {
        when (event) {
            SettingsEvent.DeleteAccount -> deleteAccount()
            is SettingsEvent.UpdateDigestTime -> updateDigestTime(event.hour)
            SettingsEvent.ShowDeleteDialog -> _uiState.update { it.copy(showDeleteDialog = true) }
            SettingsEvent.DismissDeleteDialog -> _uiState.update { it.copy(showDeleteDialog = false) }
            SettingsEvent.ShowTimePicker -> _uiState.update { it.copy(showTimePicker = true) }
            SettingsEvent.DismissTimePicker -> _uiState.update { it.copy(showTimePicker = false) }
            SettingsEvent.RetryLoad -> loadSettings()
            is SettingsEvent.SetMessageSetting -> setMessageSetting(event.setting, event.enabled)
        }
    }

    fun processAction(action: SettingsAction) {
        viewModelScope.launch {
            _actions.emit(action)
        }
    }
}

sealed interface SettingsEvent {
    data object DeleteAccount : SettingsEvent
    data class UpdateDigestTime(val hour: Int) : SettingsEvent
    data object ShowDeleteDialog : SettingsEvent
    data object DismissDeleteDialog : SettingsEvent
    data object ShowTimePicker : SettingsEvent
    data object DismissTimePicker : SettingsEvent
    data object RetryLoad : SettingsEvent
    data class SetMessageSetting(val setting: MessageSetting, val enabled: Boolean) : SettingsEvent
}

const val EVENT_MESSAGE_SETTING_CHANGED = "message-setting-changed"

private fun UserSettingsResponse.switch(setting: MessageSetting): MessageSwitch {
    val value = when (setting) {
        MessageSetting.PUSH_NEWS -> notifPushMarketing
        MessageSetting.PUSH_REMINDERS -> notifPushReminder
        MessageSetting.EMAIL_NEWS -> notifEmailMarketing
        MessageSetting.EMAIL_REMINDERS -> notifEmailReminder
    }
    return MessageSwitch(checked = value != false, enabled = true)
}

private fun MessageSetting.request(enabled: Boolean): UpdateUserSettingsRequest = when (this) {
    MessageSetting.PUSH_NEWS -> UpdateUserSettingsRequest(notifPushMarketing = enabled)
    MessageSetting.PUSH_REMINDERS -> UpdateUserSettingsRequest(notifPushReminder = enabled)
    MessageSetting.EMAIL_NEWS -> UpdateUserSettingsRequest(notifEmailMarketing = enabled)
    MessageSetting.EMAIL_REMINDERS -> UpdateUserSettingsRequest(notifEmailReminder = enabled)
}

sealed interface SettingsAction {
    data object OnGoBack : SettingsAction
}
