package com.thejawnpaul.gptinvestor.features.guest.domain

import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.api.parseApiError
import com.thejawnpaul.gptinvestor.core.preferences.AppPreferences
import com.thejawnpaul.gptinvestor.features.authentication.GuestSessionStarter
import com.thejawnpaul.gptinvestor.features.guest.data.GuestApiService
import com.thejawnpaul.gptinvestor.remote.BearerTokenManager
import com.thejawnpaul.gptinvestor.remote.GuestTokenRequest
import com.thejawnpaul.gptinvestor.remote.TokenStorage
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.installations.installations
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton

private const val EVENT_GUEST_SESSION_START = "guest-session-start"

@Singleton(binds = [GuestSessionStarter::class])
internal class GuestSessionStarterImpl(
    private val apiService: GuestApiService,
    @Provided private val tokenStorage: TokenStorage,
    @Provided private val bearerTokenManager: BearerTokenManager,
    @Provided private val preferences: AppPreferences,
    @Provided private val analyticsLogger: AnalyticsLogger
) : GuestSessionStarter {
    override suspend fun start(): Result<String> = try {
        val id = Firebase.installations.getId()
        val response = apiService.guestLogin(request = GuestTokenRequest(uniqueId = id))
        if (response.isSuccessful) {
            response.body?.let { guestLoginResponse ->
                tokenStorage.saveAccessToken(guestLoginResponse.accessToken ?: "")
                bearerTokenManager.clearCache()
                preferences.setIsGuestLoggedIn(true)
                analyticsLogger.logEvent(eventName = EVENT_GUEST_SESSION_START, params = mapOf())
                Result.success(guestLoginResponse.message ?: "Guest login successful")
            } ?: Result.failure(Exception(response.body?.message ?: "Guest login failed"))
        } else {
            Result.failure(Exception(parseApiError(response.errorBody).message ?: "Guest login failed"))
        }
    } catch (e: Exception) {
        Result.failure(e)
    }
}
