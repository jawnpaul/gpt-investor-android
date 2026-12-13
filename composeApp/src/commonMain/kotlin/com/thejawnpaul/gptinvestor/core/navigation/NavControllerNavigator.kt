package com.thejawnpaul.gptinvestor.core.navigation

import androidx.navigation.NavHostController
import com.thejawnpaul.gptinvestor.appLinkFromWebLink
import com.thejawnpaul.gptinvestor.core.platform.PlatformActions
import com.thejawnpaul.gptinvestor.features.guest.presentation.GuestScreen
import com.thejawnpaul.gptinvestor.getNavigationRouteFromDeepLink
import org.koin.core.Koin

internal class NavControllerNavigator(
    private val navController: NavHostController,
    private val platformActions: PlatformActions,
    private val isGuest: () -> Boolean
) : Navigator {

    override fun navigate(route: String, options: NavigateOptions) {
        if (options.clearBackStack) {
            navController.navigateClearingBackStack(route)
            return
        }
        navController.navigate(route) {
            options.popUpToRoute?.let { popUpTo(it) { inclusive = options.inclusive } }
            launchSingleTop = options.launchSingleTop
        }
    }

    override fun navigateToTab(route: String) {
        val homeRoute = if (isGuest()) GuestScreen.GuestHomeTab.route else Screen.HomeTabScreen.route
        navController.navigateToTab(route, homeRoute)
    }

    override fun popBackStack(): Boolean = navController.popBackStack()

    override fun navigateUp(): Boolean = navController.navigateUp()

    override fun previousRoute(): String? = navController.previousBackStackEntry?.destination?.route

    override fun openLink(link: String) {
        val isInAppLink = link.startsWith(APP_LINK_PREFIX) || appLinkFromWebLink(link) != null
        if (!isInAppLink) {
            platformActions.openUrl(link)
            return
        }
        val route = getNavigationRouteFromDeepLink(link, isGuest())
        if (isBottomTabRoute(route)) navigateToTab(route) else navController.navigate(route)
    }

    private companion object {
        const val APP_LINK_PREFIX = "app://gpt-investor/"
    }
}

internal fun Koin.registeredPages(): List<Page> = getAll<PageProvider>().flatMap { it.pages }
