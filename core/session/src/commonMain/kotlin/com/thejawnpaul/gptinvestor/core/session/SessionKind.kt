package com.thejawnpaul.gptinvestor.core.session

import kotlinx.coroutines.flow.Flow

enum class SessionKind {
    Registered,
    Guest,
    Onboarding
}

interface SessionKindProvider {
    val sessionKind: Flow<SessionKind>
}
