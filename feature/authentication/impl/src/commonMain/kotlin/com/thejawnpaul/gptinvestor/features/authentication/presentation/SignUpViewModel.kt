package com.thejawnpaul.gptinvestor.features.authentication.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.platform.EmailAppOpener
import com.thejawnpaul.gptinvestor.core.platform.PlatformContext
import com.thejawnpaul.gptinvestor.core.session.SessionKind
import com.thejawnpaul.gptinvestor.core.session.SessionKindProvider
import com.thejawnpaul.gptinvestor.core.utility.LegalUrls
import com.thejawnpaul.gptinvestor.features.authentication.GuestSessionStarter
import com.thejawnpaul.gptinvestor.features.authentication.domain.AuthenticationRepository
import com.thejawnpaul.gptinvestor.features.authentication.domain.EmailAlreadyExistsException
import com.thejawnpaul.gptinvestor.features.authentication.domain.EmailNotVerifiedException
import com.thejawnpaul.gptinvestor.features.authentication.domain.InvalidCredentialsException
import com.thejawnpaul.gptinvestor.features.authentication.domain.ResendRateLimitedException
import com.thejawnpaul.gptinvestor.features.authentication.domain.VerificationResendReason
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided

@KoinViewModel
internal class SignUpViewModel(
    private val authRepository: AuthenticationRepository,
    @Provided private val analyticsLogger: AnalyticsLogger,
    private val emailAppOpener: EmailAppOpener,
    @Provided private val guestSessionStarter: GuestSessionStarter,
    @Provided sessionKindProvider: SessionKindProvider
) : ViewModel() {
    private val _signUpUiState = MutableStateFlow(SignUpUiState())
    val signUpUiState = _signUpUiState.asStateFlow()

    private val _actions = MutableSharedFlow<SignUpUiAction>()
    val actions get() = _actions

    private val showStockPick = viewModelScope.async {
        sessionKindProvider.sessionKind.first() != SessionKind.Guest
    }

    private var signedUpCredentials: EmailCredentials? = null
    private var resendCountdownJob: Job? = null

    init {
        sessionKindProvider.sessionKind.onEach { kind ->
            _signUpUiState.update { it.copy(showGuest = kind != SessionKind.Guest) }
        }.launchIn(viewModelScope)
    }

    fun handleEvent(event: SignUpUiEvent) {
        when (event) {
            is SignUpUiEvent.EmailChanged -> {
                _signUpUiState.update {
                    it.copy(email = event.email).validated(SignUpField.Email)
                }
            }

            SignUpUiEvent.GoBack -> {
                handleAction(action = SignUpUiAction.OnGoBack)
            }

            SignUpUiEvent.GoToLogin -> {
                handleAction(action = SignUpUiAction.OnGoToLogin)
            }

            is SignUpUiEvent.NameChanged -> {
                _signUpUiState.update {
                    it.copy(name = event.name).validated(SignUpField.Name)
                }
            }

            is SignUpUiEvent.PasswordChanged -> {
                _signUpUiState.update {
                    it.copy(password = event.password).validated(SignUpField.Password)
                }
            }

            SignUpUiEvent.SignUpClick -> {
                if (_signUpUiState.value.loadingMethod != null) return
                analyticsLogger.logEvent(eventName = "sign-up-button-clicked", params = mapOf())
                val invalidFields = SignUpField.entries.filter { _signUpUiState.value.isInvalid(it) }
                if (invalidFields.isEmpty()) {
                    signUpWithEmailAndPassword()
                } else {
                    _signUpUiState.update { state ->
                        SignUpField.entries.fold(state) { acc, field -> acc.withError(field, field in invalidFields) }
                    }
                    handleAction(action = SignUpUiAction.InvalidSubmit(firstInvalid = invalidFields.first()))
                }
            }

            is SignUpUiEvent.SignUpWithGoogle -> {
                analyticsLogger.logEvent(eventName = "google-sign-up-button-clicked", params = mapOf())
                signUpWithGoogle(event.platformContext)
            }
            SignUpUiEvent.SingUpWithApple -> {
                analyticsLogger.logEvent(eventName = "apple-sign-up-button-clicked", params = mapOf())
                signUpWithApple()
            }

            SignUpUiEvent.ResendVerificationClick -> resendVerificationEmail()

            SignUpUiEvent.OpenEmailAppClick -> openEmailApp()

            SignUpUiEvent.ContinueToLoginClick -> {
                val email = _signUpUiState.value.verifyEmail?.email ?: return
                continueToLogin(email)
            }

            SignUpUiEvent.ContinueAsGuest -> {
                if (_signUpUiState.value.loadingMethod != null) return
                analyticsLogger.logEvent(eventName = "guest-login-clicked", params = mapOf())
                startGuestSession()
            }

            SignUpUiEvent.GoToEmail -> {
                analyticsLogger.logEvent(eventName = "email-sign-up-clicked", params = mapOf())
                handleAction(action = SignUpUiAction.OnGoToEmailSignUp)
            }

            SignUpUiEvent.OpenTerms -> handleAction(action = SignUpUiAction.OpenUrl(LegalUrls.TERMS))

            SignUpUiEvent.OpenPrivacyPolicy -> handleAction(action = SignUpUiAction.OpenUrl(LegalUrls.PRIVACY_POLICY))
        }
    }

    private fun startGuestSession() {
        _signUpUiState.update { it.copy(loadingMethod = AuthMethod.Guest) }
        viewModelScope.launch {
            guestSessionStarter.start().onSuccess {
                _signUpUiState.update { it.copy(loadingMethod = null) }
                _actions.emit(SignUpUiAction.OnGuestSessionStarted)
            }.onFailure { failure ->
                _signUpUiState.update { it.copy(loadingMethod = null) }
                _actions.emit(SignUpUiAction.OnShowToast(failure.message.toString()))
            }
        }
    }

    private fun signUpWithEmailAndPassword() {
        val email = _signUpUiState.value.email.trim()
        val password = _signUpUiState.value.password
        val name = _signUpUiState.value.name
        _signUpUiState.update {
            it.copy(
                loadingMethod = AuthMethod.Email,
                showEmailConflictPrompt = false,
                accountBlock = null
            )
        }

        viewModelScope.launch {
            authRepository.signUpWithEmailAndPassword(
                email = email,
                password = password,
                name = name
            ).onSuccess {
                signedUpCredentials = EmailCredentials(email = email, password = password)
                _signUpUiState.update {
                    it.copy(
                        loadingMethod = null,
                        verifyEmail = VerifyEmailUiState(email = email, canOpenEmailApp = emailAppOpener.canOpen(email))
                    )
                }
                handleAction(action = SignUpUiAction.OnAccountCreated)
                analyticsLogger.logEvent(
                    eventName = EVENT_VERIFY_EMAIL_PROMPT_SHOWN,
                    params = mapOf(PARAM_SOURCE to SOURCE_SIGN_UP)
                )
            }.onFailure { failure ->
                _signUpUiState.update {
                    it.copy(
                        loadingMethod = null
                    )
                }
                if (failure is EmailAlreadyExistsException) {
                    _signUpUiState.update { it.copy(showEmailConflictPrompt = true) }
                } else {
                    handleAction(action = SignUpUiAction.OnShowToast(failure.message.toString()))
                }
            }
        }
    }

    private fun signUpWithGoogle(platformContext: PlatformContext) {
        _signUpUiState.update {
            it.copy(
                loadingMethod = AuthMethod.Google,
                accountBlock = null
            )
        }
        viewModelScope.launch {
            authRepository.signUpWithGoogle(platformContext).onSuccess {
                _signUpUiState.update {
                    it.copy(
                        loadingMethod = null
                    )
                }
                handleAction(action = SignUpUiAction.OnShowToast("Sign up Success"))
                goToSignedIn()
            }.onFailure { failure ->
                _signUpUiState.update {
                    it.copy(
                        loadingMethod = null,
                        accountBlock = failure.toAccountBlock()
                    )
                }
                if (failure.toAccountBlock() == null) {
                    handleAction(action = SignUpUiAction.OnShowToast(failure.message.toString()))
                }
            }
        }
    }

    private fun signUpWithApple() {
        _signUpUiState.update {
            it.copy(
                loadingMethod = AuthMethod.Apple,
                accountBlock = null
            )
        }
        viewModelScope.launch {
            authRepository.signUpWithApple().onSuccess {
                _signUpUiState.update {
                    it.copy(
                        loadingMethod = null
                    )
                }
                handleAction(action = SignUpUiAction.OnShowToast("Sign up Success"))
                goToSignedIn()
            }.onFailure { failure ->
                _signUpUiState.update {
                    it.copy(
                        loadingMethod = null,
                        accountBlock = failure.toAccountBlock()
                    )
                }
                if (failure.toAccountBlock() == null) {
                    handleAction(action = SignUpUiAction.OnShowToast(failure.message.toString()))
                }
            }
        }
    }

    private fun resendVerificationEmail() {
        val credentials = signedUpCredentials ?: return
        val verifyEmail = _signUpUiState.value.verifyEmail ?: return
        if (!verifyEmail.isResendEnabled) return
        _signUpUiState.update { state ->
            state.copy(verifyEmail = state.verifyEmail?.copy(resending = true), accountBlock = null)
        }
        viewModelScope.launch {
            authRepository.resendVerificationEmail(email = credentials.email, password = credentials.password)
                .onSuccess { result ->
                    logResendClicked(reason = result.reason.id)
                    if (result.reason == VerificationResendReason.AlreadyVerified) {
                        logIn(credentials)
                        return@onSuccess
                    }
                    _signUpUiState.update { state -> state.copy(verifyEmail = state.verifyEmail?.afterResend(result)) }
                    val retryAfter = result.retryAfterSeconds ?: 0
                    if (retryAfter > 0) startResendCountdown(retryAfter)
                }.onFailure { failure ->
                    logResendClicked(reason = failure.resendFailureReason())
                    if (failure is ResendRateLimitedException) {
                        val limited =
                            _signUpUiState.value.verifyEmail?.afterResendRateLimited(failure) ?: return@onFailure
                        _signUpUiState.update { it.copy(verifyEmail = limited) }
                        startResendCountdown(limited.resendSecondsLeft)
                        return@onFailure
                    }
                    _signUpUiState.update { state ->
                        state.copy(
                            verifyEmail = state.verifyEmail?.copy(resending = false),
                            accountBlock = failure.toAccountBlock()
                        )
                    }
                    when {
                        failure is InvalidCredentialsException -> {
                            continueToLogin(credentials.email)
                        }

                        failure.toAccountBlock() == null -> {
                            handleAction(action = SignUpUiAction.OnShowToast(failure.message.toString()))
                        }
                    }
                }
        }
    }

    private fun logIn(credentials: EmailCredentials) {
        viewModelScope.launch {
            authRepository.loginWithEmailAndPassword(email = credentials.email, password = credentials.password)
                .onSuccess {
                    _signUpUiState.update { state ->
                        state.copy(verifyEmail = state.verifyEmail?.copy(resending = false))
                    }
                    goToSignedIn()
                }.onFailure { failure ->
                    _signUpUiState.update { state ->
                        state.copy(
                            verifyEmail = state.verifyEmail?.copy(resending = false),
                            accountBlock = failure.toAccountBlock()
                        )
                    }
                    when {
                        failure is InvalidCredentialsException || failure is EmailNotVerifiedException -> {
                            continueToLogin(credentials.email)
                        }

                        failure.toAccountBlock() == null -> {
                            handleAction(action = SignUpUiAction.OnShowToast(failure.message.toString()))
                        }
                    }
                }
        }
    }

    private fun startResendCountdown(seconds: Long) {
        resendCountdownJob?.cancel()
        resendCountdownJob = viewModelScope.launchResendCountdown(seconds) { secondsLeft ->
            _signUpUiState.update { state ->
                state.copy(verifyEmail = state.verifyEmail?.copy(resendSecondsLeft = secondsLeft))
            }
        }
    }

    private fun openEmailApp() {
        val verifyEmail = _signUpUiState.value.verifyEmail ?: return
        analyticsLogger.logEvent(
            eventName = EVENT_OPEN_EMAIL_APP_CLICKED,
            params = mapOf(PARAM_SOURCE to SOURCE_SIGN_UP)
        )
        if (!emailAppOpener.open(verifyEmail.email)) {
            _signUpUiState.update { state ->
                state.copy(verifyEmail = state.verifyEmail?.copy(canOpenEmailApp = false))
            }
        }
    }

    private fun logResendClicked(reason: String) {
        analyticsLogger.logEvent(
            eventName = EVENT_VERIFY_EMAIL_RESEND_CLICKED,
            params = mapOf(PARAM_REASON to reason, PARAM_SOURCE to SOURCE_SIGN_UP)
        )
    }

    private fun continueToLogin(email: String) {
        viewModelScope.launch {
            _actions.emit(SignUpUiAction.OnContinueToLogin(email = email, signUp = showStockPick.await()))
        }
    }

    private fun goToSignedIn() {
        viewModelScope.launch {
            _actions.emit(if (showStockPick.await()) SignUpUiAction.OnGoToStockPick else SignUpUiAction.OnGoToHome)
        }
    }

    private fun handleAction(action: SignUpUiAction) {
        viewModelScope.launch {
            _actions.emit(action)
        }
    }
}

private const val MIN_PASSWORD_LENGTH = 8

internal data class SignUpUiState(
    val email: String = "",
    val password: String = "",
    val name: String = "",
    val loadingMethod: AuthMethod? = null,
    val showEmailConflictPrompt: Boolean = false,
    val verifyEmail: VerifyEmailUiState? = null,
    val accountBlock: AccountBlock? = null,
    val nameError: Boolean = false,
    val emailError: Boolean = false,
    val passwordError: Boolean = false,
    val showGuest: Boolean = false
) {
    val isSignUpEnabled: Boolean
        get() = SignUpField.entries.none { isInvalid(it) } && isAvailable(AuthMethod.Email)

    val isGoogleEnabled: Boolean
        get() = isAvailable(AuthMethod.Google)

    val isAppleEnabled: Boolean
        get() = isAvailable(AuthMethod.Apple)

    val isGuestEnabled: Boolean
        get() = isAvailable(AuthMethod.Guest)

    private fun isAvailable(method: AuthMethod): Boolean = loadingMethod == null || loadingMethod == method
}

internal enum class SignUpField { Name, Email, Password }

private fun SignUpUiState.isInvalid(field: SignUpField): Boolean = when (field) {
    SignUpField.Name -> name.isBlank()
    SignUpField.Email -> !isValidEmail(email)
    SignUpField.Password -> password.length < MIN_PASSWORD_LENGTH
}

private fun SignUpUiState.validated(field: SignUpField): SignUpUiState = withError(field, isInvalid(field))

private fun SignUpUiState.withError(field: SignUpField, error: Boolean): SignUpUiState = when (field) {
    SignUpField.Name -> copy(nameError = error)
    SignUpField.Email -> copy(emailError = error)
    SignUpField.Password -> copy(passwordError = error)
}

internal sealed interface SignUpUiEvent {
    data class EmailChanged(val email: String) : SignUpUiEvent
    data class PasswordChanged(val password: String) : SignUpUiEvent
    data class NameChanged(val name: String) : SignUpUiEvent
    data object SignUpClick : SignUpUiEvent
    data object GoBack : SignUpUiEvent
    data object GoToLogin : SignUpUiEvent
    data class SignUpWithGoogle(val platformContext: PlatformContext) : SignUpUiEvent
    data object SingUpWithApple : SignUpUiEvent
    data object ResendVerificationClick : SignUpUiEvent
    data object OpenEmailAppClick : SignUpUiEvent
    data object ContinueToLoginClick : SignUpUiEvent
    data object ContinueAsGuest : SignUpUiEvent
    data object GoToEmail : SignUpUiEvent
    data object OpenTerms : SignUpUiEvent
    data object OpenPrivacyPolicy : SignUpUiEvent
}

internal sealed interface SignUpUiAction {
    data class OnShowToast(val message: String) : SignUpUiAction
    data object OnGoToLogin : SignUpUiAction
    data class OnContinueToLogin(val email: String, val signUp: Boolean) : SignUpUiAction
    data object OnAccountCreated : SignUpUiAction
    data object OnGoBack : SignUpUiAction
    data object OnGoToHome : SignUpUiAction
    data object OnGoToStockPick : SignUpUiAction
    data object OnGuestSessionStarted : SignUpUiAction
    data object OnGoToEmailSignUp : SignUpUiAction
    data class OpenUrl(val url: String) : SignUpUiAction
    data class InvalidSubmit(val firstInvalid: SignUpField) : SignUpUiAction
}
