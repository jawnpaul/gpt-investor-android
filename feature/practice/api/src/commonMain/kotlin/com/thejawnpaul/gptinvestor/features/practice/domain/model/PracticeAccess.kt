package com.thejawnpaul.gptinvestor.features.practice.domain.model

data class PracticeAccess(val isOn: Boolean, val markets: List<PracticeMarket>, val startingCash: Money? = null) {
    companion object {
        val Off = PracticeAccess(isOn = false, markets = emptyList())
    }
}
