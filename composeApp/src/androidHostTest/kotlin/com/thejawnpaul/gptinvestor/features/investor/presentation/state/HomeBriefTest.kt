package com.thejawnpaul.gptinvestor.features.investor.presentation.state

import com.thejawnpaul.gptinvestor.features.digest.presentation.ui.DailyDigestStatus
import com.thejawnpaul.gptinvestor.features.digest.presentation.ui.DailyDigestView
import com.thejawnpaul.gptinvestor.features.digest.presentation.ui.LockedStockDigestPresentation
import com.thejawnpaul.gptinvestor.features.digest.presentation.ui.StockDigestPresentation
import kotlin.test.Test
import kotlin.test.assertEquals

class HomeBriefTest {

    private val apple = StockDigestPresentation(ticker = "AAPL", name = "Apple Inc.", summary = "", priceChange = 0.1)

    @Test
    fun `should list the brief's stocks then the locked ones as tiles`() {
        val view = DailyDigestView(
            stocks = listOf(apple),
            lockedStocks = listOf(LockedStockDigestPresentation("NVDA", "NVIDIA Corp.", priceChange = -1.2))
        )

        assertEquals(
            listOf(HomeStockTile("AAPL", "Apple Inc.", 0.1), HomeStockTile("NVDA", "NVIDIA Corp.", -1.2)),
            view.homeTiles()
        )
    }

    @Test
    fun `should show tracked tickers without a change while the brief is on its way`() {
        val view = DailyDigestView(status = DailyDigestStatus.PENDING, trackedTickers = listOf("MTNN"))

        assertEquals(listOf(HomeStockTile("MTNN", null, null)), view.homeTiles())
    }

    @Test
    fun `should give trending every ticker already on home, upper-cased`() {
        val view = DailyDigestView(stocks = listOf(apple.copy(ticker = "aapl")), trackedTickers = listOf("dangcem"))

        assertEquals(setOf("AAPL", "DANGCEM"), view.homeTickers())
    }
}
