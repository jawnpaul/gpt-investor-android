package com.thejawnpaul.gptinvestor.core.platform

interface StoreReviewRequester {
    val isAvailable: Boolean

    suspend fun requestReview(): Boolean
}
