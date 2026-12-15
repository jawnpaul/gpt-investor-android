package com.thejawnpaul.gptinvestor.features.breakdown.presentation.state

data class BreakdownUiState(
    val isReady: Boolean = false,
    val canJoinWaitlist: Boolean = true,
    val joined: Boolean = false,
    val joining: Boolean = false,
    val joinFailed: Boolean = false,
    val email: String? = null
) {
    val isJoinBusy: Boolean get() = joining

    val canJoin: Boolean get() = isReady && !joining && !joined
}
