package com.thejawnpaul.gptinvestor.core.navigation

interface Navigator {
    fun navigate(route: String, options: NavigateOptions = NavigateOptions())

    fun navigateToTab(route: String)

    fun popBackStack(): Boolean

    fun navigateUp(): Boolean

    fun previousRoute(): String?

    fun currentPageId(): String?

    fun openLink(link: String)
}

data class NavigateOptions(
    val popUpToRoute: String? = null,
    val inclusive: Boolean = false,
    val clearBackStack: Boolean = false,
    val launchSingleTop: Boolean = false
)
