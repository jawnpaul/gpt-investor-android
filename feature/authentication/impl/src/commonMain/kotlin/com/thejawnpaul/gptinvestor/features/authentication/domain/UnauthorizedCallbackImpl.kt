package com.thejawnpaul.gptinvestor.features.authentication.domain

import com.thejawnpaul.gptinvestor.core.preferences.AppPreferences
import com.thejawnpaul.gptinvestor.core.session.SessionLimitEvent
import com.thejawnpaul.gptinvestor.core.session.SessionLimitNotifier
import com.thejawnpaul.gptinvestor.core.session.SessionLimitReason
import com.thejawnpaul.gptinvestor.core.session.SessionLimitSource
import com.thejawnpaul.gptinvestor.remote.UnauthorizedCallback
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.installations.installations
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.koin.core.annotation.Singleton
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

@Singleton(binds = [UnauthorizedCallback::class])
internal class UnauthorizedCallbackImpl :
    UnauthorizedCallback,
    KoinComponent {
    private val authenticationRepository: AuthenticationRepository by inject()
    private val appPreferences: AppPreferences by inject()
    private val sessionLimitNotifier: SessionLimitNotifier by inject()

    override fun onUnauthorized() {
        runBlocking {
            val isGuest = appPreferences.isGuestLoggedIn.first() == true
            if (isGuest) {
                sessionLimitNotifier.notify(
                    SessionLimitEvent(
                        reason = SessionLimitReason.Expired,
                        source = SessionLimitSource.Request
                    )
                )
            } else if (appPreferences.isUserLoggedIn.first() == true) {
                authenticationRepository.signOut(sessionExpired = true)
            }
        }
    }

    override suspend fun guestUniqueId(): String? = try {
        Firebase.installations.getId()
    } catch (_: Exception) {
        null
    }
}
