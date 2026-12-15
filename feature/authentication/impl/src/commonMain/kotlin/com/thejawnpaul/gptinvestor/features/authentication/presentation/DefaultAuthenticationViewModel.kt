package com.thejawnpaul.gptinvestor.features.authentication.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided

@KoinViewModel
internal class DefaultAuthenticationViewModel(@Provided private val analyticsLogger: AnalyticsLogger) : ViewModel() {

    private val _actions = MutableSharedFlow<DefaultAuthenticationAction>()
    val actions get() = _actions

    fun handleEvent(event: DefaultAuthenticationEvent) {
        when (event) {
            DefaultAuthenticationEvent.SignUp -> {
                analyticsLogger.logEvent(eventName = "sign-up-clicked", params = mapOf())
                handleAction(action = DefaultAuthenticationAction.OnGoToSignUp)
            }

            DefaultAuthenticationEvent.LogIn -> {
                analyticsLogger.logEvent(eventName = "landing-log-in-clicked", params = mapOf())
                handleAction(action = DefaultAuthenticationAction.OnGoToLogin)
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
    data object SignUp : DefaultAuthenticationEvent
    data object LogIn : DefaultAuthenticationEvent
}

internal sealed interface DefaultAuthenticationAction {
    data object OnGoToSignUp : DefaultAuthenticationAction
    data object OnGoToLogin : DefaultAuthenticationAction
}
