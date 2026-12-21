package com.thejawnpaul.gptinvestor.features.practice.domain.model

import kotlin.time.Instant

data class PracticeMarket(
    val market: String,
    val currency: String,
    val fractionalShares: Boolean,
    val isOpen: Boolean,
    val nextOpen: Instant?,
    val minimumBuy: Money,
    val fillsAtClose: Boolean = false
)
