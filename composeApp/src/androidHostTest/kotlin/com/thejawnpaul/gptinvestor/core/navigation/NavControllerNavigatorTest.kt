package com.thejawnpaul.gptinvestor.core.navigation

import androidx.navigation.NavGraph
import androidx.navigation.NavHostController
import androidx.navigation.NavOptions
import androidx.navigation.NavOptionsBuilder
import androidx.navigation.navOptions
import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.core.platform.PlatformActions
import com.thejawnpaul.gptinvestor.features.guest.presentation.GuestScreen
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.slot
import io.mockk.verify
import org.junit.Before
import org.junit.Test

class NavControllerNavigatorTest {

    private val navController = mockk<NavHostController>(relaxed = true)
    private val platformActions = mockk<PlatformActions>(relaxed = true)
    private val builder = slot<NavOptionsBuilder.() -> Unit>()
    private var isGuest = false
    private val navigator = NavControllerNavigator(navController, platformActions) { isGuest }

    @Before
    fun setUp() {
        every { navController.navigate(any<String>(), capture(builder)) } just runs
        val graph = mockk<NavGraph> { every { id } returns GRAPH_ID }
        every { navController.graph } returns graph
    }

    private fun capturedOptions(): NavOptions = navOptions(builder.captured)

    @Test
    fun `should navigate with default options`() {
        navigator.navigate("target")

        verify { navController.navigate("target", any<NavOptionsBuilder.() -> Unit>()) }
        val options = capturedOptions()
        assertThat(options.popUpToRoute).isNull()
        assertThat(options.shouldLaunchSingleTop()).isFalse()
    }

    @Test
    fun `should pop up to route without inclusive`() {
        navigator.navigate("target", NavigateOptions(popUpToRoute = "start"))

        val options = capturedOptions()
        assertThat(options.popUpToRoute).isEqualTo("start")
        assertThat(options.isPopUpToInclusive()).isFalse()
    }

    @Test
    fun `should pop up to route inclusive and launch single top`() {
        navigator.navigate("target", NavigateOptions(popUpToRoute = "start", inclusive = true, launchSingleTop = true))

        val options = capturedOptions()
        assertThat(options.popUpToRoute).isEqualTo("start")
        assertThat(options.isPopUpToInclusive()).isTrue()
        assertThat(options.shouldLaunchSingleTop()).isTrue()
    }

    @Test
    fun `should launch single top without popping`() {
        navigator.navigate("target", NavigateOptions(launchSingleTop = true))

        val options = capturedOptions()
        assertThat(options.popUpToRoute).isNull()
        assertThat(options.shouldLaunchSingleTop()).isTrue()
    }

    @Test
    fun `should clear the whole back stack when asked`() {
        navigator.navigate("target", NavigateOptions(popUpToRoute = "ignored", clearBackStack = true))

        val options = capturedOptions()
        assertThat(options.popUpToId).isEqualTo(GRAPH_ID)
        assertThat(options.isPopUpToInclusive()).isTrue()
        assertThat(options.popUpToRoute).isNull()
    }

    @Test
    fun `should switch tabs from the signed in home`() {
        navigator.navigateToTab(Screen.DiscoverTabScreen.route)

        verify { navController.navigate(Screen.DiscoverTabScreen.route, any<NavOptionsBuilder.() -> Unit>()) }
        val options = capturedOptions()
        assertThat(options.popUpToRoute).isEqualTo(Screen.HomeTabScreen.route)
        assertThat(options.shouldPopUpToSaveState()).isTrue()
        assertThat(options.shouldRestoreState()).isTrue()
        assertThat(options.shouldLaunchSingleTop()).isTrue()
    }

    @Test
    fun `should switch tabs from the guest home for guests`() {
        isGuest = true

        navigator.navigateToTab(GuestScreen.GuestHomeTab.route)

        assertThat(capturedOptions().popUpToRoute).isEqualTo(GuestScreen.GuestHomeTab.route)
    }

    @Test
    fun `should pop the back stack`() {
        every { navController.popBackStack() } returns true

        assertThat(navigator.popBackStack()).isTrue()
    }

    @Test
    fun `should open an app link in the app`() {
        navigator.openLink("app://gpt-investor/company_detail_screen/AAPL")

        verify { navController.navigate(Screen.CompanyDetailScreen.createRoute("AAPL"), null, null) }
        verify(exactly = 0) { platformActions.openUrl(any()) }
    }

    @Test
    fun `should open a web brief link in the app`() {
        navigator.openLink("https://gptinvestorapp.com/brief/AAPL")

        verify { navController.navigate(Screen.CompanyDetailScreen.createRoute("AAPL"), null, null) }
        verify(exactly = 0) { platformActions.openUrl(any()) }
    }

    @Test
    fun `should open a guest route for guests`() {
        isGuest = true

        navigator.openLink("app://gpt-investor/company_detail_screen/AAPL")

        verify { navController.navigate(GuestScreen.GuestCompanyDetail.createRoute("AAPL"), null, null) }
    }

    @Test
    fun `should switch tabs for a tab link`() {
        navigator.openLink("app://gpt-investor/discover_tab_screen")

        verify { navController.navigate(Screen.DiscoverTabScreen.route, any<NavOptionsBuilder.() -> Unit>()) }
        assertThat(capturedOptions().popUpToRoute).isEqualTo(Screen.HomeTabScreen.route)
    }

    @Test
    fun `should switch tabs for a guest tab link`() {
        isGuest = true

        navigator.openLink("app://gpt-investor/discover_tab_screen")

        val route = GuestScreen.GuestDiscoverTab.createRoute()
        verify { navController.navigate(route, any<NavOptionsBuilder.() -> Unit>()) }
        assertThat(capturedOptions().popUpToRoute).isEqualTo(GuestScreen.GuestHomeTab.route)
    }

    @Test
    fun `should open an external link outside the app`() {
        navigator.openLink("https://example.com/article")

        verify { platformActions.openUrl("https://example.com/article") }
        verify(exactly = 0) { navController.navigate(any<String>(), any<NavOptionsBuilder.() -> Unit>()) }
    }

    private companion object {
        const val GRAPH_ID = 42
    }
}
