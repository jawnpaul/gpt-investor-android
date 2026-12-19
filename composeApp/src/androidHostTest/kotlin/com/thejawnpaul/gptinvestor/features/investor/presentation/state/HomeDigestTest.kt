package com.thejawnpaul.gptinvestor.features.investor.presentation.state

import com.thejawnpaul.gptinvestor.features.digest.data.remote.model.RecommendedDigestCompany
import com.thejawnpaul.gptinvestor.features.digest.presentation.ui.DailyDigestStatus
import com.thejawnpaul.gptinvestor.features.digest.presentation.ui.DailyDigestView
import com.thejawnpaul.gptinvestor.features.digest.presentation.ui.LockedStockDigestPresentation
import com.thejawnpaul.gptinvestor.features.digest.presentation.ui.StockDigestPresentation
import com.thejawnpaul.gptinvestor.features.digest.presentation.ui.WatchlistStock
import kotlin.test.Test
import kotlin.test.assertEquals

class HomeDigestTest {

    private val apple = StockDigestPresentation(ticker = "AAPL", name = "Apple Inc.", summary = "", priceChange = 0.1)

    @Test
    fun `should build the tiles from the watchlist, not the digest, once it has loaded`() {
        val view = DailyDigestView(
            stocks = listOf(apple),
            lockedStocks = listOf(LockedStockDigestPresentation("NVDA", "NVIDIA Corp.", priceChange = -1.2)),
            watchlist = listOf(WatchlistStock("MMM", "3M Company", 0.4))
        )

        assertEquals(listOf(HomeStockTile("MMM", "3M Company", 0.4)), view.homeTiles())
        assertEquals(setOf("MMM"), view.homeTickers())
    }

    @Test
    fun `should take the tiles' logos from the digest until the watchlist loads`() {
        val view = DailyDigestView(
            stocks = listOf(apple.copy(logoUrl = "https://logo/aapl.png")),
            lockedStocks = listOf(
                LockedStockDigestPresentation(
                    "NVDA",
                    "NVIDIA Corp.",
                    priceChange = -1.2,
                    logoUrl = "https://logo/nvda.png"
                )
            )
        )

        assertEquals(
            listOf(
                HomeStockTile("AAPL", "Apple Inc.", 0.1, "https://logo/aapl.png"),
                HomeStockTile("NVDA", "NVIDIA Corp.", -1.2, "https://logo/nvda.png")
            ),
            view.homeTiles()
        )
    }

    @Test
    fun `should show the watchlist even when the digest failed to load`() {
        val view = DailyDigestView(error = true, watchlist = listOf(WatchlistStock("MMM", "3M Company", 0.4)))

        val stocks = view.toHomeDigestUi(false).stocks as HomeStocksUi.YourStocks
        assertEquals(
            listOf(HomeStockItem.Stock(HomeStockTile("MMM", "3M Company", 0.4)), HomeStockItem.AddWide),
            stocks.items
        )
    }

    @Test
    fun `should show the no-stocks box once the watchlist is empty`() {
        val companies = listOf(RecommendedDigestCompany(ticker = "S0", companyName = "S0"))
        val view = DailyDigestView(stocks = listOf(apple), suggestedStocks = companies, watchlist = emptyList())

        assertEquals(true, view.toHomeDigestUi(false).stocks is HomeStocksUi.Suggestions)
        assertEquals(DigestCardUi.Ready(isStale = false, stockCount = 1), view.toHomeDigestUi(false).card)
        assertEquals(
            HomeStocksUi.Suggestions(emptyList()),
            view.copy(suggestedStocks = emptyList()).toHomeDigestUi(false).stocks
        )
    }

    @Test
    fun `should list the digest's stocks then the locked ones until the watchlist loads`() {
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
    fun `should show a ready card when only locked stocks are in the digest`() {
        val view = DailyDigestView(lockedStocks = listOf(locked), lockedStocksCount = 1, isPremium = false)

        assertEquals(DigestCardUi.Ready(isStale = false, stockCount = 1), view.toHomeDigestUi(false).card)
    }

    @Test
    fun `should count the digest's open and locked stocks on the ready card`() {
        val view = DailyDigestView(stocks = listOf(apple), lockedStocks = listOf(locked), lockedStocksCount = 1)

        assertEquals(DigestCardUi.Ready(isStale = false, stockCount = 2), view.toHomeDigestUi(false).card)
    }

    @Test
    fun `should offer the reminder to anyone with notifications off`() {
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
            DigestCardUi.Pending("7 AM", isPremium = true, canNotify = true),
            pending.copy(isPremium = true).toHomeDigestUi(false).card
        )
    }

    @Test
    fun `should keep add at the end of the row, even when the watchlist is full`() {
        val view = DailyDigestView(
            stocks = listOf(apple),
            lockedStocks = listOf(locked),
            lockedStocksCount = 1,
            lockedStocksSummary = "MTNN"
        )

        val withRoom = view.toHomeDigestUi(false).stocks as HomeStocksUi.YourStocks
        val full = view.copy(watchlistFull = true).toHomeDigestUi(false).stocks as HomeStocksUi.YourStocks
        assertEquals(listOf("AAPL", "MTNN", "add"), withRoom.items.map { it.key })
        assertEquals(HomeStockItem.Add, withRoom.items.last())
        assertEquals(true, withRoom.showAddLink)
        assertEquals(withRoom.items, full.items)
        assertEquals(true, full.showAddLink)
        assertEquals(LockedStocksUi("MTNN"), withRoom.locked)
    }

    @Test
    fun `should offer the wide add card instead of the header link beside a single stock`() {
        val one = DailyDigestView(stocks = listOf(apple)).toHomeDigestUi(false).stocks as HomeStocksUi.YourStocks

        assertEquals(HomeStockItem.AddWide, one.items.last())
        assertEquals(false, one.showAddLink)
    }

    @Test
    fun `should suggest at most four stocks and keep the empty box when there are none`() {
        val companies = List(5) { RecommendedDigestCompany(ticker = "S$it", companyName = "S$it") }
        val empty =
            DailyDigestView(status = DailyDigestStatus.EMPTY, suggestedStocks = companies, addingTickers = setOf("S0"))

        val suggestions = empty.toHomeDigestUi(false).stocks as HomeStocksUi.Suggestions
        assertEquals(4, suggestions.stocks.size)
        assertEquals(true, suggestions.stocks.first().isAdding)
        assertEquals(
            HomeStocksUi.Suggestions(emptyList()),
            empty.copy(suggestedStocks = emptyList(), watchlist = emptyList()).toHomeDigestUi(false).stocks
        )
    }

    @Test
    fun `should hide the stocks section for a guest with no watchlist and no suggestions`() {
        val guest = DailyDigestView(status = DailyDigestStatus.EMPTY, watchlist = null)

        assertEquals(HomeStocksUi.Hidden, guest.toHomeDigestUi(false).stocks)
    }
}
