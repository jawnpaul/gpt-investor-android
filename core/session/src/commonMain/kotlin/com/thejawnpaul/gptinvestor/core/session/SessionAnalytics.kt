package com.thejawnpaul.gptinvestor.core.session

const val SESSION_LIMIT_EVENT = "guest-session-expired"

val SessionKind.userType: String
    get() = if (this == SessionKind.Guest) "guest" else "authenticated"

val SessionKind.userTypeWithOnboarding: String
    get() = when (this) {
        SessionKind.Registered -> "authenticated"
        SessionKind.Guest -> "guest"
        SessionKind.Onboarding -> "onboarding"
    }
