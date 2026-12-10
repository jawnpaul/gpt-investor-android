package com.thejawnpaul.gptinvestor.core.platform

import org.koin.core.module.Module
import org.koin.dsl.module

interface StoreReviewProvider {
    fun requestReview(): Boolean
}

fun storeReviewProviderModule(provider: StoreReviewProvider): Module = module {
    single<StoreReviewProvider> { provider }
}
