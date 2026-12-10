package com.thejawnpaul.gptinvestor.features.digest.presentation.ui

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class DigestDeckCardTest {

    private fun stock(ticker: String, change: Double?, keyEvent: String? = null) = StockDigestPresentation(
        ticker = ticker,
        name = ticker,
        summary = "$ticker summary",
        keyEvent = keyEvent,
        priceChange = change
    )

    private fun locked(ticker: String, change: Double?) = LockedStockDigestPresentation(
        ticker = ticker,
        name = ticker,
        priceChange = change
    )

    @Test
    fun `orders cards by the biggest move either way`() {
        val view = DailyDigestView(
            stocks = listOf(stock("AAPL", 0.5), stock("TSLA", -3.1), stock("AMD", 8.4), stock("KO", null))
        )

        assertThat(view.deckCards().map { it.ticker }).containsExactly("AMD", "TSLA", "AAPL", "KO").inOrder()
    }

    @Test
    fun `puts locked stocks after the ones the user can read`() {
        val view = DailyDigestView(
            stocks = listOf(stock("AAPL", 0.1)),
            lockedStocks = listOf(locked("MSFT", 0.4), locked("NVDA", 2.7))
        )

        val cards = view.deckCards()

        assertThat(cards.map { it.ticker }).containsExactly("AAPL", "NVDA", "MSFT").inOrder()
        assertThat(cards.first()).isInstanceOf(DigestDeckCard.Open::class.java)
        assertThat(cards.drop(1).all { it is DigestDeckCard.Locked }).isTrue()
    }

    @Test
    fun `has no cards when the digest is empty`() {
        assertThat(DailyDigestView().deckCards()).isEmpty()
    }

    @Test
    fun `uses the key event as the headline with the summary under it`() {
        val card = DailyDigestView(stocks = listOf(stock("AAPL", 1.0, keyEvent = "New CEO")))
            .deckCards().single() as DigestDeckCard.Open

        assertThat(card.headline).isEqualTo("New CEO")
        assertThat(card.body).isEqualTo("AAPL summary")
    }

    @Test
    fun `uses the summary as the headline when there is no key event`() {
        val card = DailyDigestView(stocks = listOf(stock("AAPL", 1.0, keyEvent = " ")))
            .deckCards().single() as DigestDeckCard.Open

        assertThat(card.headline).isEqualTo("AAPL summary")
        assertThat(card.body).isNull()
    }

    @Test
    fun `takes logos from the watchlist and drops the exchange suffix from the ticker`() {
        val view = DailyDigestView(
            stocks = listOf(stock("MTNN.NG", 1.0)),
            lockedStocks = listOf(locked("ZENITHBANK.NG", 0.5)),
            watchlist = listOf(WatchlistStock("MTNN.NG", "MTN", 1.0, logoUrl = "https://logo/mtn.png"))
        )

        val (open, closed) = view.deckCards()

        assertThat(open.logoUrl).isEqualTo("https://logo/mtn.png")
        assertThat(open.displayTicker).isEqualTo("MTNN")
        assertThat(open.initials).isEqualTo("MT")
        assertThat(closed.logoUrl).isNull()
        assertThat(closed.initials).isEqualTo("ZE")
    }

    @Test
    fun `prefers the digest's logo and falls back to the watchlist's when it is missing or blank`() {
        val view = DailyDigestView(
            stocks = listOf(
                stock("AAPL", 3.0).copy(logoUrl = "https://logo/digest-aapl.png"),
                stock("TSLA", 2.0).copy(logoUrl = null),
                stock("KO", 1.0).copy(logoUrl = "")
            ),
            lockedStocks = listOf(locked("NVDA", 0.5).copy(logoUrl = "https://logo/digest-nvda.png")),
            watchlist = listOf(
                WatchlistStock("AAPL", "Apple", 3.0, logoUrl = "https://logo/watchlist-aapl.png"),
                WatchlistStock("TSLA", "Tesla", 2.0, logoUrl = "https://logo/watchlist-tsla.png"),
                WatchlistStock("KO", "Coca-Cola", 1.0, logoUrl = "")
            )
        )

        assertThat(view.deckCards().map { it.logoUrl }).containsExactly(
            "https://logo/digest-aapl.png",
            "https://logo/watchlist-tsla.png",
            null,
            "https://logo/digest-nvda.png"
        ).inOrder()
    }

    @Test
    fun `keeps share-class suffixes in the ticker`() {
        val card = DailyDigestView(stocks = listOf(stock("BRK.B", 1.0))).deckCards().single()

        assertThat(card.displayTicker).isEqualTo("BRK.B")
    }
}
