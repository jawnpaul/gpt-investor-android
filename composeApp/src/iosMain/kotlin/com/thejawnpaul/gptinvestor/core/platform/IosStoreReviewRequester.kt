package com.thejawnpaul.gptinvestor.core.platform

import org.koin.core.annotation.Singleton

@Singleton(binds = [StoreReviewRequester::class])
class IosStoreReviewRequester : StoreReviewRequester {
    override val isAvailable = false

    override suspend fun requestReview() = false
}
