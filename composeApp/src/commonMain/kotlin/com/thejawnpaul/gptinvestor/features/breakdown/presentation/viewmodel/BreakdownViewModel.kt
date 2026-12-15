package com.thejawnpaul.gptinvestor.features.breakdown.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.functional.getOrElse
import com.thejawnpaul.gptinvestor.core.functional.onFailure
import com.thejawnpaul.gptinvestor.core.functional.onSuccess
import com.thejawnpaul.gptinvestor.core.session.CapabilityProvider
import com.thejawnpaul.gptinvestor.core.session.SessionKindProvider
import com.thejawnpaul.gptinvestor.core.session.userType
import com.thejawnpaul.gptinvestor.features.authentication.domain.AuthenticationRepository
import com.thejawnpaul.gptinvestor.features.breakdown.domain.usecases.GetBreakdownWaitlistStatusUseCase
import com.thejawnpaul.gptinvestor.features.breakdown.domain.usecases.JoinBreakdownWaitlistUseCase
import com.thejawnpaul.gptinvestor.features.breakdown.presentation.state.BreakdownUiState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided

@KoinViewModel
class BreakdownViewModel(
    private val getWaitlistStatus: GetBreakdownWaitlistStatusUseCase,
    private val joinWaitlist: JoinBreakdownWaitlistUseCase,
    private val capabilityProvider: CapabilityProvider,
    private val sessionKindProvider: SessionKindProvider,
    private val authenticationRepository: AuthenticationRepository,
    @Provided private val analyticsLogger: AnalyticsLogger
) : ViewModel() {

    private val _state = MutableStateFlow(BreakdownUiState())
    val state: StateFlow<BreakdownUiState> = _state.asStateFlow()

    private val _actions = MutableSharedFlow<BreakdownAction>()
    val actions = _actions.asSharedFlow()

    init {
        viewModelScope.launch {
            val canJoinWaitlist = capabilityProvider.capabilities.first().canJoinWaitlist
            _state.update {
                it.copy(
                    isReady = !canJoinWaitlist,
                    canJoinWaitlist = canJoinWaitlist,
                    email = authenticationRepository.currentUser?.email?.takeIf { email -> email.isNotBlank() }
                )
            }
            if (!canJoinWaitlist) {
                logViewed(joined = false)
            } else {
                getWaitlistStatus(Unit) { result ->
                    val joined = result.getOrElse(false)
                    _state.update { it.copy(isReady = true, joined = it.joined || joined) }
                    logViewed(joined = joined)
                }
            }
        }
    }

    fun handleEvent(event: BreakdownEvent) {
        when (event) {
            BreakdownEvent.Join -> join()
            BreakdownEvent.GoBack -> emit(BreakdownAction.GoBack)
        }
    }

    private fun join() {
        val current = _state.value
        if (!current.canJoin) return
        if (!current.canJoinWaitlist) {
            analyticsLogger.logEvent("breakdown-sign-in-tapped", emptyMap())
            emit(BreakdownAction.GoToLogin)
            return
        }
        _state.update { it.copy(joining = true, joinFailed = false) }
        joinWaitlist(Unit) { result ->
            result
                .onSuccess {
                    analyticsLogger.logEvent("breakdown-waitlist-joined", emptyMap())
                    _state.update { it.copy(joining = false, joined = true) }
                }
                .onFailure {
                    _state.update { it.copy(joining = false, joinFailed = true) }
                }
        }
    }

    private fun logViewed(joined: Boolean) {
        viewModelScope.launch {
            analyticsLogger.logEvent(
                eventName = "breakdown-viewed",
                params = mapOf(
                    "user_type" to sessionKindProvider.sessionKind.first().userType,
                    "already_joined" to joined
                )
            )
        }
    }

    private fun emit(action: BreakdownAction) {
        viewModelScope.launch { _actions.emit(action) }
    }
}

sealed interface BreakdownEvent {
    data object Join : BreakdownEvent
    data object GoBack : BreakdownEvent
}

sealed interface BreakdownAction {
    data object GoBack : BreakdownAction
    data object GoToLogin : BreakdownAction
}
