package com.thejawnpaul.gptinvestor.core.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.mohamedrejeb.calf.ui.ExperimentalCalfUiApi
import com.mohamedrejeb.calf.ui.navigation.AdaptiveNavigationBar
import com.mohamedrejeb.calf.ui.navigation.UIKitTabBarConfiguration
import com.mohamedrejeb.calf.ui.navigation.UIKitUITabBarItem
import com.mohamedrejeb.calf.ui.uikit.UIKitImage
import com.thejawnpaul.gptinvestor.Res
import com.thejawnpaul.gptinvestor.core.platform.ApplyTabBarAppearance
import com.thejawnpaul.gptinvestor.core.platform.isIos
import com.thejawnpaul.gptinvestor.discover
import com.thejawnpaul.gptinvestor.home
import com.thejawnpaul.gptinvestor.profile
import com.thejawnpaul.gptinvestor.theme.GiMotion
import com.thejawnpaul.gptinvestor.theme.GiTheme
import com.thejawnpaul.gptinvestor.theme.components.GiBottomNav
import com.thejawnpaul.gptinvestor.theme.components.GiBottomNavItem
import com.thejawnpaul.gptinvestor.theme.components.GiIcons
import com.thejawnpaul.gptinvestor.theme.isReducedMotionEnabled
import com.thejawnpaul.gptinvestor.watchlist_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private data class BottomNavItem(
    val label: StringResource,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
    val route: String,
    val matchingRoutes: Set<String>
)

private val bottomNavItems = listOf(
    BottomNavItem(
        label = Res.string.home,
        icon = GiIcons.house,
        selectedIcon = GiIcons.houseFill,
        route = Screen.HomeTabScreen.route,
        matchingRoutes = setOf(Screen.HomeTabScreen.route)
    ),
    BottomNavItem(
        label = Res.string.discover,
        icon = GiIcons.compass,
        selectedIcon = GiIcons.compassFill,
        route = Screen.DiscoverTabScreen.route,
        matchingRoutes = setOf(Screen.DiscoverTabScreen.route)
    ),
    BottomNavItem(
        label = Res.string.watchlist_title,
        icon = GiIcons.star,
        selectedIcon = GiIcons.starFill,
        route = Screen.WatchlistTabScreen.route,
        matchingRoutes = setOf(Screen.WatchlistTabScreen.route)
    ),
    BottomNavItem(
        label = Res.string.profile,
        icon = GiIcons.user,
        selectedIcon = GiIcons.userFill,
        route = Screen.ProfileTabScreen.route,
        matchingRoutes = setOf(Screen.ProfileTabScreen.route)
    )
)

internal fun NavController.navigateToTab(route: String, homeRoute: String) {
    navigate(route) {
        popUpTo(homeRoute) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

internal fun NavController.navigateToTabRoot(route: String, homeRoute: String) {
    navigateToTab(route, homeRoute)
    popBackStack(route, inclusive = false)
}

fun isBottomTabRoute(route: String?): Boolean {
    val path = route?.substringBefore('?') ?: return false
    return bottomNavItems.any { item -> item.matchingRoutes.any { it.substringBefore('?') == path } }
}

@OptIn(ExperimentalCalfUiApi::class)
@Composable
fun BottomNavBar(navController: NavController, modifier: Modifier = Modifier) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val routeIndex = bottomNavItems.indexOfFirst { currentRoute in it.matchingRoutes }
    var lastTab by remember { mutableStateOf(routeIndex) }
    val shownTab = if (routeIndex >= 0) routeIndex else lastTab
    SideEffect { lastTab = shownTab }

    val reducedMotion = isReducedMotionEnabled()
    AnimatedVisibility(
        visible = routeIndex >= 0,
        modifier = modifier,
        enter = if (reducedMotion) {
            EnterTransition.None
        } else {
            expandVertically(GiMotion.smooth(), expandFrom = Alignment.Top) +
                slideInVertically(GiMotion.smooth()) { it }
        },
        exit = if (reducedMotion) {
            ExitTransition.None
        } else {
            shrinkVertically(GiMotion.smooth(), shrinkTowards = Alignment.Top) +
                slideOutVertically(GiMotion.smooth()) { it }
        }
    ) {
        BottomNavBarContent(navController = navController, selectedIndex = shownTab)
    }
}

@Composable
private fun BottomNavBarContent(navController: NavController, selectedIndex: Int, modifier: Modifier = Modifier) {
    val labels = bottomNavItems.map { stringResource(it.label) }

    val navigateTo: (BottomNavItem) -> Unit = { item ->
        navController.navigateToTab(item.route, Screen.HomeTabScreen.route)
    }

    if (isIos) {
        ApplyTabBarAppearance(background = GiTheme.colors.raised, line = GiTheme.colors.line)
        AdaptiveNavigationBar(
            modifier = modifier,
            iosItems = bottomNavItems.mapIndexed { index, item ->
                UIKitUITabBarItem(
                    title = labels[index],
                    image = UIKitImage.Vector(item.icon),
                    selectedImage = UIKitImage.Vector(item.selectedIcon)
                )
            },
            iosSelectedIndex = selectedIndex,
            iosOnItemSelected = { navigateTo(bottomNavItems[it]) },
            iosConfiguration = UIKitTabBarConfiguration(
                selectedItemColor = GiTheme.colors.violet,
                unselectedItemColor = GiTheme.colors.muted
            )
        ) {}
    } else {
        GiBottomNav(modifier = modifier) {
            bottomNavItems.forEachIndexed { index, item ->
                GiBottomNavItem(
                    label = labels[index],
                    icon = item.icon,
                    selectedIcon = item.selectedIcon,
                    selected = index == selectedIndex,
                    onClick = { navigateTo(item) }
                )
            }
        }
    }
}
