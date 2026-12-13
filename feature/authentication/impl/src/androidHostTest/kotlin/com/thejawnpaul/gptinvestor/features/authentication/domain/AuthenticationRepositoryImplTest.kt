package com.thejawnpaul.gptinvestor.features.authentication.domain

import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.api.KtorResponse
import com.thejawnpaul.gptinvestor.core.platform.GoogleSignInProvider
import com.thejawnpaul.gptinvestor.core.preferences.AppPreferences
import com.thejawnpaul.gptinvestor.features.authentication.AuthenticationConfig
import com.thejawnpaul.gptinvestor.features.authentication.data.remote.AuthenticationApiService
import com.thejawnpaul.gptinvestor.features.authentication.data.remote.ForgotPasswordResponse
import com.thejawnpaul.gptinvestor.features.authentication.data.remote.LoginResponse
import com.thejawnpaul.gptinvestor.features.authentication.data.remote.ResendVerificationResponse
import com.thejawnpaul.gptinvestor.features.authentication.data.remote.User
import com.thejawnpaul.gptinvestor.features.notification.domain.TokenSyncManager
import com.thejawnpaul.gptinvestor.remote.BearerTokenManager
import com.thejawnpaul.gptinvestor.remote.TokenStorage
import io.mockk.MockKAnnotations
import io.mockk.coEvery
import io.mockk.coJustRun
import io.mockk.every
import io.mockk.impl.annotations.MockK
import io.mockk.justRun
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

class AuthenticationRepositoryImplTest {

    @MockK
    lateinit var analyticsLogger: AnalyticsLogger

    @MockK
    lateinit var gptInvestorPreferences: AppPreferences

    @MockK
    lateinit var tokenSyncManager: TokenSyncManager

    @MockK
    internal lateinit var apiService: AuthenticationApiService

    @MockK
    lateinit var tokenStorage: TokenStorage

    @MockK
    lateinit var bearerTokenManager: BearerTokenManager

    @MockK
    lateinit var authenticationConfig: AuthenticationConfig

    @MockK
    lateinit var googleSignInProvider: GoogleSignInProvider

    private lateinit var repository: AuthenticationRepositoryImpl

    private val loginResponse = LoginResponse(
        accessToken = "new-access-token",
        refreshToken = "new-refresh-token",
        message = "Login successful",
        user = User(uid = "uid-123", email = "user@test.com", name = "Test User")
    )

    @Before
    fun setUp() {
        MockKAnnotations.init(this)
        repository = AuthenticationRepositoryImpl(
            analyticsLogger = analyticsLogger,
            gptInvestorPreferences = gptInvestorPreferences,
            tokenSyncManager = tokenSyncManager,
            apiService = apiService,
            tokenStorage = tokenStorage,
            bearerTokenManager = bearerTokenManager,
            authenticationConfig = authenticationConfig,
            googleSignInProvider = googleSignInProvider
        )
        justRun { analyticsLogger.logEvent(any(), any()) }
    }

    private fun stubSuccessfulLogin() {
        coEvery { apiService.loginWithEmailAndPassword(any()) } returns KtorResponse(
            isSuccessful = true,
            body = loginResponse,
            errorBody = null,
            code = 200
        )
        coJustRun { gptInvestorPreferences.setUserId(any()) }
        coJustRun { gptInvestorPreferences.setIsUserLoggedIn(any()) }
        coJustRun { gptInvestorPreferences.setUserName(any()) }
        justRun { tokenSyncManager.syncToken() }
        justRun { tokenStorage.saveAccessToken(any()) }
        justRun { tokenStorage.saveRefreshToken(any()) }
        justRun { bearerTokenManager.clearCache() }
        coJustRun { gptInvestorPreferences.clearIsGuestLoggedIn() }
        every { gptInvestorPreferences.isGuestLoggedIn } returns flowOf(false)
        justRun { analyticsLogger.identifyUser(any(), any()) }
    }

    @Test
    fun `should clear bearer token cache after successful email login`() = runTest {
        stubSuccessfulLogin()

        val result = repository.loginWithEmailAndPassword("user@test.com", "password")

        assertThat(result.isSuccess).isTrue()
        verify(exactly = 1) { bearerTokenManager.clearCache() }
    }

    @Test
    fun `should not clear bearer token cache when email login fails`() = runTest {
        coEvery { apiService.loginWithEmailAndPassword(any()) } returns KtorResponse(
            isSuccessful = false,
            body = null,
            errorBody = null,
            code = 401
        )

        val result = repository.loginWithEmailAndPassword("user@test.com", "wrongpassword")

        assertThat(result.isFailure).isTrue()
        verify(exactly = 0) { bearerTokenManager.clearCache() }
    }

    @Test
    fun `should save new access and refresh tokens after successful email login`() = runTest {
        stubSuccessfulLogin()

        repository.loginWithEmailAndPassword("user@test.com", "password")

        verify(exactly = 1) { tokenStorage.saveAccessToken("new-access-token") }
        verify(exactly = 1) { tokenStorage.saveRefreshToken("new-refresh-token") }
    }

    @Test
    fun `should clear bearer token cache before clearing guest session after successful email login`() = runTest {
        val callOrder = mutableListOf<String>()
        coEvery { apiService.loginWithEmailAndPassword(any()) } returns KtorResponse(
            isSuccessful = true,
            body = loginResponse,
            errorBody = null,
            code = 200
        )
        coJustRun { gptInvestorPreferences.setUserId(any()) }
        coJustRun { gptInvestorPreferences.setIsUserLoggedIn(any()) }
        coJustRun { gptInvestorPreferences.setUserName(any()) }
        justRun { tokenSyncManager.syncToken() }
        justRun { tokenStorage.saveAccessToken(any()) }
        justRun { tokenStorage.saveRefreshToken(any()) }
        every { bearerTokenManager.clearCache() } answers { callOrder.add("clearCache") }
        coEvery { gptInvestorPreferences.clearIsGuestLoggedIn() } coAnswers { callOrder.add("clearGuest") }
        every { gptInvestorPreferences.isGuestLoggedIn } returns flowOf(false)
        justRun { analyticsLogger.identifyUser(any(), any()) }

        repository.loginWithEmailAndPassword("user@test.com", "password")

        assertThat(callOrder).containsExactly("clearCache", "clearGuest").inOrder()
    }

    @Test
    fun `should save tokens and clear bearer cache before marking user logged in after email login`() = runTest {
        val callOrder = mutableListOf<String>()
        stubSuccessfulLogin()
        every { tokenStorage.saveAccessToken(any()) } answers { callOrder.add("saveAccessToken") }
        every { tokenStorage.saveRefreshToken(any()) } answers { callOrder.add("saveRefreshToken") }
        every { bearerTokenManager.clearCache() } answers { callOrder.add("clearCache") }
        coEvery { gptInvestorPreferences.setIsUserLoggedIn(any()) } coAnswers { callOrder.add("setIsUserLoggedIn") }

        repository.loginWithEmailAndPassword("user@test.com", "password")

        assertThat(callOrder)
            .containsExactly("saveAccessToken", "saveRefreshToken", "clearCache", "setIsUserLoggedIn")
            .inOrder()
    }

    @Test
    fun `should return failure when email login throws exception`() = runTest {
        coEvery { apiService.loginWithEmailAndPassword(any()) } throws RuntimeException("Network error")

        val result = repository.loginWithEmailAndPassword("user@test.com", "password")

        assertThat(result.isFailure).isTrue()
        verify(exactly = 0) { bearerTokenManager.clearCache() }
    }

    @Test
    fun `should return EmailNotVerifiedException when server returns 403`() = runTest {
        coEvery { apiService.loginWithEmailAndPassword(any()) } returns KtorResponse(
            isSuccessful = false,
            body = null,
            errorBody = null,
            code = 403
        )

        val result = repository.loginWithEmailAndPassword("user@test.com", "password")

        assertThat(result.isFailure).isTrue()
        assertThat(result.exceptionOrNull()).isInstanceOf(EmailNotVerifiedException::class.java)
        verify(exactly = 0) { bearerTokenManager.clearCache() }
    }

    private fun stubFailedLogin(code: Int, errorBody: String? = null) {
        coEvery { apiService.loginWithEmailAndPassword(any()) } returns KtorResponse(
            isSuccessful = false,
            body = null,
            errorBody = errorBody,
            code = code
        )
    }

    private fun stubResend(code: Int, body: ResendVerificationResponse? = null, errorBody: String? = null) {
        coEvery { apiService.resendVerificationEmail(any()) } returns KtorResponse(
            isSuccessful = code in 200..299,
            body = body,
            errorBody = errorBody,
            code = code
        )
    }

    private fun stubPasswordReset(code: Int) {
        coEvery { apiService.requestPasswordReset(any()) } returns KtorResponse(
            isSuccessful = code in 200..299,
            body = ForgotPasswordResponse(status = "success"),
            errorBody = null,
            code = code
        )
    }

    @Test
    fun `should return InvalidCredentialsException when server returns 400`() = runTest {
        stubFailedLogin(code = 400)

        val result = repository.loginWithEmailAndPassword("user@test.com", "wrong")

        assertThat(result.exceptionOrNull()).isInstanceOf(InvalidCredentialsException::class.java)
    }

    @Test
    fun `should return InvalidCredentialsException when server returns 401`() = runTest {
        stubFailedLogin(code = 401)

        val result = repository.loginWithEmailAndPassword("user@test.com", "wrong")

        assertThat(result.exceptionOrNull()).isInstanceOf(InvalidCredentialsException::class.java)
    }

    @Test
    fun `should treat password reset 200 and 500 as sent`() = runTest {
        stubPasswordReset(code = 200)
        assertThat(repository.requestPasswordReset("user@test.com").isSuccess).isTrue()

        stubPasswordReset(code = 500)
        assertThat(repository.requestPasswordReset("user@test.com").isSuccess).isTrue()
    }

    @Test
    fun `should return InvalidResetEmailException when password reset returns 400`() = runTest {
        stubPasswordReset(code = 400)

        val result = repository.requestPasswordReset("")

        assertThat(result.exceptionOrNull()).isInstanceOf(InvalidResetEmailException::class.java)
    }

    @Test
    fun `should return TooManyResetRequestsException when password reset returns 429`() = runTest {
        stubPasswordReset(code = 429)

        val result = repository.requestPasswordReset("user@test.com")

        assertThat(result.exceptionOrNull()).isInstanceOf(TooManyResetRequestsException::class.java)
    }

    @Test
    fun `should return EmailNotVerifiedException when 403 carries email_not_verified`() = runTest {
        stubFailedLogin(code = 403, errorBody = """{"error":"email_not_verified","message":"Verify first."}""")

        val result = repository.loginWithEmailAndPassword("user@test.com", "password")

        assertThat(result.exceptionOrNull()).isInstanceOf(EmailNotVerifiedException::class.java)
    }

    @Test
    fun `should return AccountDisabledException with the server message when 403 carries account_disabled`() = runTest {
        stubFailedLogin(
            code = 403,
            errorBody = """{"error":"account_disabled","message":"This account has been disabled."}"""
        )

        val failure = repository.loginWithEmailAndPassword("user@test.com", "password").exceptionOrNull()

        assertThat(failure).isInstanceOf(AccountDisabledException::class.java)
        assertThat(failure?.message).isEqualTo("This account has been disabled.")
    }

    @Test
    fun `should return TooManyAttemptsException with the server message when login returns 429`() = runTest {
        stubFailedLogin(
            code = 429,
            errorBody = """{"error":"too_many_attempts","message":"Too many attempts. Try again in a few minutes."}"""
        )

        val failure = repository.loginWithEmailAndPassword("user@test.com", "password").exceptionOrNull()

        assertThat(failure).isInstanceOf(TooManyAttemptsException::class.java)
        assertThat(failure?.message).isEqualTo("Too many attempts. Try again in a few minutes.")
    }

    @Test
    fun `should log log-in-failed with the status code, error and method when email login fails`() = runTest {
        stubFailedLogin(code = 429, errorBody = """{"error":"too_many_attempts","message":"Wait."}""")

        repository.loginWithEmailAndPassword("user@test.com", "password")

        verify {
            analyticsLogger.logEvent(
                "log-in-failed",
                mapOf("status_code" to 429, "error" to "too_many_attempts", "log_in_method" to "email_and_password")
            )
        }
    }

    @Test
    fun `should log error none when a failed login has no error code`() = runTest {
        stubFailedLogin(code = 400)

        repository.loginWithEmailAndPassword("user@test.com", "wrong")

        verify {
            analyticsLogger.logEvent(
                "log-in-failed",
                mapOf("status_code" to 400, "error" to "none", "log_in_method" to "email_and_password")
            )
        }
    }

    @Test
    fun `should map a resend response to the domain model`() = runTest {
        stubResend(
            code = 200,
            body = ResendVerificationResponse(
                reason = "recently_sent",
                retryAfterSeconds = 599,
                message = "Sent recently."
            )
        )

        val result = repository.resendVerificationEmail("user@test.com", "password").getOrNull()

        assertThat(result).isEqualTo(
            VerificationEmailResend(
                reason = VerificationResendReason.RecentlySent,
                retryAfterSeconds = 599,
                message = "Sent recently."
            )
        )
    }

    @Test
    fun `should treat an unknown resend reason as failed`() = runTest {
        stubResend(code = 200, body = ResendVerificationResponse(reason = "something_new", retryAfterSeconds = 0))

        val result = repository.resendVerificationEmail("user@test.com", "password").getOrNull()

        assertThat(result?.reason).isEqualTo(VerificationResendReason.Failed)
    }

    @Test
    fun `should answer resend sign-in failures as login does`() = runTest {
        stubResend(code = 400)
        assertThat(repository.resendVerificationEmail("user@test.com", "wrong").exceptionOrNull())
            .isInstanceOf(InvalidCredentialsException::class.java)

        stubResend(code = 429, errorBody = """{"error":"too_many_attempts","message":"Wait."}""")
        assertThat(repository.resendVerificationEmail("user@test.com", "password").exceptionOrNull())
            .isInstanceOf(TooManyAttemptsException::class.java)

        stubResend(code = 403, errorBody = """{"error":"account_disabled","message":"Disabled."}""")
        assertThat(repository.resendVerificationEmail("user@test.com", "password").exceptionOrNull())
            .isInstanceOf(AccountDisabledException::class.java)
    }

    @Test
    fun `should tell the per IP resend limit apart from the login lockout`() = runTest {
        stubResend(
            code = 429,
            errorBody = """{"error":"rate_limited","message":"Limit reached","retry_after":120,"upgrade":true}"""
        )

        val failure = repository.resendVerificationEmail("user@test.com", "password").exceptionOrNull()

        assertThat(failure).isInstanceOf(ResendRateLimitedException::class.java)
        assertThat((failure as ResendRateLimitedException).retryAfterSeconds).isEqualTo(120)
    }
}
