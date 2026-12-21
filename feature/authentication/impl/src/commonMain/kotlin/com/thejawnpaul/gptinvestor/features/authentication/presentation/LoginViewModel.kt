package com.thejawnpaul.gptinvestor.features.authentication.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.platform.EmailAppOpener
import com.thejawnpaul.gptinvestor.core.platform.PlatformContext
import com.thejawnpaul.gptinvestor.features.authentication.domain.AuthenticationRepository
import com.thejawnpaul.gptinvestor.features.authentication.domain.EmailNotVerifiedException
import com.thejawnpaul.gptinvestor.features.authentication.domain.InvalidCredentialsException
import com.thejawnpaul.gptinvestor.features.authentication.domain.ResendRateLimitedException
import com.thejawnpaul.gptinvestor.features.authentication.domain.VerificationResendReason
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided

@KoinViewModel
internal class LoginViewModel(
    private val authRepository: AuthenticationRepository,
    @Provided private val analyticsLogger: AnalyticsLogger,
    private val emailAppOpener: EmailAppOpener,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _loginUiState = MutableStateFlow(
        LoginUiState(email = savedStateHandle.get<String>(LOGIN_EMAIL_ARG).orEmpty())
    )
    val loginUiState = _loginUiState.asStateFlow()

    private val _actions = MutableSharedFlow<LoginUiAction>()
    val actions get() = _actions

    private val signedInAction = if (savedStateHandle.get<Boolean>(LOGIN_SIGN_UP_ARG) == true) {
        LoginUiAction.OnGoToStockPick
    } else {
        LoginUiAction.OnGoToHome
    }

    private var unverifiedCredentials: EmailCredentials? = null
    private var resendCountdownJob: Job? = null
    private var resendJob: Job? = null

    fun handleEvent(event: LoginUiEvent) {
        when (event) {
            is LoginUiEvent.EmailChanged -> {
                if (event.email.trim() != unverifiedCredentials?.email) clearVerifyEmail()
                _loginUiState.update {
                    it.copy(email = event.email, showInvalidCredentials = false).validated(LoginField.Email)
                }
            }

            is LoginUiEvent.PasswordChanged -> {
                _loginUiState.update {
                    it.copy(password = event.password, showInvalidCredentials = false).validated(LoginField.Password)
                }
            }

            LoginUiEvent.LoginClick -> {
                if (_loginUiState.value.loadingMethod != null) return
                analyticsLogger.logEvent(eventName = "login-button-clicked", params = mapOf())
                val invalidFields = LoginField.entries.filter { _loginUiState.value.isInvalid(it) }
                if (invalidFields.isEmpty()) {
                    loginWithEmailAndPassword()
                } else {
                    _loginUiState.update { state ->
                        LoginField.entries.fold(state) { acc, field -> acc.withError(field, field in invalidFields) }
                    }
                    handleAction(action = LoginUiAction.InvalidSubmit(firstInvalid = invalidFields.first()))
                }
            }

            LoginUiEvent.ForgotPasswordClick -> {
                analyticsLogger.logEvent(eventName = "forgot-password-clicked", params = mapOf())
                handleAction(action = LoginUiAction.OnGoToForgotPassword(email = _loginUiState.value.email.trim()))
            }

            is LoginUiEvent.LoginWithGoogle -> {
                analyticsLogger.logEvent(eventName = "google-login-button-clicked", params = mapOf())
                loginWithGoogle(event.platformContext)
            }

            LoginUiEvent.LoginWithApple -> {
                analyticsLogger.logEvent(eventName = "apple-login-button-clicked", params = mapOf())
                loginWithApple()
            }

            LoginUiEvent.GoBack -> {
                handleAction(action = LoginUiAction.OnGoBack)
            }

            LoginUiEvent.GoToSignUp -> {
                handleAction(action = LoginUiAction.OnGoToSignUp)
            }

            LoginUiEvent.ResendVerificationClick -> resendVerificationEmail()

            LoginUiEvent.OpenEmailAppClick -> openEmailApp()
        }
    }

    private fun handleAction(action: LoginUiAction) {
        viewModelScope.launch {
            _actions.emit(action)
        }
    }

    private fun loginWithEmailAndPassword(
        credentials: EmailCredentials = EmailCredentials(
            email = _loginUiState.value.email.trim(),
            password = _loginUiState.value.password
        )
    ) {
        clearVerifyEmail()
        _loginUiState.update {
            it.copy(
                loadingMethod = AuthMethod.Email,
                accountBlock = null,
                showInvalidCredentials = false
            )
        }
        viewModelScope.launch {
            authRepository.loginWithEmailAndPassword(
                email = credentials.email,
                password = credentials.password
            ).onSuccess {
                _loginUiState.update { it.copy(loadingMethod = null) }
                handleAction(action = LoginUiAction.OnShowToast("Login Success"))
                handleAction(action = signedInAction)
            }.onFailure { failure ->
                _loginUiState.update { it.copy(loadingMethod = null) }
                when (failure) {
                    is EmailNotVerifiedException -> showVerifyEmail(credentials)
                    is InvalidCredentialsException -> _loginUiState.update { it.copy(showInvalidCredentials = true) }
                    else -> showFailure(failure)
                }
            }
        }
    }

    private fun showVerifyEmail(credentials: EmailCredentials) {
        unverifiedCredentials = credentials
        _loginUiState.update {
            it.copy(
                verifyEmail = VerifyEmailUiState(
                    email = credentials.email,
                    canOpenEmailApp = emailAppOpener.canOpen(credentials.email)
                )
            )
        }
        analyticsLogger.logEvent(
            eventName = EVENT_VERIFY_EMAIL_PROMPT_SHOWN,
            params = mapOf(
                PARAM_SOURCE to SOURCE_LOGIN
            )
        )
    }

    private fun resendVerificationEmail() {
        val credentials = unverifiedCredentials ?: return
        val verifyEmail = _loginUiState.value.verifyEmail ?: return
        if (!verifyEmail.isResendEnabled) return
        _loginUiState.update { state -> state.copy(verifyEmail = state.verifyEmail?.copy(resending = true)) }
        resendJob = viewModelScope.launch {
            authRepository.resendVerificationEmail(email = credentials.email, password = credentials.password)
                .onSuccess { result ->
                    logResendClicked(reason = result.reason.id)
                    if (result.reason == VerificationResendReason.AlreadyVerified) {
                        loginWithEmailAndPassword(credentials)
                        return@onSuccess
                    }
                    _loginUiState.update { state -> state.copy(verifyEmail = state.verifyEmail?.afterResend(result)) }
                    val retryAfter = result.retryAfterSeconds ?: 0
                    if (retryAfter > 0) startResendCountdown(retryAfter)
                }.onFailure { failure ->
                    logResendClicked(reason = failure.resendFailureReason())
                    when (failure) {
                        is InvalidCredentialsException -> {
                            clearVerifyEmail()
                            _loginUiState.update { it.copy(showInvalidCredentials = true) }
                        }

                        is ResendRateLimitedException -> showResendRateLimited(failure)

                        else -> {
                            _loginUiState.update { state ->
                                state.copy(verifyEmail = state.verifyEmail?.copy(resending = false))
                            }
                            showFailure(failure)
                        }
                    }
                }
        }
    }

    private fun showResendRateLimited(failure: ResendRateLimitedException) {
        val verifyEmail = _loginUiState.value.verifyEmail?.afterResendRateLimited(failure) ?: return
        _loginUiState.update { it.copy(verifyEmail = verifyEmail) }
        startResendCountdown(verifyEmail.resendSecondsLeft)
    }

    private fun clearVerifyEmail() {
        resendJob?.cancel()
        resendCountdownJob?.cancel()
        unverifiedCredentials = null
        _loginUiState.update { it.copy(verifyEmail = null) }
    }

    private fun startResendCountdown(seconds: Long) {
        resendCountdownJob?.cancel()
        resendCountdownJob = viewModelScope.launchResendCountdown(seconds) { secondsLeft ->
            _loginUiState.update { state ->
                state.copy(verifyEmail = state.verifyEmail?.copy(resendSecondsLeft = secondsLeft))
            }
        }
    }

    private fun openEmailApp() {
        val verifyEmail = _loginUiState.value.verifyEmail ?: return
        analyticsLogger.logEvent(eventName = EVENT_OPEN_EMAIL_APP_CLICKED, params = mapOf(PARAM_SOURCE to SOURCE_LOGIN))
        if (!emailAppOpener.open(verifyEmail.email)) {
            _loginUiState.update { state -> state.copy(verifyEmail = state.verifyEmail?.copy(canOpenEmailApp = false)) }
        }
    }

    private fun logResendClicked(reason: String) {
        analyticsLogger.logEvent(
            eventName = EVENT_VERIFY_EMAIL_RESEND_CLICKED,
            params = mapOf(PARAM_REASON to reason, PARAM_SOURCE to SOURCE_LOGIN)
        )
    }

    private fun showFailure(failure: Throwable) {
        val block = failure.toAccountBlock()
        if (block != null) {
            clearVerifyEmail()
            _loginUiState.update { it.copy(accountBlock = block) }
        } else {
            handleAction(action = LoginUiAction.OnShowToast(failure.message.toString()))
        }
    }

    private fun loginWithGoogle(platformContext: PlatformContext) {
        _loginUiState.update {
            it.copy(
                loadingMethod = AuthMethod.Google,
                accountBlock = null
            )
        }
        viewModelScope.launch {
            authRepository.loginWithGoogle(platformContext).onSuccess {
                _loginUiState.update { it.copy(loadingMethod = null) }
                handleAction(action = LoginUiAction.OnShowToast("Login Success"))
                handleAction(action = signedInAction)
            }.onFailure { failure ->
                _loginUiState.update { it.copy(loadingMethod = null) }
                showFailure(failure)
            }
        }
    }

    private fun loginWithApple() {
        _loginUiState.update {
            it.copy(
                loadingMethod = AuthMethod.Apple,
                accountBlock = null
            )
        }
        viewModelScope.launch {
            authRepository.loginWithApple().onSuccess {
                _loginUiState.update { it.copy(loadingMethod = null) }
                handleAction(action = LoginUiAction.OnShowToast("Login Success"))
                handleAction(action = signedInAction)
            }.onFailure { failure ->
                _loginUiState.update { it.copy(loadingMethod = null) }
                showFailure(failure)
            }
        }
    }
}

internal data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val loadingMethod: AuthMethod? = null,
    val verifyEmail: VerifyEmailUiState? = null,
    val accountBlock: AccountBlock? = null,
    val showInvalidCredentials: Boolean = false,
    val emailError: Boolean = false,
    val passwordError: Boolean = false
) {
    val isLoginEnabled: Boolean
        get() = LoginField.entries.none { isInvalid(it) } && isAvailable(AuthMethod.Email)

    val isGoogleEnabled: Boolean
        get() = isAvailable(AuthMethod.Google)

    val isAppleEnabled: Boolean
        get() = isAvailable(AuthMethod.Apple)

    private fun isAvailable(method: AuthMethod): Boolean = loadingMethod == null || loadingMethod == method
}

internal const val LOGIN_EMAIL_ARG = "email"
internal const val LOGIN_SIGN_UP_ARG = "signUp"

internal enum class LoginField { Email, Password }

private fun LoginUiState.isInvalid(field: LoginField): Boolean = when (field) {
    LoginField.Email -> !isValidEmail(email)
    LoginField.Password -> password.isBlank()
}

private fun LoginUiState.validated(field: LoginField): LoginUiState = withError(field, isInvalid(field))

private fun LoginUiState.withError(field: LoginField, error: Boolean): LoginUiState = when (field) {
    LoginField.Email -> copy(emailError = error)
    LoginField.Password -> copy(passwordError = error)
}

internal sealed interface LoginUiEvent {
    data class EmailChanged(val email: String) : LoginUiEvent
    data class PasswordChanged(val password: String) : LoginUiEvent
    data object LoginClick : LoginUiEvent
    data class LoginWithGoogle(val platformContext: PlatformContext) : LoginUiEvent
    data object LoginWithApple : LoginUiEvent
    data object GoBack : LoginUiEvent
    data object GoToSignUp : LoginUiEvent
    data object ForgotPasswordClick : LoginUiEvent
    data object ResendVerificationClick : LoginUiEvent
    data object OpenEmailAppClick : LoginUiEvent
}

internal sealed interface LoginUiAction {
    data class OnShowToast(val message: String) : LoginUiAction
    data object OnGoToSignUp : LoginUiAction
    data object OnGoBack : LoginUiAction
    data object OnGoToHome : LoginUiAction
    data object OnGoToStockPick : LoginUiAction
    data class OnGoToForgotPassword(val email: String) : LoginUiAction
    data class InvalidSubmit(val firstInvalid: LoginField) : LoginUiAction
}
