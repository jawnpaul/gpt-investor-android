package com.thejawnpaul.gptinvestor.features.authentication.presentation

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.platform.EmailAppOpener
import com.thejawnpaul.gptinvestor.core.platform.PlatformContext
import com.thejawnpaul.gptinvestor.core.session.SessionKind
import com.thejawnpaul.gptinvestor.core.session.SessionKindProvider
import com.thejawnpaul.gptinvestor.features.authentication.GuestSessionStarter
import com.thejawnpaul.gptinvestor.features.authentication.domain.AccountDisabledException
import com.thejawnpaul.gptinvestor.features.authentication.domain.AuthenticationRepository
import com.thejawnpaul.gptinvestor.features.authentication.domain.EmailAlreadyExistsException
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
import kotlinx.coroutines.flow.MutableStateFlow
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
class SignUpViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val authRepository: AuthenticationRepository = mockk()
    private val analyticsLogger: AnalyticsLogger = mockk(relaxed = true)
    private val platformContext: PlatformContext = mockk()
    private val emailAppOpener: EmailAppOpener = mockk {
        every { canOpen(any()) } returns true
        every { open(any()) } returns true
    }
    private val guestSessionStarter: GuestSessionStarter = mockk()
    private val sessionKind = MutableStateFlow(SessionKind.Onboarding)
    private val sessionKindProvider = object : SessionKindProvider {
        override val sessionKind = this@SignUpViewModelTest.sessionKind
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun buildViewModel() =
        SignUpViewModel(authRepository, analyticsLogger, emailAppOpener, guestSessionStarter, sessionKindProvider)

    private fun TestScope.signedUpViewModel(): SignUpViewModel {
        coEvery { authRepository.signUpWithEmailAndPassword(any(), any(), any()) } returns Result.success("ok")
        val viewModel = buildViewModel()
        viewModel.fill(name = "Ada", email = " ada@example.com ", password = "investor2026")
        viewModel.handleEvent(SignUpUiEvent.SignUpClick)
        advanceUntilIdle()
        return viewModel
    }

    private fun SignUpViewModel.fill(name: String, email: String, password: String) {
        handleEvent(SignUpUiEvent.NameChanged(name))
        handleEvent(SignUpUiEvent.EmailChanged(email))
        handleEvent(SignUpUiEvent.PasswordChanged(password))
    }

    @Test
    fun `invalid submit sets errors and does not call the repository`() = runTest {
        val viewModel = buildViewModel()
        viewModel.fill(name = " ", email = "notanemail", password = "abc")

        viewModel.actions.test {
            viewModel.handleEvent(SignUpUiEvent.SignUpClick)
            assertThat(awaitItem()).isEqualTo(SignUpUiAction.InvalidSubmit(firstInvalid = SignUpField.Name))
        }

        val state = viewModel.signUpUiState.value
        assertThat(state.nameError).isTrue()
        assertThat(state.emailError).isTrue()
        assertThat(state.passwordError).isTrue()
        verify { analyticsLogger.logEvent(eventName = "sign-up-button-clicked", params = mapOf()) }
        coVerify(exactly = 0) { authRepository.signUpWithEmailAndPassword(any(), any(), any()) }
    }

    @Test
    fun `invalid submit focuses the first invalid field`() = runTest {
        val viewModel = buildViewModel()
        viewModel.fill(name = "Ada", email = "ada@example.com", password = "abc")

        viewModel.actions.test {
            viewModel.handleEvent(SignUpUiEvent.SignUpClick)
            assertThat(awaitItem()).isEqualTo(SignUpUiAction.InvalidSubmit(firstInvalid = SignUpField.Password))
        }
    }

    @Test
    fun `valid submit calls the repository with the trimmed email`() = runTest {
        coEvery { authRepository.signUpWithEmailAndPassword(any(), any(), any()) } returns Result.success("ok")
        val viewModel = buildViewModel()
        viewModel.fill(name = "Ada", email = " ada@example.com ", password = "investor2026")

        viewModel.handleEvent(SignUpUiEvent.SignUpClick)
        advanceUntilIdle()

        coVerify {
            authRepository.signUpWithEmailAndPassword(
                email = "ada@example.com",
                password = "investor2026",
                name = "Ada"
            )
        }
        assertThat(viewModel.signUpUiState.value.loadingMethod).isNull()
    }

    @Test
    fun `fields show no errors before anything is typed`() = runTest {
        val state = buildViewModel().signUpUiState.value

        assertThat(state.nameError).isFalse()
        assertThat(state.emailError).isFalse()
        assertThat(state.passwordError).isFalse()
    }

    @Test
    fun `typing validates the field on every keystroke`() = runTest {
        val viewModel = buildViewModel()

        viewModel.handleEvent(SignUpUiEvent.EmailChanged("a"))
        assertThat(viewModel.signUpUiState.value.emailError).isTrue()

        viewModel.handleEvent(SignUpUiEvent.EmailChanged("a@b.co"))
        assertThat(viewModel.signUpUiState.value.emailError).isFalse()

        viewModel.handleEvent(SignUpUiEvent.PasswordChanged("investor"))
        assertThat(viewModel.signUpUiState.value.passwordError).isFalse()

        viewModel.handleEvent(SignUpUiEvent.PasswordChanged("investo"))
        assertThat(viewModel.signUpUiState.value.passwordError).isTrue()
    }

    @Test
    fun `typing in one field leaves the others untouched`() = runTest {
        val viewModel = buildViewModel()

        viewModel.handleEvent(SignUpUiEvent.NameChanged("Ada"))

        val state = viewModel.signUpUiState.value
        assertThat(state.nameError).isFalse()
        assertThat(state.emailError).isFalse()
        assertThat(state.passwordError).isFalse()
    }

    @Test
    fun `clearing a field shows its error`() = runTest {
        val viewModel = buildViewModel()
        viewModel.handleEvent(SignUpUiEvent.NameChanged("Ada"))

        viewModel.handleEvent(SignUpUiEvent.NameChanged(""))

        assertThat(viewModel.signUpUiState.value.nameError).isTrue()
    }

    @Test
    fun `email conflict shows the conflict prompt`() = runTest {
        coEvery {
            authRepository.signUpWithEmailAndPassword(any(), any(), any())
        } returns Result.failure(EmailAlreadyExistsException())
        val viewModel = buildViewModel()
        viewModel.fill(name = "Ada", email = "ada@example.com", password = "investor2026")

        viewModel.handleEvent(SignUpUiEvent.SignUpClick)
        advanceUntilIdle()

        val state = viewModel.signUpUiState.value
        assertThat(state.showEmailConflictPrompt).isTrue()
        assertThat(state.loadingMethod).isNull()
    }

    @Test
    fun `google sign up sets the loading method then clears it`() = runTest {
        val result = CompletableDeferred<Result<Unit>>()
        coEvery { authRepository.signUpWithGoogle(platformContext) } coAnswers { result.await() }
        val viewModel = buildViewModel()

        viewModel.handleEvent(SignUpUiEvent.SignUpWithGoogle(platformContext))
        advanceUntilIdle()
        assertThat(viewModel.signUpUiState.value.loadingMethod).isEqualTo(AuthMethod.Google)

        result.complete(Result.success(Unit))
        advanceUntilIdle()
        assertThat(viewModel.signUpUiState.value.loadingMethod).isNull()
    }

    @Test
    fun `sign up is enabled only when every field is valid`() = runTest {
        val viewModel = buildViewModel()
        assertThat(viewModel.signUpUiState.value.isSignUpEnabled).isFalse()

        viewModel.fill(name = "Ada", email = "ada@example", password = "investor2026")
        assertThat(viewModel.signUpUiState.value.isSignUpEnabled).isFalse()

        viewModel.handleEvent(SignUpUiEvent.EmailChanged("ada@example.com"))
        viewModel.handleEvent(SignUpUiEvent.PasswordChanged("abc"))
        assertThat(viewModel.signUpUiState.value.isSignUpEnabled).isFalse()

        viewModel.handleEvent(SignUpUiEvent.PasswordChanged("investor2026"))
        assertThat(viewModel.signUpUiState.value.isSignUpEnabled).isTrue()
    }

    @Test
    fun `while google loads only the google button stays enabled`() = runTest {
        val state =
            SignUpUiState(
                name = "Ada",
                email = "ada@example.com",
                password = "investor2026",
                loadingMethod = AuthMethod.Google
            )

        assertThat(state.isGoogleEnabled).isTrue()
        assertThat(state.isSignUpEnabled).isFalse()
        assertThat(state.isAppleEnabled).isFalse()
    }

    @Test
    fun `sign up success shows check your email instead of a toast`() = runTest {
        coEvery { authRepository.signUpWithEmailAndPassword(any(), any(), any()) } returns Result.success("ok")
        val viewModel = buildViewModel()
        viewModel.fill(name = "Ada", email = " ada@example.com ", password = "investor2026")

        viewModel.actions.test {
            viewModel.handleEvent(SignUpUiEvent.SignUpClick)
            assertThat(awaitItem()).isEqualTo(SignUpUiAction.OnAccountCreated)
            expectNoEvents()
        }

        assertThat(viewModel.signUpUiState.value.verifyEmail).isEqualTo(
            VerifyEmailUiState(email = "ada@example.com", canOpenEmailApp = true)
        )
        verify { analyticsLogger.logEvent("verify-email-prompt-shown", mapOf("source" to "sign_up")) }
    }

    @Test
    fun `resend uses the sign up credentials`() = runTest {
        val viewModel = signedUpViewModel()
        coEvery { authRepository.resendVerificationEmail(any(), any()) } returns Result.success(
            VerificationEmailResend(VerificationResendReason.RecentlySent, retryAfterSeconds = 599, message = "Wait.")
        )

        viewModel.handleEvent(SignUpUiEvent.ResendVerificationClick)
        runCurrent()

        coVerify { authRepository.resendVerificationEmail(email = "ada@example.com", password = "investor2026") }
        verify {
            analyticsLogger.logEvent(
                "verify-email-resend-clicked",
                mapOf(
                    "reason" to "recently_sent",
                    "source" to "sign_up"
                )
            )
        }
        assertThat(viewModel.signUpUiState.value.verifyEmail?.resendCountdown).isEqualTo("9:59")
    }

    @Test
    fun `already verified after sign up logs in and goes to the stock pick`() = runTest {
        val viewModel = signedUpViewModel()
        coEvery { authRepository.resendVerificationEmail(any(), any()) } returns Result.success(
            VerificationEmailResend(VerificationResendReason.AlreadyVerified, retryAfterSeconds = 0, message = null)
        )
        coEvery { authRepository.loginWithEmailAndPassword(any(), any()) } returns Result.success("ok")

        viewModel.actions.test {
            viewModel.handleEvent(SignUpUiEvent.ResendVerificationClick)
            assertThat(awaitItem()).isEqualTo(SignUpUiAction.OnGoToStockPick)
        }
        coVerify { authRepository.loginWithEmailAndPassword(email = "ada@example.com", password = "investor2026") }
    }

    @Test
    fun `go to log in carries the email and the sign-up flag`() = runTest {
        val viewModel = signedUpViewModel()

        viewModel.actions.test {
            viewModel.handleEvent(SignUpUiEvent.ContinueToLoginClick)
            assertThat(
                awaitItem()
            ).isEqualTo(SignUpUiAction.OnContinueToLogin(email = "ada@example.com", signUp = true))
        }
    }

    @Test
    fun `resend with credentials that no longer work goes to log in`() = runTest {
        val viewModel = signedUpViewModel()
        coEvery {
            authRepository.resendVerificationEmail(any(), any())
        } returns Result.failure(InvalidCredentialsException())

        viewModel.actions.test {
            viewModel.handleEvent(SignUpUiEvent.ResendVerificationClick)
            assertThat(
                awaitItem()
            ).isEqualTo(SignUpUiAction.OnContinueToLogin(email = "ada@example.com", signUp = true))
        }
    }

    @Test
    fun `lockout on resend shows inline on the check email state`() = runTest {
        val viewModel = signedUpViewModel()
        coEvery {
            authRepository.resendVerificationEmail(any(), any())
        } returns Result.failure(TooManyAttemptsException("Too many attempts."))

        viewModel.actions.test {
            viewModel.handleEvent(SignUpUiEvent.ResendVerificationClick)
            advanceUntilIdle()
            expectNoEvents()
        }

        val state = viewModel.signUpUiState.value
        assertThat(state.accountBlock).isEqualTo(AccountBlock.Lockout("Too many attempts."))
        assertThat(state.verifyEmail?.resending).isFalse()
    }

    @Test
    fun `a disabled google account shows inline instead of a toast`() = runTest {
        coEvery {
            authRepository.signUpWithGoogle(platformContext)
        } returns Result.failure(AccountDisabledException(null))
        val viewModel = buildViewModel()

        viewModel.actions.test {
            viewModel.handleEvent(SignUpUiEvent.SignUpWithGoogle(platformContext))
            advanceUntilIdle()
            expectNoEvents()
        }

        assertThat(viewModel.signUpUiState.value.accountBlock).isEqualTo(AccountBlock.Disabled(null))
    }

    @Test
    fun `a failed automatic login after already verified shows the error instead of leaving`() = runTest {
        val viewModel = signedUpViewModel()
        coEvery { authRepository.resendVerificationEmail(any(), any()) } returns Result.success(
            VerificationEmailResend(VerificationResendReason.AlreadyVerified, retryAfterSeconds = 0, message = null)
        )
        coEvery { authRepository.loginWithEmailAndPassword(any(), any()) } returns Result.failure(Exception("Offline"))

        viewModel.actions.test {
            viewModel.handleEvent(SignUpUiEvent.ResendVerificationClick)
            assertThat(awaitItem()).isEqualTo(SignUpUiAction.OnShowToast("Offline"))
        }
        assertThat(viewModel.signUpUiState.value.verifyEmail?.resending).isFalse()
    }

    @Test
    fun `a per IP resend limit keeps the panel and counts down from retry after`() = runTest {
        val viewModel = signedUpViewModel()
        coEvery {
            authRepository.resendVerificationEmail(any(), any())
        } returns Result.failure(ResendRateLimitedException(retryAfterSeconds = 90))

        viewModel.handleEvent(SignUpUiEvent.ResendVerificationClick)
        runCurrent()

        val verifyEmail = viewModel.signUpUiState.value.verifyEmail
        assertThat(viewModel.signUpUiState.value.accountBlock).isNull()
        assertThat(verifyEmail?.resendCountdown).isEqualTo("1:30")
        assertThat(verifyEmail?.showRateLimitNote).isTrue()
        assertThat(verifyEmail?.resendMessage).isNull()

        advanceTimeBy(90_500)
        assertThat(viewModel.signUpUiState.value.verifyEmail?.isResendEnabled).isTrue()
        assertThat(viewModel.signUpUiState.value.verifyEmail?.showRateLimitNote).isFalse()
    }

    @Test
    fun `a per IP resend limit without retry after waits five minutes`() = runTest {
        val viewModel = signedUpViewModel()
        coEvery {
            authRepository.resendVerificationEmail(any(), any())
        } returns Result.failure(ResendRateLimitedException(retryAfterSeconds = null))

        viewModel.handleEvent(SignUpUiEvent.ResendVerificationClick)
        runCurrent()

        assertThat(viewModel.signUpUiState.value.verifyEmail?.resendCountdown).isEqualTo("5:00")
        assertThat(viewModel.signUpUiState.value.verifyEmail?.resendBlocked).isFalse()
    }

    @Test
    fun `continue as guest shows for someone without a session`() = runTest {
        val viewModel = buildViewModel()
        advanceUntilIdle()

        assertThat(viewModel.signUpUiState.value.showGuest).isTrue()
    }

    @Test
    fun `continue as guest is hidden for someone already browsing as a guest`() = runTest {
        sessionKind.value = SessionKind.Guest
        val viewModel = buildViewModel()
        advanceUntilIdle()

        assertThat(viewModel.signUpUiState.value.showGuest).isFalse()
    }

    @Test
    fun `continue as guest starts a guest session and leaves sign up`() = runTest {
        coEvery { guestSessionStarter.start() } returns Result.success("token")
        val viewModel = buildViewModel()

        viewModel.actions.test {
            viewModel.handleEvent(SignUpUiEvent.ContinueAsGuest)
            assertThat(awaitItem()).isEqualTo(SignUpUiAction.OnGuestSessionStarted)
        }
        assertThat(viewModel.signUpUiState.value.loadingMethod).isNull()
        verify { analyticsLogger.logEvent("guest-login-clicked", any()) }
    }

    @Test
    fun `a failed guest session shows the error and stays on sign up`() = runTest {
        coEvery { guestSessionStarter.start() } returns Result.failure(Exception("Offline"))
        val viewModel = buildViewModel()

        viewModel.actions.test {
            viewModel.handleEvent(SignUpUiEvent.ContinueAsGuest)
            assertThat(awaitItem()).isEqualTo(SignUpUiAction.OnShowToast("Offline"))
            expectNoEvents()
        }
        assertThat(viewModel.signUpUiState.value.loadingMethod).isNull()
    }

    @Test
    fun `continue with email opens the email step`() = runTest {
        val viewModel = buildViewModel()

        viewModel.actions.test {
            viewModel.handleEvent(SignUpUiEvent.GoToEmail)
            assertThat(awaitItem()).isEqualTo(SignUpUiAction.OnGoToEmailSignUp)
        }
        verify { analyticsLogger.logEvent("email-sign-up-clicked", any()) }
    }

    @Test
    fun `google sign up goes to the stock pick`() = runTest {
        coEvery { authRepository.signUpWithGoogle(platformContext) } returns Result.success(Unit)
        val viewModel = buildViewModel()

        viewModel.actions.test {
            viewModel.handleEvent(SignUpUiEvent.SignUpWithGoogle(platformContext))
            assertThat(awaitItem()).isEqualTo(SignUpUiAction.OnShowToast("Sign up Success"))
            assertThat(awaitItem()).isEqualTo(SignUpUiAction.OnGoToStockPick)
        }
    }

    @Test
    fun `a guest who signs up with google goes home, not to the stock pick`() = runTest {
        sessionKind.value = SessionKind.Guest
        coEvery { authRepository.signUpWithGoogle(platformContext) } coAnswers {
            sessionKind.value = SessionKind.Registered
            Result.success(Unit)
        }
        val viewModel = buildViewModel()
        advanceUntilIdle()

        viewModel.actions.test {
            viewModel.handleEvent(SignUpUiEvent.SignUpWithGoogle(platformContext))
            assertThat(awaitItem()).isEqualTo(SignUpUiAction.OnShowToast("Sign up Success"))
            assertThat(awaitItem()).isEqualTo(SignUpUiAction.OnGoToHome)
        }
    }

    @Test
    fun `a guest's go to log in after email sign up has no sign-up flag`() = runTest {
        sessionKind.value = SessionKind.Guest
        val viewModel = signedUpViewModel()

        viewModel.actions.test {
            viewModel.handleEvent(SignUpUiEvent.ContinueToLoginClick)
            assertThat(
                awaitItem()
            ).isEqualTo(SignUpUiAction.OnContinueToLogin(email = "ada@example.com", signUp = false))
        }
    }
}
