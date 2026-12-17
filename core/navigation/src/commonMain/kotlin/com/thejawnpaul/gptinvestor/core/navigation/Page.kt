package com.thejawnpaul.gptinvestor.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDeepLink

class Page(
    val route: String,
    val arguments: List<NamedNavArgument> = emptyList(),
    val deepLinks: List<NavDeepLink> = emptyList(),
    val content: @Composable PageScope.(NavBackStackEntry) -> Unit
)

interface PageProvider {
    val pages: List<Page>
}

interface PageScope {
    val navigator: Navigator

    fun showMessage(message: String, icon: ImageVector? = null)
}
