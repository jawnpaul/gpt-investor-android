package com.thejawnpaul.gptinvestor.core.platform

import org.koin.core.module.Module
import org.koin.dsl.module

fun appleSignInProviderModule(provider: AppleSignInProvider): Module = module {
    single<AppleSignInProvider> { provider }
}
