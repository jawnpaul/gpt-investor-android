package com.thejawnpaul.gptinvestor.core.platform

interface AppleSignInProvider {
    fun signInWithApple(
        onSuccess: (idToken: String, nonce: String, givenName: String?, familyName: String?) -> Unit,
        onError: (message: String) -> Unit
    )
}
