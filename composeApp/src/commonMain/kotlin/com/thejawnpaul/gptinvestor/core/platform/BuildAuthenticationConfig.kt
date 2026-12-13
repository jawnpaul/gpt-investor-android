package com.thejawnpaul.gptinvestor.core.platform

import com.thejawnpaul.gptinvestor.features.authentication.AuthenticationConfig
import com.thejawnpaul.gptinvestor.shared.BuildConfig
import org.koin.core.annotation.Singleton

@Singleton(binds = [AuthenticationConfig::class])
class BuildAuthenticationConfig : AuthenticationConfig {
    override val webClientId: String = BuildConfig.WEB_CLIENT_ID
}
