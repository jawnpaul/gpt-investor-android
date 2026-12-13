package com.thejawnpaul.gptinvestor.features.authentication.presentation

import com.thejawnpaul.gptinvestor.features.authentication.domain.AccountDisabledException
import com.thejawnpaul.gptinvestor.features.authentication.domain.InvalidCredentialsException
import com.thejawnpaul.gptinvestor.features.authentication.domain.ResendRateLimitedException
import com.thejawnpaul.gptinvestor.features.authentication.domain.TooManyAttemptsException
import com.thejawnpaul.gptinvestor.features.authentication.domain.VerificationEmailResend
import com.thejawnpaul.gptinvestor.features.authentication.domain.VerificationResendReason
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal data class VerifyEmailUiState(
    val email: String,
    val canOpenEmailApp: Boolean,
    val resending: Boolean = false,
    val resendSecondsLeft: Long = 0,
    val resendBlocked: Boolean = false,
    val resendMessage: String? = null,
    val resendRateLimited: Boolean = false
) {
    val isResendEnabled: Boolean
        get() = !resending && !resendBlocked && resendSecondsLeft == 0L

    val showRateLimitNote: Boolean
        get() = resendRateLimited && resendSecondsLeft > 0

    val resendCountdown: String?
        get() = if (resendSecondsLeft > 0) {
            "${resendSecondsLeft / SECONDS_PER_MINUTE}:${(resendSecondsLeft % SECONDS_PER_MINUTE).toString().padStart(
                2,
                '0'
            )}"
        } else {
            null
        }
}

internal sealed interface AccountBlock {
    data class Lockout(val message: String?) : AccountBlock
    data class Disabled(val message: String?) : AccountBlock
}

internal data class EmailCredentials(val email: String, val password: String)

internal fun VerifyEmailUiState.afterResend(result: VerificationEmailResend): VerifyEmailUiState = copy(
    resending = false,
    resendSecondsLeft = result.retryAfterSeconds?.coerceAtLeast(0) ?: 0,
    resendBlocked = result.reason == VerificationResendReason.DailyLimit,
    resendMessage = result.message,
    resendRateLimited = false
)

internal fun VerifyEmailUiState.afterResendRateLimited(failure: ResendRateLimitedException): VerifyEmailUiState = copy(
    resending = false,
    resendSecondsLeft = failure.retryAfterSeconds?.takeIf { it > 0 } ?: RATE_LIMIT_FALLBACK_SECONDS,
    resendMessage = null,
    resendRateLimited = true
)

internal fun Throwable.toAccountBlock(): AccountBlock? = when (this) {
    is TooManyAttemptsException -> AccountBlock.Lockout(message)
    is AccountDisabledException -> AccountBlock.Disabled(message)
    else -> null
}

internal fun Throwable.resendFailureReason(): String = when (this) {
    is InvalidCredentialsException -> "invalid_credentials"
    is TooManyAttemptsException -> "too_many_attempts"
    is ResendRateLimitedException -> "rate_limited"
    is AccountDisabledException -> "account_disabled"
    else -> "error"
}

internal fun CoroutineScope.launchResendCountdown(seconds: Long, onTick: (Long) -> Unit): Job = launch {
    for (secondsLeft in seconds downTo 1) {
        onTick(secondsLeft)
        delay(ONE_SECOND_MILLIS)
    }
    onTick(0)
}

internal const val EVENT_VERIFY_EMAIL_PROMPT_SHOWN = "verify-email-prompt-shown"
internal const val EVENT_VERIFY_EMAIL_RESEND_CLICKED = "verify-email-resend-clicked"
internal const val EVENT_OPEN_EMAIL_APP_CLICKED = "open-email-app-clicked"
internal const val PARAM_SOURCE = "source"
internal const val PARAM_REASON = "reason"
internal const val SOURCE_LOGIN = "login"
internal const val SOURCE_SIGN_UP = "sign_up"

private const val SECONDS_PER_MINUTE = 60
private const val RATE_LIMIT_FALLBACK_SECONDS = 300L
private const val ONE_SECOND_MILLIS = 1_000L
