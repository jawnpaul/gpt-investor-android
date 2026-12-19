package com.thejawnpaul.gptinvestor.features.authentication.domain

import com.thejawnpaul.gptinvestor.core.preferences.AppPreferences
import com.thejawnpaul.gptinvestor.core.session.SessionLimitNotifier
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

class UnauthorizedCallbackImplTest {

    private val authenticationRepository: AuthenticationRepository = mockk()
    private val appPreferences: AppPreferences = mockk()
    private val sessionLimitNotifier: SessionLimitNotifier = mockk(relaxed = true)

    @Before
    fun setUp() {
        startKoin {
            modules(
                module {
                    single { authenticationRepository }
                    single { appPreferences }
                    single { sessionLimitNotifier }
                }
            )
        }
        coEvery { authenticationRepository.signOut(any()) } returns Result.success(Unit)
    }

    @After
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun `should sign a user out as an expired session, keeping their settings`() {
        every { appPreferences.isGuestLoggedIn } returns flowOf(false)
        every { appPreferences.isUserLoggedIn } returns flowOf(true)

        UnauthorizedCallbackImpl().onUnauthorized()

        coVerify(exactly = 1) { authenticationRepository.signOut(sessionExpired = true) }
    }

    @Test
    fun `should not sign a guest out when their session expires`() {
        every { appPreferences.isGuestLoggedIn } returns flowOf(true)

        UnauthorizedCallbackImpl().onUnauthorized()

        coVerify(exactly = 0) { authenticationRepository.signOut(any()) }
    }
}
