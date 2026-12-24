package com.thejawnpaul.gptinvestor.features.sections.presentation.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.thejawnpaul.gptinvestor.features.investor.presentation.ui.component.tickerStock
import com.thejawnpaul.gptinvestor.features.sections.domain.model.StockItem
import com.thejawnpaul.gptinvestor.theme.GPTInvestorTheme
import com.thejawnpaul.gptinvestor.theme.GiSpace
import com.thejawnpaul.gptinvestor.theme.components.GiButton
import com.thejawnpaul.gptinvestor.theme.components.GiButtonSize
import com.thejawnpaul.gptinvestor.theme.components.GiDivider
import com.thejawnpaul.gptinvestor.theme.components.GiListGroup
import com.thejawnpaul.gptinvestor.theme.components.GiStockRow
import com.thejawnpaul.gptinvestor.theme.components.isLargeText

@Composable
fun SectionStockList(stocks: List<StockItem>, onClick: (StockItem) -> Unit, modifier: Modifier = Modifier) {
    GiListGroup(modifier = modifier) {
        stocks.forEachIndexed { index, stock ->
            if (index > 0) GiDivider()
            SectionStockRow(stock = stock, onClick = { onClick(stock) })
        }
    }
}

@Composable
fun SectionStockRow(
    stock: StockItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String = stock.ticker,
    buttonLabel: String? = null,
    onButtonClick: () -> Unit = {}
) {
    val buttonBelow = buttonLabel != null && isLargeText()
    Column(modifier = modifier) {
        GiStockRow(
            stock = tickerStock(
                ticker = stock.ticker,
                title = stock.name,
                subtitle = subtitle,
                percent = null,
                imageUrl = stock.logoUrl.ifBlank { null }
            ),
            onClick = onClick,
            showCaret = buttonLabel == null,
            trailing = if (buttonLabel != null && !buttonBelow) {
                {
                    GiButton(
                        text = buttonLabel,
                        onClick = onButtonClick,
                        modifier = Modifier.padding(end = GiSpace.x2),
                        size = GiButtonSize.Small
                    )
                }
            } else {
                null
            }
        )
        if (buttonLabel != null && buttonBelow) {
            GiButton(
                text = buttonLabel,
                onClick = onButtonClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = GiSpace.x4, end = GiSpace.x4, bottom = GiSpace.x4),
                size = GiButtonSize.Small
            )
        }
    }
}

@PreviewLightDark
@Preview(name = "200%", fontScale = 2f)
@Composable
private fun SectionStockListPreview() {
    GPTInvestorTheme {
        Column(modifier = Modifier.fillMaxWidth().padding(GiSpace.gutter), verticalArrangement = Arrangement.Top) {
            SectionStockList(
                stocks = listOf(
                    StockItem("NVDA", "NVIDIA Corporation", ""),
                    StockItem("INVH", "Invitation Homes Inc.", "")
                ),
                onClick = {}
            )
            GiListGroup(modifier = Modifier.padding(top = GiSpace.x4)) {
                SectionStockRow(
                    stock = StockItem("NVDA", "NVIDIA", ""),
                    onClick = {},
                    subtitle = "NVDA · $187.40",
                    buttonLabel = "Practice buy"
                )
            }
        }
    }
}
