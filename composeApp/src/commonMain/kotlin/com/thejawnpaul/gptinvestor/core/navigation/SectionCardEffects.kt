package com.thejawnpaul.gptinvestor.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavHostController
import com.thejawnpaul.gptinvestor.Res
import com.thejawnpaul.gptinvestor.features.practice.domain.PracticeTrading
import com.thejawnpaul.gptinvestor.features.practice.domain.TradeMessageAction
import com.thejawnpaul.gptinvestor.share
import com.thejawnpaul.gptinvestor.theme.components.GiIcons
import com.thejawnpaul.gptinvestor.theme.components.GiToastResult
import com.thejawnpaul.gptinvestor.theme.components.GiToastState
import com.thejawnpaul.gptinvestor.view
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.koin.compose.koinInject

@Composable
internal fun SectionLinkEffect(links: Flow<String>, navigator: Navigator) {
    LaunchedEffect(links, navigator) {
        links.collect(navigator::openLink)
    }
}

@Composable
internal fun PracticeResultEffect(toastState: GiToastState, navController: NavHostController) {
    val practiceTrading = koinInject<PracticeTrading>()
    LaunchedEffect(practiceTrading) {
        practiceTrading.results.collect { result ->
            launch {
                val action = result.action
                val tapped = toastState.show(
                    message = result.text,
                    icon = if (result.isQueued) GiIcons.clock else GiIcons.checkCircle,
                    actionText = when (action) {
                        TradeMessageAction.ViewPortfolio -> getString(Res.string.view)
                        is TradeMessageAction.Share -> getString(Res.string.share)
                        null -> null
                    }
                )
                if (tapped == GiToastResult.ActionPerformed) {
                    when (action) {
                        TradeMessageAction.ViewPortfolio -> {
                            practiceTrading.openPortfolio(PORTFOLIO_SOURCE_TRADE_TOAST)
                            navController.navigateToTab(Screen.WatchlistTabScreen.route, Screen.HomeTabScreen.route)
                        }
                        is TradeMessageAction.Share -> action.run()
                        null -> Unit
                    }
                }
            }
        }
    }
}

private const val PORTFOLIO_SOURCE_TRADE_TOAST = "trade_toast"
