package com.thejawnpaul.gptinvestor.features.investor.presentation.state

import com.thejawnpaul.gptinvestor.features.digest.data.remote.model.RecommendedDigestCompany
import com.thejawnpaul.gptinvestor.features.digest.presentation.ui.DailyDigestStatus
import com.thejawnpaul.gptinvestor.features.digest.presentation.ui.DailyDigestView
import com.thejawnpaul.gptinvestor.features.digest.presentation.ui.LockedStockDigestPresentation
import com.thejawnpaul.gptinvestor.features.digest.presentation.ui.StockDigestPresentation
import kotlin.test.Test
import kotlin.test.assertEquals

class HomeDigestTest {

    private val apple = StockDigestPresentation(ticker = "AAPL", name = "Apple Inc.", summary = "", priceChange = 0.1)

    @Test
    fun `should list the digest's stocks then the locked ones as tiles`() {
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
    fun `should show tracked tickers without a change while the digest is on its way`() {
        val view = DailyDigestView(status = DailyDigestStatus.PENDING, trackedTickers = listOf("MTNN"))

        assertEquals(listOf(HomeStockTile("MTNN", null, null)), view.homeTiles())
    }

    @Test
    fun `should give trending every ticker already on home, upper-cased`() {
        val view = DailyDigestView(stocks = listOf(apple.copy(ticker = "aapl")), trackedTickers = listOf("dangcem"))

        assertEquals(setOf("AAPL", "DANGCEM"), view.homeTickers())
    }

    private val locked = LockedStockDigestPresentation("MTNN", "MTN Nigeria", priceChange = 2.3)

    @Test
    fun `should name the one stock even when it is locked`() {
        val view = DailyDigestView(lockedStocks = listOf(locked), lockedStocksCount = 1, isPremium = false)

        assertEquals(
            DigestCardUi.Ready(isStale = false, singleStockName = "MTN Nigeria", stockCount = 1),
            view.toHomeDigestUi(false).card
        )
    }

    @Test
    fun `should count unlocked and locked stocks for the title`() {
        val view = DailyDigestView(stocks = listOf(apple), lockedStocks = listOf(locked), lockedStocksCount = 1)

        assertEquals(
            DigestCardUi.Ready(isStale = false, singleStockName = null, stockCount = 2),
            view.toHomeDigestUi(false).card
        )
    }

    @Test
    fun `should offer the reminder only to free users with notifications off`() {
        val pending = DailyDigestView(status = DailyDigestStatus.PENDING, nextDigestLabel = "7 AM", isPremium = false)

        assertEquals(
            DigestCardUi.Pending("7 AM", isPremium = false, canNotify = true),
            pending.toHomeDigestUi(false).card
        )
        assertEquals(
            DigestCardUi.Pending("7 AM", isPremium = false, canNotify = false),
            pending.toHomeDigestUi(true).card
        )
        assertEquals(
            DigestCardUi.Pending("7 AM", isPremium = true, canNotify = false),
            pending.copy(isPremium = true).toHomeDigestUi(false).card
        )
    }

    @Test
    fun `should offer the add tile only while the watchlist has room`() {
        val view = DailyDigestView(
            stocks = listOf(apple),
            lockedStocks = listOf(locked),
            lockedStocksCount = 1,
            lockedStocksSummary = "MTNN",
            canAddStock = true
        )

        val withRoom = view.toHomeDigestUi(false).stocks as HomeStocksUi.YourStocks
        val full = view.copy(canAddStock = false).toHomeDigestUi(false).stocks as HomeStocksUi.YourStocks
        assertEquals(true, withRoom.canAdd)
        assertEquals(false, full.canAdd)
        assertEquals(LockedStocksUi("MTNN"), withRoom.locked)
    }

    @Test
    fun `should scroll once the tiles and the add tile don't fit in a row`() {
        val three = DailyDigestView(stocks = List(3) { apple.copy(ticker = "T$it") })

        assertEquals(
            true,
            (three.copy(canAddStock = true).toHomeDigestUi(false).stocks as HomeStocksUi.YourStocks).scrolls
        )
        assertEquals(false, (three.toHomeDigestUi(false).stocks as HomeStocksUi.YourStocks).scrolls)
    }

    @Test
    fun `should suggest at most three stocks and hide when there are none`() {
        val companies = List(5) { RecommendedDigestCompany(ticker = "S$it", companyName = "S$it") }
        val empty =
            DailyDigestView(status = DailyDigestStatus.EMPTY, suggestedStocks = companies, addingTickers = setOf("S0"))

        val suggestions = empty.toHomeDigestUi(false).stocks as HomeStocksUi.Suggestions
        assertEquals(3, suggestions.stocks.size)
        assertEquals(true, suggestions.stocks.first().isAdding)
        assertEquals(HomeStocksUi.Hidden, empty.copy(suggestedStocks = emptyList()).toHomeDigestUi(false).stocks)
    }
}
