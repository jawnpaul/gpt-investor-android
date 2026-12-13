package com.thejawnpaul.gptinvestor.features.guest.domain

import com.thejawnpaul.gptinvestor.core.session.LockedAction
import com.thejawnpaul.gptinvestor.core.session.LockedActionHandler
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import org.koin.core.annotation.Singleton

@Singleton(binds = [LockedActionHandler::class])
internal class GuestLockedActionHandler : LockedActionHandler {
    private val _actions = MutableSharedFlow<LockedAction>(extraBufferCapacity = 1)
    val actions: SharedFlow<LockedAction> = _actions.asSharedFlow()

    override fun onLockedAction(action: LockedAction) {
        _actions.tryEmit(action)
    }
}
