package com.thejawnpaul.gptinvestor.core.session

const val SESSION_LIMIT_EVENT = "guest-session-expired"
const val SESSION_ERROR_TOKEN = "guest_token"
const val SESSION_ERROR_QUOTA = "guest_limit"
const val SESSION_ERROR_EXPIRED = "guest_session"

val SessionKind.userType: String
    get() = if (this == SessionKind.Guest) "guest" else "authenticated"

val SessionKind.userTypeWithOnboarding: String
    get() = when (this) {
        SessionKind.Registered -> "authenticated"
        SessionKind.Guest -> "guest"
        SessionKind.Onboarding -> "onboarding"
    }

val SessionKind.onboardingUserType: String
    get() = if (this == SessionKind.Registered) "registered" else "guest"
