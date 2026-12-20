package com.thejawnpaul.gptinvestor.features.investor.presentation.ui.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.thejawnpaul.gptinvestor.features.investor.presentation.state.HomePortfolioUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.PracticePortfolioCard
import com.thejawnpaul.gptinvestor.theme.GiRadius
import com.thejawnpaul.gptinvestor.theme.components.GiSkeleton
import com.thejawnpaul.gptinvestor.theme.rememberGiStateFade

private val PortfolioCardHeight = 114.dp

@Composable
fun HomePortfolioSection(portfolio: HomePortfolioUi, onClick: () -> Unit, modifier: Modifier = Modifier) {
    AnimatedContent(
        targetState = portfolio,
        modifier = modifier,
        transitionSpec = rememberGiStateFade(),
        contentKey = { it::class },
        label = "homePortfolio"
    ) { current ->
        when (current) {
            HomePortfolioUi.Loading -> GiSkeleton(
                modifier = Modifier.fillMaxWidth().height(PortfolioCardHeight),
                shape = GiRadius.lg
            )
            HomePortfolioUi.Hidden -> Unit
            is HomePortfolioUi.Ready -> PracticePortfolioCard(
                total = current.summary.total,
                returnPct = current.summary.returnPct,
                waitingOrder = current.summary.waitingOrder,
                onClick = onClick
            )
        }
    }
}
