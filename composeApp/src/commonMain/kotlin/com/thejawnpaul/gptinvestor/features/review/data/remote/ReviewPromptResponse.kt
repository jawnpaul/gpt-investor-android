package com.thejawnpaul.gptinvestor.features.review.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ReviewPromptResponse(@SerialName("moments") val moments: List<String>? = null)

@Serializable
data class ReviewPromptShownResponse(@SerialName("shown") val shown: Boolean? = null)
