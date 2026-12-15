package com.thejawnpaul.gptinvestor.core.session

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import org.koin.core.annotation.Singleton

enum class SessionLimitReason { Expired, Limit, QuestionLimit }
enum class SessionLimitSource { Request, Launch, Stream }

data class SessionLimitEvent(val reason: SessionLimitReason, val source: SessionLimitSource, val ticker: String? = null)

@Singleton
class SessionLimitNotifier {
    private val _signal = MutableSharedFlow<SessionLimitEvent>(extraBufferCapacity = 1)
    val signal: SharedFlow<SessionLimitEvent> = _signal.asSharedFlow()

    fun notify(event: SessionLimitEvent) {
        _signal.tryEmit(event)
    }
}
