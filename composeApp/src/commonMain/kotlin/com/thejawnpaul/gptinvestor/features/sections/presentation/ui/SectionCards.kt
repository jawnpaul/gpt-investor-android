package com.thejawnpaul.gptinvestor.features.sections.presentation.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onVisibilityChanged
import com.thejawnpaul.gptinvestor.features.practice.presentation.buyWaitingText
import com.thejawnpaul.gptinvestor.features.practice.presentation.holdingText
import com.thejawnpaul.gptinvestor.features.sections.presentation.state.SectionCardsEvent
import com.thejawnpaul.gptinvestor.features.sections.presentation.state.SectionCardsUi
import com.thejawnpaul.gptinvestor.features.sections.presentation.state.SectionStockLine
import com.thejawnpaul.gptinvestor.features.sections.presentation.state.SectionStockUi
import com.thejawnpaul.gptinvestor.theme.components.GiDivider
import com.thejawnpaul.gptinvestor.theme.components.GiListGroup

@Composable
fun SectionCards(
    messageId: Long,
    stocks: List<SectionStockUi>,
    onCompanyClick: (ticker: String) -> Unit,
    onEvent: (SectionCardsEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    GiListGroup(modifier = modifier) {
        stocks.forEachIndexed { index, item ->
            if (index > 0) GiDivider()
            SectionStockRow(
                stock = item.stock,
                onClick = { onCompanyClick(item.stock.ticker) },
                modifier = Modifier.onVisibilityChanged(minFractionVisible = SHOWN_FRACTION) { visible ->
                    if (visible) onEvent(SectionCardsEvent.StockShown(messageId, item.stock))
                },
                subtitle = item.subtitle(),
                buttonLabel = item.stock.button?.label,
                onButtonClick = { onEvent(SectionCardsEvent.ButtonTapped(item.stock)) }
            )
        }
    }
}

@Composable
fun SectionCardsIntro(cards: SectionCardsUi, onEvent: (SectionCardsEvent) -> Unit) {
    val intro = cards.intro ?: return
    PracticeIntroSheet(
        startingCash = intro.startingCash,
        onStart = { onEvent(SectionCardsEvent.StartPractising) },
        onDismiss = { onEvent(SectionCardsEvent.DismissIntro) }
    )
}

@Composable
private fun SectionStockUi.subtitle(): String = when (line) {
    is SectionStockLine.Listed -> listOfNotNull(stock.ticker, line.price).joinToString(" · ")
    is SectionStockLine.Holding -> holdingText(line.shares)
    SectionStockLine.BuyWaiting -> buyWaitingText()
}

private const val SHOWN_FRACTION = 0.5f
