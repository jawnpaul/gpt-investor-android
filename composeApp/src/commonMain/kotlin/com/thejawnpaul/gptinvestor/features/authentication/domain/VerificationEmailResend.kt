package com.thejawnpaul.gptinvestor.features.authentication.domain

data class VerificationEmailResend(
    val reason: VerificationResendReason,
    val retryAfterSeconds: Long?,
    val message: String?
)

enum class VerificationResendReason(val id: String) {
    Sent("sent"),
    RecentlySent("recently_sent"),
    DailyLimit("daily_limit"),
    Failed("failed"),
    AlreadyVerified("already_verified");

    companion object {
        fun from(id: String?): VerificationResendReason = entries.firstOrNull { it.id == id } ?: Failed
    }
}
