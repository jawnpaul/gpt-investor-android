package com.thejawnpaul.gptinvestor.features.authentication.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.authentication.Res
import com.thejawnpaul.gptinvestor.authentication.guest_session_started
import com.thejawnpaul.gptinvestor.core.utility.LegalUrls
import com.thejawnpaul.gptinvestor.features.authentication.domain.AuthenticationRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided

@KoinViewModel
internal class DefaultAuthenticationViewModel(
    private val authRepository: AuthenticationRepository,
    @Provided private val analyticsLogger: AnalyticsLogger
) : ViewModel() {

    private val _loading: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val loading = _loading.asStateFlow()

    private val _actions = MutableSharedFlow<DefaultAuthenticationAction>()
    val actions get() = _actions

    fun handleEvent(event: DefaultAuthenticationEvent) {
        when (event) {
            DefaultAuthenticationEvent.GuestLogin -> {
                analyticsLogger.logEvent(eventName = "guest-login-clicked", params = mapOf())
                guestLogin()
            }

            DefaultAuthenticationEvent.SignUp -> {
                analyticsLogger.logEvent(eventName = "sign-up-clicked", params = mapOf())
                handleAction(action = DefaultAuthenticationAction.OnGoToSignUp)
            }

            DefaultAuthenticationEvent.OpenTerms -> {
                handleAction(action = DefaultAuthenticationAction.OpenUrl(LegalUrls.TERMS))
            }

            DefaultAuthenticationEvent.OpenPrivacyPolicy -> {
                handleAction(action = DefaultAuthenticationAction.OpenUrl(LegalUrls.PRIVACY_POLICY))
            }
        }
    }

    private fun guestLogin() {
        _loading.update { true }
        viewModelScope.launch {
            authRepository.guestLogin().onSuccess {
                _loading.update { false }
                _actions.emit(DefaultAuthenticationAction.ShowToast(getString(Res.string.guest_session_started)))
                handleAction(action = DefaultAuthenticationAction.OnGoToHome)
            }.onFailure { failure ->
                _loading.update { false }
                _actions.emit(DefaultAuthenticationAction.ShowToast(failure.message.toString()))
            }
        }
    }

    private fun handleAction(action: DefaultAuthenticationAction) {
        viewModelScope.launch {
            _actions.emit(action)
        }
    }
}

internal sealed interface DefaultAuthenticationEvent {
    data object GuestLogin : DefaultAuthenticationEvent
    data object SignUp : DefaultAuthenticationEvent
    data object OpenTerms : DefaultAuthenticationEvent
    data object OpenPrivacyPolicy : DefaultAuthenticationEvent
}

internal sealed interface DefaultAuthenticationAction {
    data class ShowToast(val message: String) : DefaultAuthenticationAction
    data object OnGoToHome : DefaultAuthenticationAction
    data object OnGoToSignUp : DefaultAuthenticationAction
    data class OpenUrl(val url: String) : DefaultAuthenticationAction
}
