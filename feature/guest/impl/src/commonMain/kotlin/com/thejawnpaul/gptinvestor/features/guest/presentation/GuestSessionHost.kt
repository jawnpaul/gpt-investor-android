package com.thejawnpaul.gptinvestor.features.guest.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.navigation.AppOverlay
import com.thejawnpaul.gptinvestor.core.navigation.NavigateOptions
import com.thejawnpaul.gptinvestor.core.navigation.Navigator
import com.thejawnpaul.gptinvestor.core.navigation.PageScope
import com.thejawnpaul.gptinvestor.core.preferences.AppPreferences
import com.thejawnpaul.gptinvestor.core.session.JwtExpiryChecker
import com.thejawnpaul.gptinvestor.core.session.LockedAction
import com.thejawnpaul.gptinvestor.core.session.RateLimitNotifier
import com.thejawnpaul.gptinvestor.core.session.SessionLimitNotifier
import com.thejawnpaul.gptinvestor.core.session.SessionLimitReason
import com.thejawnpaul.gptinvestor.features.authentication.AuthenticationRoutes
import com.thejawnpaul.gptinvestor.features.guest.domain.GuestLockedActionHandler
import com.thejawnpaul.gptinvestor.features.practice.EVENT_PRACTICE_SIGNUP_DISMISSED
import com.thejawnpaul.gptinvestor.features.practice.EVENT_PRACTICE_SIGNUP_TAPPED
import com.thejawnpaul.gptinvestor.features.practice.domain.PracticeAvailability
import com.thejawnpaul.gptinvestor.features.practice.domain.model.Money
import com.thejawnpaul.gptinvestor.remote.TokenStorage
import kotlin.time.Clock
import kotlinx.coroutines.flow.first
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Single

private sealed interface GuestSheet {
    data object RateLimit : GuestSheet

    data class Session(val reason: SessionLimitReason) : GuestSheet

    data object LockedAction : GuestSheet

    data class Practice(val ticker: String, val source: String, val startingCash: Money?) : GuestSheet
}

@Single(binds = [AppOverlay::class])
internal class GuestSessionHost(
    @Provided private val preferences: AppPreferences,
    @Provided private val tokenStorage: TokenStorage,
    @Provided private val rateLimitNotifier: RateLimitNotifier,
    @Provided private val sessionNotifier: SessionLimitNotifier,
    @Provided private val practiceAvailability: PracticeAvailability,
    @Provided private val analyticsLogger: AnalyticsLogger,
    private val lockedActionHandler: GuestLockedActionHandler
) : AppOverlay {

    @Composable
    override fun PageScope.Content() {
        val isGuest by preferences.isGuestLoggedIn.collectAsState(initial = false)
        val isUserSignedIn by preferences.isUserLoggedIn.collectAsState(initial = false)
        val currentIsGuest by rememberUpdatedState(isGuest == true)
        var sheet by remember { mutableStateOf<GuestSheet?>(null) }
        var pendingReturnTicker by remember { mutableStateOf<String?>(null) }

        LaunchedEffect(Unit) {
            rateLimitNotifier.signal.collect {
                if (sheet == null && currentIsGuest) sheet = GuestSheet.RateLimit
            }
        }

        LaunchedEffect(Unit) {
            sessionNotifier.signal.collect { event ->
                if (sheet !is GuestSheet.Session && currentIsGuest) {
                    pendingReturnTicker = event.ticker
                    sheet = GuestSheet.Session(event.reason)
                }
            }
        }

        LaunchedEffect(Unit) {
            lockedActionHandler.actions.collect { action ->
                if (sheet == null && currentIsGuest) {
                    sheet = if (action is LockedAction.TradePractice) {
                        GuestSheet.Practice(
                            ticker = action.ticker,
                            source = action.source,
                            startingCash = practiceAvailability.access.first().startingCash
                        )
                    } else {
                        GuestSheet.LockedAction
                    }
                }
            }
        }

        LaunchedEffect(Unit) {
            if (preferences.isGuestLoggedIn.first() == true) {
                val token = tokenStorage.getAccessToken()
                val isExpired = token != null && JwtExpiryChecker.isExpired(token, Clock.System.now().epochSeconds)
                if (isExpired && sheet !is GuestSheet.Session) sheet = GuestSheet.Session(SessionLimitReason.Expired)
            }
        }

        LaunchedEffect(isUserSignedIn, isGuest) {
            val ticker = pendingReturnTicker
            if (isUserSignedIn == true && isGuest != true && ticker != null) {
                pendingReturnTicker = null
                navigator.openLink("app://gpt-investor/company_detail_screen/$ticker")
            }
        }

        val onSignUp = {
            sheet = null
            navigator.clearTo(AuthenticationRoutes.SIGN_UP)
        }
        val onLogin = {
            sheet = null
            navigator.clearTo(AuthenticationRoutes.LOGIN)
        }
        when (val current = sheet) {
            GuestSheet.RateLimit -> GuestRateLimitBottomSheet(onDismiss = { sheet = null }, onSignIn = onSignUp)

            is GuestSheet.Session -> GuestSessionExpiredSheet(
                reason = current.reason,
                onDismiss = { sheet = null },
                onSignUp = onSignUp,
                onLogin = onLogin
            )

            GuestSheet.LockedAction -> GuestLockedActionSheet(
                onDismiss = { sheet = null },
                onSignUp = onSignUp,
                onLogin = onLogin
            )

            is GuestSheet.Practice -> {
                val params = mapOf("ticker" to current.ticker, "source" to current.source)
                GuestPracticeSheet(
                    startingCash = current.startingCash,
                    onDismiss = {
                        analyticsLogger.logEvent(EVENT_PRACTICE_SIGNUP_DISMISSED, params)
                        sheet = null
                    },
                    onSignUp = {
                        analyticsLogger.logEvent(EVENT_PRACTICE_SIGNUP_TAPPED, params)
                        onSignUp()
                    }
                )
            }

            null -> Unit
        }
    }
}

private fun Navigator.clearTo(route: String) = navigate(route, NavigateOptions(clearBackStack = true))
