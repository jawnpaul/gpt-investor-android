package com.thejawnpaul.gptinvestor.features.practice.data

import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.features.practice.data.remote.AccountResponse
import com.thejawnpaul.gptinvestor.features.practice.data.remote.InvestorHoldingsResponse
import com.thejawnpaul.gptinvestor.features.practice.data.remote.MarketsResponse
import com.thejawnpaul.gptinvestor.features.practice.data.remote.OrderResponse
import com.thejawnpaul.gptinvestor.features.practice.data.remote.PreviewResponse
import com.thejawnpaul.gptinvestor.features.practice.data.remote.SearchResponse
import com.thejawnpaul.gptinvestor.features.practice.data.remote.StandingResponse
import com.thejawnpaul.gptinvestor.features.practice.data.remote.SuggestionsResponse
import com.thejawnpaul.gptinvestor.features.practice.data.remote.TradesResponse
import com.thejawnpaul.gptinvestor.features.practice.data.remote.toDomain
import com.thejawnpaul.gptinvestor.features.practice.domain.model.CirclesOption
import com.thejawnpaul.gptinvestor.features.practice.domain.model.InvestorHolding
import com.thejawnpaul.gptinvestor.features.practice.domain.model.Money
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderSide
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderStatus
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeReason
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeStockQuote
import com.thejawnpaul.gptinvestor.features.practice.domain.model.SearchSectionKind
import com.thejawnpaul.gptinvestor.features.practice.domain.model.SuggestionReason
import com.thejawnpaul.gptinvestor.features.practice.domain.model.TradesSummary
import kotlin.time.Instant
import kotlinx.serialization.json.Json
import org.junit.Test

class PracticeRemoteTest {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    @Test
    fun `should read the circles question only when it has options`() {
        fun question(field: String) = json.decodeFromString<AccountResponse>(
            """
            {"account": {"starting_cash": {"amount": 1, "currency": "USD"}, "cash": {"amount": 1, "currency": "USD"},
             "held_cash": {"amount": 0, "currency": "USD"},
             "valuation": {"total": {"amount": 1, "currency": "USD"}, "gain": {"amount": 0, "currency": "USD"}}$field}}
            """.trimIndent()
        ).account.toDomain().circlesQuestion

        val asked = question(
            """, "circles_question": {"options": [{"id": "no_one", "label": "No one yet"}, {"id": "x"},
             {"id": "friends", "label": "Friends"}]}"""
        )

        assertThat(asked?.options)
            .containsExactly(CirclesOption("no_one", "No one yet"), CirclesOption("friends", "Friends")).inOrder()
        assertThat(question("")).isNull()
        assertThat(question(""", "circles_question": null""")).isNull()
        assertThat(question(""", "circles_question": {"options": []}""")).isNull()
    }

    @Test
    fun `should skip unknown markets`() {
        val access = json.decodeFromString<MarketsResponse>(
            """
            {"practice": true, "markets": [
              {"market": "US", "state": "beta", "currency": "USD", "fractional_shares": true,
               "is_open": false, "next_open": 1797517800, "minimum_buy": {"amount": 100, "currency": "USD"}},
              {"market": "GH", "state": "on", "currency": "GHS",
               "minimum_buy": {"amount": 100, "currency": "USD"}}
            ]}
            """.trimIndent()
        ).toDomain()

        assertThat(access.isOn).isTrue()
        assertThat(access.markets.map { it.market }).containsExactly("US")
        assertThat(access.markets.single().nextOpen).isEqualTo(Instant.fromEpochSeconds(1797517800))
        assertThat(access.markets.single().minimumBuy).isEqualTo(Money(100, "USD"))
    }

    @Test
    fun `should read the fill price and fall back to NG filling at the close`() {
        val access = json.decodeFromString<MarketsResponse>(
            """
            {"practice": true, "markets": [
              {"market": "US", "currency": "USD", "fill_price": "close",
               "minimum_buy": {"amount": 100, "currency": "USD"}},
              {"market": "NG", "currency": "NGN", "fill_price": "open",
               "minimum_buy": {"amount": 100, "currency": "NGN"}}
            ]}
            """.trimIndent()
        ).toDomain()
        val fallback = json.decodeFromString<MarketsResponse>(
            """
            {"practice": true, "markets": [
              {"market": "US", "currency": "USD", "minimum_buy": {"amount": 100, "currency": "USD"}},
              {"market": "NG", "currency": "NGN", "fill_price": "noon",
               "minimum_buy": {"amount": 100, "currency": "NGN"}}
            ]}
            """.trimIndent()
        ).toDomain()

        assertThat(access.markets.map { it.fillsAtClose }).containsExactly(true, false).inOrder()
        assertThat(fallback.markets.map { it.fillsAtClose }).containsExactly(false, true).inOrder()
    }

    @Test
    fun `should read the starting cash a guest would get, and leave it out when missing`() {
        val access = json.decodeFromString<MarketsResponse>(
            """{"practice": true, "markets": [], "starting_cash": {"amount": 1000000, "currency": "USD"}}"""
        ).toDomain()
        val missing = json.decodeFromString<MarketsResponse>("""{"practice": true, "markets": []}""").toDomain()

        assertThat(access.startingCash).isEqualTo(Money(amount = 1000000, currency = "USD"))
        assertThat(missing.startingCash).isNull()
    }

    @Test
    fun `should keep practice on with no tradable markets when every market is paused`() {
        val access = json.decodeFromString<MarketsResponse>("""{"practice": true, "markets": []}""").toDomain()

        assertThat(access.isOn).isTrue()
        assertThat(access.markets).isEmpty()
    }

    @Test
    fun `should treat a missing practice flag as off`() {
        val access = json.decodeFromString<MarketsResponse>("""{"markets": []}""").toDomain()

        assertThat(access.isOn).isFalse()
    }

    @Test
    fun `should read an NGX preview with its rate and local total`() {
        val preview = json.decodeFromString<PreviewResponse>(
            """
            {"preview": {"ticker": "ZENITHBANK.NG", "market": "NG", "side": "buy", "shares": 658,
              "price": {"amount": 10352, "currency": "NGN"},
              "rate": {"naira_per_dollar": "1363.35", "source": "Yahoo", "as_of": 1797458400},
              "total": {"amount": 4997, "currency": "USD"}, "total_local": {"amount": 6811616, "currency": "NGN"},
              "left_over": {"amount": 3, "currency": "USD"},
              "queued": true, "estimate": true, "fills_at": 1797519600, "cancellable_until": 1797498000}}
            """.trimIndent()
        ).preview.toDomain()!!

        assertThat(preview.shares).isEqualTo("658")
        assertThat(preview.rate?.nairaPerDollar).isEqualTo("1363.35")
        assertThat(preview.totalLocal).isEqualTo(Money(6811616, "NGN"))
        assertThat(preview.leftOver).isEqualTo(Money(3, "USD"))
        assertThat(preview.queued).isTrue()
    }

    @Test
    fun `should keep US fractional shares as written`() {
        val preview = json.decodeFromString<PreviewResponse>(
            """
            {"preview": {"ticker": "AAPL", "market": "US", "side": "buy", "shares": 0.076553,
              "price": {"amount": 32657, "currency": "USD"}, "rate": null,
              "total": {"amount": 2500, "currency": "USD"}, "total_local": null,
              "left_over": {"amount": 0, "currency": "USD"},
              "queued": true, "estimate": true, "fills_at": 1797517920, "cancellable_until": 1797517800}}
            """.trimIndent()
        ).preview.toDomain()!!

        assertThat(preview.shares).isEqualTo("0.076553")
        assertThat(preview.rate).isNull()
        assertThat(preview.totalLocal).isNull()
    }

    @Test
    fun `should read the account and skip open orders with an unknown status`() {
        val account = json.decodeFromString<AccountResponse>(
            """
            {"account": {
              "currency": "USD", "opened_at": 1797442918,
              "starting_cash": {"amount": 1000000, "currency": "USD"},
              "cash": {"amount": 982500, "currency": "USD"},
              "held_cash": {"amount": 7500, "currency": "USD"},
              "valuation": {"total": {"amount": 1000042, "currency": "USD"},
                            "gain": {"amount": 42, "currency": "USD"},
                            "return_pct": 0.0, "rate": null, "as_of": 1797461419},
              "holdings": [
                {"ticker": "AAPL", "name": "Apple Inc.", "market": "US", "logo_url": null,
                 "shares": 0.307512, "held_shares": 0.0,
                 "price": {"amount": 32657, "currency": "USD"}, "price_as_of": 1797461419,
                 "value": {"amount": 10042, "currency": "USD"}, "value_local": null,
                 "cost": {"amount": 10000, "currency": "USD"}, "cost_local": null,
                 "gain": {"amount": 42, "currency": "USD"}, "gain_pct": 0.42}
              ],
              "open_orders": [
                {"id": "a", "ticker": "ZENITHBANK.NG", "market": "NG", "side": "buy", "status": "queued",
                 "amount": {"amount": 5000, "currency": "USD"}, "shares_requested": null,
                 "created_at": 1797461419, "fills_at": 1797519600, "cancellable_until": 1797498000,
                 "fill": null, "failure": null},
                {"id": "b", "ticker": "AAPL", "market": "US", "side": "buy", "status": "pending_review",
                 "amount": {"amount": 2500, "currency": "USD"}}
              ],
              "trade_count": 7
            }}
            """.trimIndent()
        ).account.toDomain()

        assertThat(account.heldCash).isEqualTo(Money(7500, "USD"))
        assertThat(account.holdings.single().shares).isEqualTo("0.307512")
        assertThat(account.holdings.single().gainPct).isEqualTo(0.42)
        assertThat(account.openOrders.map { it.id }).containsExactly("a")
        assertThat(account.openOrders.single().status).isEqualTo(OrderStatus.Queued)
        assertThat(account.tradeCount).isEqualTo(7)
    }

    @Test
    fun `should read a sell order with shares sent as a string`() {
        val order = json.decodeFromString<OrderResponse>(
            """
            {"order": {"id": "s", "ticker": "AAPL", "market": "US", "side": "sell", "status": "filled",
              "amount": null, "shares_requested": "0.1", "created_at": 1797442919,
              "fills_at": null, "cancellable_until": null, "failure": null,
              "fill": {"filled_at": 1797442919, "shares": 0.1,
                       "price": {"amount": 32519, "currency": "USD"}, "rate": null,
                       "total": {"amount": 3251, "currency": "USD"}, "total_local": null,
                       "left_over": null, "gain": {"amount": 12, "currency": "USD"}, "gain_local": null}}}
            """.trimIndent()
        ).order.toDomain()!!

        assertThat(order.side).isEqualTo(OrderSide.Sell)
        assertThat(order.sharesRequested).isEqualTo("0.1")
        assertThat(order.fill?.gain).isEqualTo(Money(12, "USD"))
    }

    @Test
    fun `should read a trades page and its cursor`() {
        val page = json.decodeFromString<TradesResponse>(
            """
            {"trades": [
              {"id": "t", "ticker": "AAPL", "market": "US", "side": "buy", "status": "filled",
               "amount": {"amount": 10000, "currency": "USD"}, "shares_requested": null,
               "created_at": 1797442919, "fills_at": null, "cancellable_until": null, "failure": null,
               "fill": {"filled_at": 1797442919, "shares": 0.307512,
                        "price": {"amount": 32519, "currency": "USD"}, "rate": null,
                        "total": {"amount": 10000, "currency": "USD"}, "total_local": null,
                        "left_over": {"amount": 0, "currency": "USD"}, "gain": null, "gain_local": null}}
            ],
             "next_cursor": "abc"}
            """.trimIndent()
        ).toDomain()

        assertThat(page.trades.single().fill?.shares).isEqualTo("0.307512")
        assertThat(page.nextCursor).isEqualTo("abc")
    }

    @Test
    fun `should read the trade totals on the first page only`() {
        val first = json.decodeFromString<TradesResponse>(
            """{"trades": [], "next_cursor": "abc",
               "summary": {"trades": 7, "gain_from_sales": {"amount": 7930, "currency": "USD"}}}"""
        ).toDomain()
        val buys = json.decodeFromString<TradesResponse>(
            """{"trades": [], "next_cursor": null, "summary": {"trades": 5, "gain_from_sales": null}}"""
        ).toDomain()
        val later = json.decodeFromString<TradesResponse>("""{"trades": [], "next_cursor": null}""").toDomain()

        assertThat(first.summary).isEqualTo(TradesSummary(trades = 7, gainFromSales = Money(7930, "USD")))
        assertThat(buys.summary).isEqualTo(TradesSummary(trades = 5, gainFromSales = null))
        assertThat(later.summary).isNull()
    }

    @Test
    fun `should treat a standing without a rank as unranked`() {
        val standing = json.decodeFromString<StandingResponse>(
            """{"period": "week", "players": 3, "as_of": 1797461419, "ranked": false, "rank": null,
               "investor_number": 7048, "return_pct": null, "country_code": null, "country_flag": null}"""
        ).toDomain()!!

        assertThat(standing.ranked).isFalse()
        assertThat(standing.returnPct).isNull()
    }

    @Test
    fun `should skip suggestions with an unknown reason`() {
        val suggestions = json.decodeFromString<SuggestionsResponse>(
            """
            {"stocks": [
              {"ticker": "AAPL", "name": "Apple Inc.", "market": "US", "logo_url": "https://x",
               "price": {"amount": 32657, "currency": "USD"}, "change_pct": 1.24, "reason": "watchlist"},
              {"ticker": "ZENITHBANK.NG", "name": "Zenith Bank", "market": "NG", "logo_url": null,
               "price": {"amount": 10352, "currency": "NGN"}, "change_pct": -0.5, "reason": "suggested"},
              {"ticker": "MSFT", "name": "Microsoft", "market": "US",
               "price": {"amount": 40000, "currency": "USD"}, "change_pct": 0.1, "reason": "trending"}
            ]}
            """.trimIndent()
        ).toDomain()

        assertThat(suggestions.map { it.ticker }).containsExactly("AAPL", "ZENITHBANK.NG").inOrder()
        assertThat(suggestions.map { it.reason })
            .containsExactly(SuggestionReason.Watchlist, SuggestionReason.Suggested).inOrder()
    }

    @Test
    fun `should read the buy reasons in the server's order, and none when missing`() {
        val access = json.decodeFromString<MarketsResponse>(
            """{"practice": true, "buy_reasons": [{"id": "products", "label": "I use their products"},
            {"id": "dividends", "label": "Dividends"}]}"""
        ).toDomain()
        val missing = json.decodeFromString<MarketsResponse>("""{"practice": true}""").toDomain()

        assertThat(access.buyReasons).containsExactly(
            PracticeReason("products", "I use their products"),
            PracticeReason("dividends", "Dividends")
        ).inOrder()
        assertThat(missing.buyReasons).isEmpty()
    }

    @Test
    fun `should only open investors' stocks when the server says it can`() {
        val on = json.decodeFromString<MarketsResponse>(
            """{"practice": true, "leaderboard_holdings": true}"""
        ).toDomain()
        val old = json.decodeFromString<MarketsResponse>("""{"practice": true}""").toDomain()

        assertThat(on.leaderboardHoldings).isTrue()
        assertThat(old.leaderboardHoldings).isFalse()
    }

    @Test
    fun `should read an investor's stocks with a reason, without one and with one it can't show`() {
        val stocks = json.decodeFromString<InvestorHoldingsResponse>(
            """
            {"investor_number": 4821, "holdings": [
              {"ticker": "NVDA", "name": "Nvidia", "logo_url": "https://logo/nvda.png", "gain_pct": 38.1,
               "reason": {"id": "growth", "label": "Long-term growth"}},
              {"ticker": "ZENITHBANK.NG", "name": "Zenith Bank", "logo_url": " ", "gain_pct": -2.4, "reason": null},
              {"ticker": "AAPL", "name": "Apple", "gain_pct": 0.0, "reason": {"id": "old", "label": null}}
            ]}
            """.trimIndent()
        ).toDomain()

        assertThat(stocks).containsExactly(
            InvestorHolding(
                "NVDA",
                "Nvidia",
                "https://logo/nvda.png",
                38.1,
                PracticeReason("growth", "Long-term growth")
            ),
            InvestorHolding("ZENITHBANK.NG", "Zenith Bank", null, -2.4, null),
            InvestorHolding("AAPL", "Apple", null, 0.0, null)
        ).inOrder()
    }

    @Test
    fun `should skip a reason it can't show and keep practice on`() {
        val broken = json.decodeFromString<MarketsResponse>(
            """{"practice": true, "buy_reasons": [{"id": "old", "label": null}, {"id": "dividends", "label": "Dividends"}]}"""
        ).toDomain()
        val none = json.decodeFromString<MarketsResponse>("""{"practice": true, "buy_reasons": null}""").toDomain()

        assertThat(broken.isOn).isTrue()
        assertThat(broken.buyReasons).containsExactly(PracticeReason("dividends", "Dividends"))
        assertThat(none.buyReasons).isEmpty()
    }

    @Test
    fun `should read the staging search response`() {
        val sections = json.decodeFromString<SearchResponse>(
            """
            {"sections": [
             {"id": "watchlist", "items": [
              {"ticker": "AAPL", "name": "Apple Inc.", "market": "US",
               "logo_url": "https://res.cloudinary.com/dniu5wkig/image/upload/v1758070567/AAPL.png",
               "price": {"amount": 32873, "currency": "USD"}, "change_pct": 0.66}]},
             {"id": "most_practised", "items": [
              {"ticker": "TSLA", "name": "Tesla, Inc.", "market": "US",
               "logo_url": "https://res.cloudinary.com/dniu5wkig/image/upload/v1758070669/TSLA.png",
               "price": {"amount": 37603, "currency": "USD"}, "change_pct": 3.43},
              {"ticker": "MTNN.NG", "name": "MTN NIGERIA COMMUNICATIONS PLC", "market": "NG",
               "logo_url": "https://cdn.jsdelivr.net/gh/ngnmarket/ngx-logos/dist/png/MTNN.png",
               "price": {"amount": 74381, "currency": "NGN"}, "change_pct": -1.06}]}
            ]}
            """.trimIndent()
        ).toDomain()

        assertThat(sections.map { it.kind })
            .containsExactly(SearchSectionKind.Watchlist, SearchSectionKind.MostPractised).inOrder()
        assertThat(sections[0].stocks.single()).isEqualTo(
            PracticeStockQuote(
                ticker = "AAPL",
                name = "Apple Inc.",
                market = "US",
                logoUrl = "https://res.cloudinary.com/dniu5wkig/image/upload/v1758070567/AAPL.png",
                price = Money(32873, "USD"),
                changePct = 0.66
            )
        )
        assertThat(sections[1].stocks.map { it.ticker }).containsExactly("TSLA", "MTNN.NG").inOrder()
        assertThat(sections[1].stocks[1].price).isEqualTo(Money(74381, "NGN"))
    }
}
