package com.thejawnpaul.gptinvestor.core.session

import kotlinx.coroutines.flow.Flow

enum class SessionKind {
    Registered,
    Guest,
    Onboarding
}

val SessionKind.isTemporary: Boolean
    get() = this == SessionKind.Guest

interface SessionKindProvider {
    val sessionKind: Flow<SessionKind>
}

val SessionKind.hasSession: Boolean get() = this != SessionKind.Onboarding
