@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.thejawnpaul.gptinvestor.core.navigation

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.thejawnpaul.gptinvestor.core.platform.PlatformActions
import com.thejawnpaul.gptinvestor.core.platform.ToastMessenger
import com.thejawnpaul.gptinvestor.core.session.CapabilityProvider
import com.thejawnpaul.gptinvestor.core.session.UserCapabilities
import com.thejawnpaul.gptinvestor.features.authentication.AuthenticationRoutes
import com.thejawnpaul.gptinvestor.features.premium.presentation.ui.PremiumSheet
import com.thejawnpaul.gptinvestor.features.premium.presentation.viewmodel.PremiumViewModel
import com.thejawnpaul.gptinvestor.theme.GiSpace
import com.thejawnpaul.gptinvestor.theme.components.GiToastHost
import com.thejawnpaul.gptinvestor.theme.components.GiToastResult
import com.thejawnpaul.gptinvestor.theme.components.rememberGiToastState
import com.thejawnpaul.gptinvestor.theme.giAuthColors
import kotlinx.coroutines.launch
import org.koin.compose.getKoin
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SetUpNavGraph(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    hasSession: Boolean = false,
    hasCompletedOnboarding: Boolean = false,
    onAuthEntry: Boolean = false
) {
    val platformActions: PlatformActions = koinInject()
    val toastMessenger: ToastMessenger = koinInject()
    val toastState = rememberGiToastState()
    val premiumViewModel = koinViewModel<PremiumViewModel>()
    val premiumState by premiumViewModel.state.collectAsState()

    val capabilityProvider: CapabilityProvider = koinInject()
    val capabilities by capabilityProvider.capabilities.collectAsState(UserCapabilities())
    val currentCapabilities by rememberUpdatedState(capabilities)
    val koin = getKoin()
    val pages = remember(koin) { koin.registeredPages() }
    val overlays = remember(koin) { koin.getAll<AppOverlay>() }
    val pageScope = remember(navController, platformActions) {
        val navigator = NavControllerNavigator(navController, platformActions) { currentCapabilities }
        object : PageScope {
            override val navigator: Navigator = navigator

            override fun showMessage(message: String) = platformActions.showMessage(message)
        }
    }

    val startDestination = remember {
        initialDestination(
            hasSession,
            hasCompletedOnboarding
        )
    }

    LaunchedEffect(toastMessenger, toastState) {
        toastMessenger.messages.collect { toast ->
            launch {
                val result = toastState.show(message = toast.message, icon = toast.icon, actionText = toast.actionText)
                if (result == GiToastResult.ActionPerformed) toast.onAction()
            }
        }
    }

    if (premiumState.isVisible) {
        PremiumSheet(
            state = premiumState,
            onDismiss = premiumViewModel::dismiss,
            onPurchase = premiumViewModel::purchase
        )
    }

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0),
        containerColor = if (onAuthEntry) giAuthColors.bg else MaterialTheme.colorScheme.background,
        bottomBar = { BottomNavBar(navController) }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            SharedTransitionLayout {
                CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                    NavHost(
                        navController = navController,
                        startDestination = startDestination,
                        enterTransition = navEnterTransition,
                        exitTransition = navExitTransition,
                        popEnterTransition = navPopEnterTransition,
                        popExitTransition = navPopExitTransition,
                        modifier = Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding)
                    ) {
                        onboardingNavGraph(navController)
                        investorNavGraph(navController)
                        discoverNavGraph(navController)
                        browseStocksNavGraph(navController)
                        companyNavGraph(navController, platformActions)
                        conversationNavGraph(navController, platformActions)
                        historyNavGraph(navController, platformActions)
                        topPickNavGraph(navController, platformActions)
                        newsNavGraph(navController, platformActions)
                        tidbitNavGraph(navController, platformActions)
                        settingsNavGraph(navController)
                        searchNavGraph(navController)
                        trendingNavGraph(navController)
                        watchlistNavGraph(navController, platformActions)
                        profileNavGraph(navController, platformActions)
                        pages.forEach { page ->
                            composable(page.route, page.arguments, page.deepLinks) { entry ->
                                page.content(pageScope, entry)
                            }
                        }
                    }
                }
            }

            overlays.forEach { overlay ->
                with(overlay) { pageScope.Content() }
            }

            GiToastHost(
                state = toastState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                    .padding(horizontal = GiSpace.gutter, vertical = GiSpace.x4)
            )
        }
    }

    LaunchedEffect(hasSession) {
        val currentRoute = navController.currentDestination?.route ?: return@LaunchedEffect
        if (hasSession) {
            if (currentRoute == AuthenticationRoutes.LANDING ||
                currentRoute == Screen.OnboardingScreen.route
            ) {
                navigateToHome(navController, currentRoute)
            }
        } else {
            val currentRoute = navController.currentDestination?.route
            if (currentRoute != Screen.OnboardingScreen.route) {
                navController.navigate(AuthenticationRoutes.LANDING) {
                    popUpTo(0) { inclusive = true }
                }
            }
        }
    }
}

private fun initialDestination(hasSession: Boolean, hasCompletedOnboarding: Boolean): String = when {
    hasSession -> Screen.HomeTabScreen.route
    !hasCompletedOnboarding -> Screen.OnboardingScreen.route
    else -> AuthenticationRoutes.LANDING
}

internal fun navigateToHome(navController: NavHostController, popUpToRoute: String) {
    navController.navigate(Screen.HomeTabScreen.route) {
        popUpTo(popUpToRoute) { inclusive = true }
    }
}

internal fun NavHostController.navigateClearingBackStack(route: String) {
    navigate(route) {
        popUpTo(graph.id) { inclusive = true }
    }
}
