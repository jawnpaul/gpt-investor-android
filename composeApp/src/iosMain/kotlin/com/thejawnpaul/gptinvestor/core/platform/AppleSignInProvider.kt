package com.thejawnpaul.gptinvestor.core.platform

import org.koin.core.module.Module
import org.koin.dsl.module

interface AppleSignInProvider {
    fun signInWithApple(
        onSuccess: (idToken: String, nonce: String, givenName: String?, familyName: String?) -> Unit,
        onError: (message: String) -> Unit
    )
}

fun appleSignInProviderModule(provider: AppleSignInProvider): Module = module {
    single<AppleSignInProvider> { provider }
}
