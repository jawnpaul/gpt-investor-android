package com.thejawnpaul.gptinvestor.core.session

sealed interface LockedAction {
    data class AddToWatchlist(val ticker: String, val source: String) : LockedAction

    data object InteractWithTidbit : LockedAction

    data class TradePractice(val ticker: String, val source: String) : LockedAction
}

interface LockedActionHandler {
    fun onLockedAction(action: LockedAction)
}
