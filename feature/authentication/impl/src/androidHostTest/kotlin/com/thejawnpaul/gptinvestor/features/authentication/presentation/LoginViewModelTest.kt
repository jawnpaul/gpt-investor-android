package com.thejawnpaul.gptinvestor.features.authentication.presentation

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.platform.EmailAppOpener
import com.thejawnpaul.gptinvestor.core.platform.PlatformContext
import com.thejawnpaul.gptinvestor.features.authentication.domain.AccountDisabledException
import com.thejawnpaul.gptinvestor.features.authentication.domain.AuthenticationRepository
import com.thejawnpaul.gptinvestor.features.authentication.domain.EmailNotVerifiedException
import com.thejawnpaul.gptinvestor.features.authentication.domain.InvalidCredentialsException
import com.thejawnpaul.gptinvestor.features.authentication.domain.ResendRateLimitedException
import com.thejawnpaul.gptinvestor.features.authentication.domain.TooManyAttemptsException
import com.thejawnpaul.gptinvestor.features.authentication.domain.VerificationEmailResend
import com.thejawnpaul.gptinvestor.features.authentication.domain.VerificationResendReason
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val authRepository: AuthenticationRepository = mockk()
    private val analyticsLogger: AnalyticsLogger = mockk(relaxed = true)
    private val platformContext: PlatformContext = mockk()
    private val emailAppOpener: EmailAppOpener = mockk {
        every { canOpen(any()) } returns true
        every { open(any()) } returns true
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun buildViewModel(prefilledEmail: String? = null, signUp: Boolean = false) = LoginViewModel(
        authRepository = authRepository,
        analyticsLogger = analyticsLogger,
        emailAppOpener = emailAppOpener,
        savedStateHandle = SavedStateHandle(
            listOfNotNull(prefilledEmail?.let { LOGIN_EMAIL_ARG to it }, LOGIN_SIGN_UP_ARG to signUp).toMap()
        )
    )

    private fun TestScope.unverifiedViewModel(): LoginViewModel {
        coEvery {
            authRepository.loginWithEmailAndPassword(any(), any())
        } returns Result.failure(EmailNotVerifiedException())
        val viewModel = buildViewModel()
        viewModel.fill(email = "ada@example.com", password = "secret")
        viewModel.handleEvent(LoginUiEvent.LoginClick)
        advanceUntilIdle()
        return viewModel
    }

    private fun resendResult(
        reason: VerificationResendReason,
        retryAfterSeconds: Long? = 0,
        message: String? = "message"
    ) = Result.success(VerificationEmailResend(reason, retryAfterSeconds, message))

    private fun LoginViewModel.fill(email: String, password: String) {
        handleEvent(LoginUiEvent.EmailChanged(email))
        handleEvent(LoginUiEvent.PasswordChanged(password))
    }

    @Test
    fun `invalid submit sets errors and does not call the repository`() = runTest {
        val viewModel = buildViewModel()

        viewModel.actions.test {
            viewModel.handleEvent(LoginUiEvent.LoginClick)
            assertThat(awaitItem()).isEqualTo(LoginUiAction.InvalidSubmit(firstInvalid = LoginField.Email))
        }

        val state = viewModel.loginUiState.value
        assertThat(state.emailError).isTrue()
        assertThat(state.passwordError).isTrue()
        verify { analyticsLogger.logEvent(eventName = "login-button-clicked", params = mapOf()) }
        coVerify(exactly = 0) { authRepository.loginWithEmailAndPassword(any(), any()) }
    }

    @Test
    fun `invalid submit focuses the password when only it is empty`() = runTest {
        val viewModel = buildViewModel()
        viewModel.fill(email = "ada@example.com", password = "")

        viewModel.actions.test {
            viewModel.handleEvent(LoginUiEvent.LoginClick)
            assertThat(awaitItem()).isEqualTo(LoginUiAction.InvalidSubmit(firstInvalid = LoginField.Password))
        }
    }

    @Test
    fun `typing validates the field on every keystroke`() = runTest {
        val viewModel = buildViewModel()

        viewModel.handleEvent(LoginUiEvent.EmailChanged("a"))
        assertThat(viewModel.loginUiState.value.emailError).isTrue()

        viewModel.handleEvent(LoginUiEvent.EmailChanged("a@b.co"))
        assertThat(viewModel.loginUiState.value.emailError).isFalse()
        assertThat(viewModel.loginUiState.value.passwordError).isFalse()
    }

    @Test
    fun `login is enabled only when the email is valid and the password is not blank`() = runTest {
        val viewModel = buildViewModel()
        assertThat(viewModel.loginUiState.value.isLoginEnabled).isFalse()

        viewModel.fill(email = "ada@example", password = "secret")
        assertThat(viewModel.loginUiState.value.isLoginEnabled).isFalse()

        viewModel.handleEvent(LoginUiEvent.EmailChanged("ada@example.com"))
        assertThat(viewModel.loginUiState.value.isLoginEnabled).isTrue()

        viewModel.handleEvent(LoginUiEvent.PasswordChanged(" "))
        assertThat(viewModel.loginUiState.value.isLoginEnabled).isFalse()
    }

    @Test
    fun `valid submit calls the repository with the trimmed email`() = runTest {
        coEvery { authRepository.loginWithEmailAndPassword(any(), any()) } returns Result.success("ok")
        val viewModel = buildViewModel()
        viewModel.fill(email = " ada@example.com ", password = "secret")

        viewModel.handleEvent(LoginUiEvent.LoginClick)
        advanceUntilIdle()

        coVerify { authRepository.loginWithEmailAndPassword(email = "ada@example.com", password = "secret") }
        assertThat(viewModel.loginUiState.value.loadingMethod).isNull()
    }

    @Test
    fun `invalid credentials show the inline error without a toast`() = runTest {
        coEvery {
            authRepository.loginWithEmailAndPassword(any(), any())
        } returns Result.failure(InvalidCredentialsException())
        val viewModel = buildViewModel()
        viewModel.fill(email = "ada@example.com", password = "wrong")

        viewModel.actions.test {
            viewModel.handleEvent(LoginUiEvent.LoginClick)
            advanceUntilIdle()
            expectNoEvents()
        }

        val state = viewModel.loginUiState.value
        assertThat(state.showInvalidCredentials).isTrue()
        assertThat(state.loadingMethod).isNull()
    }

    @Test
    fun `editing either field clears the invalid credentials error`() = runTest {
        coEvery {
            authRepository.loginWithEmailAndPassword(any(), any())
        } returns Result.failure(InvalidCredentialsException())
        val viewModel = buildViewModel()
        viewModel.fill(email = "ada@example.com", password = "wrong")
        viewModel.handleEvent(LoginUiEvent.LoginClick)
        advanceUntilIdle()

        viewModel.handleEvent(LoginUiEvent.PasswordChanged("wrong2"))
        assertThat(viewModel.loginUiState.value.showInvalidCredentials).isFalse()

        viewModel.handleEvent(LoginUiEvent.LoginClick)
        advanceUntilIdle()
        viewModel.handleEvent(LoginUiEvent.EmailChanged("ada@example.co"))
        assertThat(viewModel.loginUiState.value.showInvalidCredentials).isFalse()
    }

    @Test
    fun `unverified email shows the verify banner`() = runTest {
        coEvery {
            authRepository.loginWithEmailAndPassword(any(), any())
        } returns Result.failure(EmailNotVerifiedException())
        val viewModel = buildViewModel()
        viewModel.fill(email = "ada@example.com", password = "secret")

        viewModel.handleEvent(LoginUiEvent.LoginClick)
        advanceUntilIdle()

        assertThat(viewModel.loginUiState.value.verifyEmail).isEqualTo(
            VerifyEmailUiState(email = "ada@example.com", canOpenEmailApp = true)
        )
        assertThat(viewModel.loginUiState.value.showInvalidCredentials).isFalse()
        verify { analyticsLogger.logEvent("verify-email-prompt-shown", mapOf("source" to "login")) }
    }

    @Test
    fun `the email from the route prefills the field`() = runTest {
        val viewModel = buildViewModel(prefilledEmail = "ada@example.com")

        assertThat(viewModel.loginUiState.value.email).isEqualTo("ada@example.com")
        assertThat(viewModel.loginUiState.value.emailError).isFalse()
    }

    @Test
    fun `the open email app button is hidden when no mail app can open`() = runTest {
        every { emailAppOpener.canOpen(any()) } returns false

        val viewModel = unverifiedViewModel()

        assertThat(viewModel.loginUiState.value.verifyEmail?.canOpenEmailApp).isFalse()
    }

    @Test
    fun `open email app logs the tap and hides the button when the app fails to open`() = runTest {
        every { emailAppOpener.open(any()) } returns false
        val viewModel = unverifiedViewModel()

        viewModel.handleEvent(LoginUiEvent.OpenEmailAppClick)

        verify { emailAppOpener.open("ada@example.com") }
        verify { analyticsLogger.logEvent("open-email-app-clicked", mapOf("source" to "login")) }
        assertThat(viewModel.loginUiState.value.verifyEmail?.canOpenEmailApp).isFalse()
    }

    @Test
    fun `resend uses the credentials that got the 403 and counts down retry_after`() = runTest {
        val viewModel = unverifiedViewModel()
        viewModel.handleEvent(LoginUiEvent.PasswordChanged("edited"))
        coEvery {
            authRepository.resendVerificationEmail(any(), any())
        } returns resendResult(VerificationResendReason.Sent, retryAfterSeconds = 600, message = "Sent.")

        viewModel.handleEvent(LoginUiEvent.ResendVerificationClick)
        runCurrent()

        coVerify { authRepository.resendVerificationEmail(email = "ada@example.com", password = "secret") }
        verify {
            analyticsLogger.logEvent("verify-email-resend-clicked", mapOf("reason" to "sent", "source" to "login"))
        }
        val verifyEmail = viewModel.loginUiState.value.verifyEmail
        assertThat(verifyEmail?.resendMessage).isEqualTo("Sent.")
        assertThat(verifyEmail?.resendCountdown).isEqualTo("10:00")
        assertThat(verifyEmail?.isResendEnabled).isFalse()

        advanceTimeBy(61_500)
        assertThat(viewModel.loginUiState.value.verifyEmail?.resendCountdown).isEqualTo("8:59")

        advanceUntilIdle()
        assertThat(viewModel.loginUiState.value.verifyEmail?.isResendEnabled).isTrue()
    }

    @Test
    fun `a null retry_after blocks resend for today`() = runTest {
        val viewModel = unverifiedViewModel()
        coEvery {
            authRepository.resendVerificationEmail(any(), any())
        } returns resendResult(VerificationResendReason.DailyLimit, retryAfterSeconds = null)

        viewModel.handleEvent(LoginUiEvent.ResendVerificationClick)
        advanceUntilIdle()

        val verifyEmail = viewModel.loginUiState.value.verifyEmail
        assertThat(verifyEmail?.isResendEnabled).isFalse()
        assertThat(verifyEmail?.resendCountdown).isNull()
    }

    @Test
    fun `a failed send without retry after leaves resend available`() = runTest {
        val viewModel = unverifiedViewModel()
        coEvery {
            authRepository.resendVerificationEmail(any(), any())
        } returns resendResult(VerificationResendReason.Failed, retryAfterSeconds = null)

        viewModel.handleEvent(LoginUiEvent.ResendVerificationClick)
        advanceUntilIdle()

        assertThat(viewModel.loginUiState.value.verifyEmail?.isResendEnabled).isTrue()
    }

    @Test
    fun `already verified logs straight in with the same credentials`() = runTest {
        val viewModel = unverifiedViewModel()
        coEvery {
            authRepository.resendVerificationEmail(any(), any())
        } returns resendResult(VerificationResendReason.AlreadyVerified)
        coEvery { authRepository.loginWithEmailAndPassword(any(), any()) } returns Result.success("ok")

        viewModel.actions.test {
            viewModel.handleEvent(LoginUiEvent.ResendVerificationClick)
            assertThat(awaitItem()).isEqualTo(LoginUiAction.OnShowToast("Login Success"))
            assertThat(awaitItem()).isEqualTo(LoginUiAction.OnGoToHome)
        }
        coVerify(exactly = 2) {
            authRepository.loginWithEmailAndPassword(email = "ada@example.com", password = "secret")
        }
    }

    @Test
    fun `resend with credentials that no longer work sends the user back to the fields`() = runTest {
        val viewModel = unverifiedViewModel()
        coEvery {
            authRepository.resendVerificationEmail(any(), any())
        } returns Result.failure(InvalidCredentialsException())

        viewModel.handleEvent(LoginUiEvent.ResendVerificationClick)
        advanceUntilIdle()

        assertThat(viewModel.loginUiState.value.verifyEmail).isNull()
        assertThat(viewModel.loginUiState.value.showInvalidCredentials).isTrue()
    }

    @Test
    fun `lockout shows the server message inline without marking the fields or a toast`() = runTest {
        coEvery {
            authRepository.loginWithEmailAndPassword(any(), any())
        } returns Result.failure(TooManyAttemptsException("Too many attempts."))
        val viewModel = buildViewModel()
        viewModel.fill(email = "ada@example.com", password = "secret")

        viewModel.actions.test {
            viewModel.handleEvent(LoginUiEvent.LoginClick)
            advanceUntilIdle()
            expectNoEvents()
        }

        val state = viewModel.loginUiState.value
        assertThat(state.accountBlock).isEqualTo(AccountBlock.Lockout("Too many attempts."))
        assertThat(state.showInvalidCredentials).isFalse()
        assertThat(state.emailError).isFalse()
        assertThat(state.passwordError).isFalse()
    }

    @Test
    fun `lockout from resend replaces the verify panel`() = runTest {
        val viewModel = unverifiedViewModel()
        coEvery {
            authRepository.resendVerificationEmail(any(), any())
        } returns Result.failure(TooManyAttemptsException(null))

        viewModel.handleEvent(LoginUiEvent.ResendVerificationClick)
        advanceUntilIdle()

        assertThat(viewModel.loginUiState.value.verifyEmail).isNull()
        assertThat(viewModel.loginUiState.value.accountBlock).isEqualTo(AccountBlock.Lockout(null))
    }

    @Test
    fun `a disabled google account shows inline instead of a toast`() = runTest {
        coEvery {
            authRepository.loginWithGoogle(platformContext)
        } returns Result.failure(AccountDisabledException("This account has been disabled."))
        val viewModel = buildViewModel()

        viewModel.actions.test {
            viewModel.handleEvent(LoginUiEvent.LoginWithGoogle(platformContext))
            advanceUntilIdle()
            expectNoEvents()
        }

        assertThat(viewModel.loginUiState.value.accountBlock)
            .isEqualTo(AccountBlock.Disabled("This account has been disabled."))
    }

    @Test
    fun `a new login attempt clears the verify panel and the inline block`() = runTest {
        val viewModel = unverifiedViewModel()
        val result = CompletableDeferred<Result<String>>()
        coEvery { authRepository.loginWithEmailAndPassword(any(), any()) } coAnswers { result.await() }

        viewModel.handleEvent(LoginUiEvent.LoginClick)
        runCurrent()

        assertThat(viewModel.loginUiState.value.verifyEmail).isNull()
        assertThat(viewModel.loginUiState.value.accountBlock).isNull()
        result.complete(Result.success("ok"))
    }

    @Test
    fun `other failures show a toast`() = runTest {
        coEvery {
            authRepository.loginWithEmailAndPassword(any(), any())
        } returns Result.failure(Exception("Server down"))
        val viewModel = buildViewModel()
        viewModel.fill(email = "ada@example.com", password = "secret")

        viewModel.actions.test {
            viewModel.handleEvent(LoginUiEvent.LoginClick)
            assertThat(awaitItem()).isEqualTo(LoginUiAction.OnShowToast("Server down"))
        }
    }

    @Test
    fun `google login sets the loading method then clears it`() = runTest {
        val result = CompletableDeferred<Result<Unit>>()
        coEvery { authRepository.loginWithGoogle(platformContext) } coAnswers { result.await() }
        val viewModel = buildViewModel()

        viewModel.handleEvent(LoginUiEvent.LoginWithGoogle(platformContext))
        advanceUntilIdle()
        assertThat(viewModel.loginUiState.value.loadingMethod).isEqualTo(AuthMethod.Google)
        assertThat(viewModel.loginUiState.value.isLoginEnabled).isFalse()

        result.complete(Result.success(Unit))
        advanceUntilIdle()
        assertThat(viewModel.loginUiState.value.loadingMethod).isNull()
    }

    @Test
    fun `forgot password opens reset with the typed email`() = runTest {
        val viewModel = buildViewModel()
        viewModel.handleEvent(LoginUiEvent.EmailChanged(" ada@example.com "))

        viewModel.actions.test {
            viewModel.handleEvent(LoginUiEvent.ForgotPasswordClick)
            assertThat(awaitItem()).isEqualTo(LoginUiAction.OnGoToForgotPassword(email = "ada@example.com"))
        }
    }

    @Test
    fun `a resend still running when the user logs in again does not overwrite the new result`() = runTest {
        val viewModel = unverifiedViewModel()
        val staleResend = CompletableDeferred<Result<VerificationEmailResend>>()
        coEvery { authRepository.resendVerificationEmail(any(), any()) } coAnswers { staleResend.await() }

        viewModel.handleEvent(LoginUiEvent.ResendVerificationClick)
        runCurrent()
        viewModel.handleEvent(LoginUiEvent.LoginClick)
        advanceUntilIdle()
        staleResend.complete(Result.failure(InvalidCredentialsException()))
        advanceUntilIdle()

        assertThat(viewModel.loginUiState.value.verifyEmail?.email).isEqualTo("ada@example.com")
        assertThat(viewModel.loginUiState.value.showInvalidCredentials).isFalse()
    }

    @Test
    fun `changing the email hides the panel for the old address`() = runTest {
        val viewModel = unverifiedViewModel()

        viewModel.handleEvent(LoginUiEvent.EmailChanged("ada@example.com "))
        assertThat(viewModel.loginUiState.value.verifyEmail).isNotNull()

        viewModel.handleEvent(LoginUiEvent.EmailChanged("bob@example.com"))
        assertThat(viewModel.loginUiState.value.verifyEmail).isNull()
    }

    @Test
    fun `a per IP resend limit keeps the panel and counts down from retry after`() = runTest {
        val viewModel = unverifiedViewModel()
        coEvery {
            authRepository.resendVerificationEmail(any(), any())
        } returns Result.failure(ResendRateLimitedException(retryAfterSeconds = 90))

        viewModel.handleEvent(LoginUiEvent.ResendVerificationClick)
        runCurrent()

        val verifyEmail = viewModel.loginUiState.value.verifyEmail
        assertThat(viewModel.loginUiState.value.accountBlock).isNull()
        assertThat(verifyEmail?.resendCountdown).isEqualTo("1:30")
        assertThat(verifyEmail?.showRateLimitNote).isTrue()
        assertThat(verifyEmail?.resendMessage).isNull()

        advanceTimeBy(90_500)
        assertThat(viewModel.loginUiState.value.verifyEmail?.isResendEnabled).isTrue()
        assertThat(viewModel.loginUiState.value.verifyEmail?.showRateLimitNote).isFalse()
    }

    @Test
    fun `a per IP resend limit without retry after waits five minutes`() = runTest {
        val viewModel = unverifiedViewModel()
        coEvery {
            authRepository.resendVerificationEmail(any(), any())
        } returns Result.failure(ResendRateLimitedException(retryAfterSeconds = null))

        viewModel.handleEvent(LoginUiEvent.ResendVerificationClick)
        runCurrent()

        assertThat(viewModel.loginUiState.value.verifyEmail?.resendCountdown).isEqualTo("5:00")
        assertThat(viewModel.loginUiState.value.verifyEmail?.resendBlocked).isFalse()
    }

    @Test
    fun `log in after email sign up goes to the stock pick`() = runTest {
        coEvery { authRepository.loginWithEmailAndPassword(any(), any()) } returns Result.success("ok")
        val viewModel = buildViewModel(prefilledEmail = "ada@example.com", signUp = true)
        viewModel.handleEvent(LoginUiEvent.PasswordChanged("investor2026"))

        viewModel.actions.test {
            viewModel.handleEvent(LoginUiEvent.LoginClick)
            assertThat(awaitItem()).isEqualTo(LoginUiAction.OnShowToast("Login Success"))
            assertThat(awaitItem()).isEqualTo(LoginUiAction.OnGoToStockPick)
        }
    }

    @Test
    fun `a plain log in goes home`() = runTest {
        coEvery { authRepository.loginWithEmailAndPassword(any(), any()) } returns Result.success("ok")
        val viewModel = buildViewModel(prefilledEmail = "ada@example.com")
        viewModel.handleEvent(LoginUiEvent.PasswordChanged("investor2026"))

        viewModel.actions.test {
            viewModel.handleEvent(LoginUiEvent.LoginClick)
            assertThat(awaitItem()).isEqualTo(LoginUiAction.OnShowToast("Login Success"))
            assertThat(awaitItem()).isEqualTo(LoginUiAction.OnGoToHome)
        }
    }
}
