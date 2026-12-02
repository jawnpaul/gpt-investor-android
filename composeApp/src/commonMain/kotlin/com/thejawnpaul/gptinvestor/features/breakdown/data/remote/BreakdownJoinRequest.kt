package com.thejawnpaul.gptinvestor.features.breakdown.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class BreakdownJoinRequest(@SerialName("user_id") val userId: String)
