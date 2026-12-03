package com.thejawnpaul.gptinvestor.features.breakdown.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class BreakdownStatusResponse(@SerialName("joined") val joined: Boolean = false)
