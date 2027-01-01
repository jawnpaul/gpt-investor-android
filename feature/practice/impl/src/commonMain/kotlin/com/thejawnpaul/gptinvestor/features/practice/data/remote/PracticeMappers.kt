package com.thejawnpaul.gptinvestor.features.practice.data.remote

import com.thejawnpaul.gptinvestor.features.practice.domain.model.Benchmark
import com.thejawnpaul.gptinvestor.features.practice.domain.model.CheckIn
import com.thejawnpaul.gptinvestor.features.practice.domain.model.CheckInAnswer
import com.thejawnpaul.gptinvestor.features.practice.domain.model.CheckInReminder
import com.thejawnpaul.gptinvestor.features.practice.domain.model.CheckInStatus
import com.thejawnpaul.gptinvestor.features.practice.domain.model.CirclesOption
import com.thejawnpaul.gptinvestor.features.practice.domain.model.CirclesQuestion
import com.thejawnpaul.gptinvestor.features.practice.domain.model.ExchangeRate
import com.thejawnpaul.gptinvestor.features.practice.domain.model.ExchangeRates
import com.thejawnpaul.gptinvestor.features.practice.domain.model.Holding
import com.thejawnpaul.gptinvestor.features.practice.domain.model.InvestorHolding
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardEntry
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardPage
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardPeriod
import com.thejawnpaul.gptinvestor.features.practice.domain.model.LeaderboardStanding
import com.thejawnpaul.gptinvestor.features.practice.domain.model.Money
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderFailure
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderFill
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderPreview
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderRequest
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderSide
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderStatus
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeAccess
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeAccount
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeMarket
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeOrder
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeReason
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeStockQuote
import com.thejawnpaul.gptinvestor.features.practice.domain.model.PracticeSuggestion
import com.thejawnpaul.gptinvestor.features.practice.domain.model.RealMoneyAmount
import com.thejawnpaul.gptinvestor.features.practice.domain.model.RealMoneyAnswer
import com.thejawnpaul.gptinvestor.features.practice.domain.model.RealMoneyAsk
import com.thejawnpaul.gptinvestor.features.practice.domain.model.RealMoneyCountry
import com.thejawnpaul.gptinvestor.features.practice.domain.model.RealMoneyMarket
import com.thejawnpaul.gptinvestor.features.practice.domain.model.SearchSectionKind
import com.thejawnpaul.gptinvestor.features.practice.domain.model.StartingCashChoice
import com.thejawnpaul.gptinvestor.features.practice.domain.model.StockSearchSection
import com.thejawnpaul.gptinvestor.features.practice.domain.model.SuggestionReason
import com.thejawnpaul.gptinvestor.features.practice.domain.model.TradesPage
import com.thejawnpaul.gptinvestor.features.practice.domain.model.TradesSummary
import com.thejawnpaul.gptinvestor.features.practice.domain.model.Valuation
import kotlin.time.Instant

private const val MARKET_NG = "NG"
private const val FILL_PRICE_OPEN = "open"
private const val FILL_PRICE_CLOSE = "close"
private val KNOWN_MARKETS = setOf("US", MARKET_NG)

private fun Long.toInstant(): Instant = Instant.fromEpochSeconds(this)

internal fun MoneyRemote.toDomain() = Money(amount = amount, currency = currency)

internal fun RateRemote.toDomain() = ExchangeRate(nairaPerDollar = nairaPerDollar, asOf = asOf?.toInstant())

internal fun RatesResponse.toDomain() = ExchangeRates(buy = buy.toDomain(), sell = sell.toDomain())

internal fun MarketsResponse.toDomain() = PracticeAccess(
    isOn = practice,
    markets = markets.filter { it.market in KNOWN_MARKETS }.map { remote ->
        PracticeMarket(
            market = remote.market,
            currency = remote.currency,
            fractionalShares = remote.fractionalShares,
            isOpen = remote.isOpen,
            nextOpen = remote.nextOpen?.toInstant(),
            minimumBuy = remote.minimumBuy.toDomain(),
            fillsAtClose = when (remote.fillPrice) {
                FILL_PRICE_CLOSE -> true
                FILL_PRICE_OPEN -> false
                else -> remote.market == MARKET_NG
            }
        )
    },
    startingCash = startingCash?.toDomain(),
    buyReasons = buyReasons.orEmpty().mapNotNull { it.toDomain() },
    leaderboardHoldings = leaderboardHoldings,
    shareCards = shareCards
)

private fun ReasonRemote.toDomain(): PracticeReason? {
    val id = id?.takeIf { it.isNotBlank() } ?: return null
    val label = label?.takeIf { it.isNotBlank() } ?: return null
    return PracticeReason(id = id, label = label)
}

internal fun AccountRemote.toDomain() = PracticeAccount(
    openedAt = openedAt?.toInstant(),
    startingCash = startingCash.toDomain(),
    cash = cash.toDomain(),
    heldCash = heldCash.toDomain(),
    valuation = Valuation(
        total = valuation.total.toDomain(),
        gain = valuation.gain.toDomain(),
        returnPct = valuation.returnPct,
        rate = valuation.rate?.toDomain(),
        asOf = valuation.asOf?.toInstant()
    ),
    holdings = holdings.map { it.toDomain() },
    openOrders = openOrders.mapNotNull { it.toDomain() },
    tradeCount = tradeCount,
    circlesQuestion = circlesQuestion?.toDomain(),
    startingCashChoice = startingCashChoice?.toDomain(),
    checkIn = checkIn?.toDomain()
)

private fun CheckInReminderRemote.toDomain(): CheckInReminder? = ticker?.takeIf { it.isNotBlank() }?.let {
    CheckInReminder(ticker = it, name = name?.takeIf { name -> name.isNotBlank() } ?: it)
}

internal fun CheckInRemote.toDomain(): CheckIn? {
    val status = when (status) {
        "upcoming" -> CheckInStatus.Upcoming
        "due" -> CheckInStatus.Due
        "answered" -> CheckInStatus.Answered
        else -> return null
    }
    return CheckIn(
        ticker = ticker,
        name = name?.takeIf { it.isNotBlank() } ?: ticker,
        market = market,
        status = status,
        value = value.toDomain(),
        gainPct = gainPct,
        benchmark = benchmark?.let { Benchmark(name = it.name, changePct = it.changePct) },
        reason = reason?.toDomain(),
        answer = CheckInAnswer.entries.firstOrNull { it.key == answer }
    )
}

private fun StartingCashChoiceRemote.toDomain(): StartingCashChoice? {
    val min = min?.toDomain() ?: return null
    val max = max?.toDomain() ?: return null
    val step = step?.toDomain() ?: return null
    if (min.amount >= max.amount || step.amount <= 0) return null
    val range = min.amount..max.amount
    return StartingCashChoice(
        min = min,
        max = max,
        step = step,
        suggested = suggested?.toDomain()?.takeIf { it.amount in range } ?: min,
        quickPicks = quickPicks.orEmpty().map { it.toDomain() }.filter { it.amount in range }
    )
}

private fun CirclesQuestionRemote.toDomain(): CirclesQuestion? = options.orEmpty().mapNotNull { option ->
    val id = option.id ?: return@mapNotNull null
    val label = option.label ?: return@mapNotNull null
    CirclesOption(id = id, label = label)
}.takeIf { it.isNotEmpty() }?.let { CirclesQuestion(it) }

private fun HoldingRemote.toDomain() = Holding(
    ticker = ticker,
    name = name,
    market = market,
    logoUrl = logoUrl,
    shares = shares,
    heldShares = heldShares,
    price = price.toDomain(),
    priceAsOf = priceAsOf?.toInstant(),
    value = value.toDomain(),
    valueLocal = valueLocal?.toDomain(),
    cost = cost.toDomain(),
    costLocal = costLocal?.toDomain(),
    gain = gain.toDomain(),
    gainPct = gainPct,
    reason = reason?.toDomain(),
    boughtAt = boughtAt?.toInstant()
)

private fun String.toSide(): OrderSide? = when (this) {
    "buy" -> OrderSide.Buy
    "sell" -> OrderSide.Sell
    else -> null
}

internal val OrderSide.key: String
    get() = when (this) {
        OrderSide.Buy -> "buy"
        OrderSide.Sell -> "sell"
    }

internal fun OrderRemote.toDomain(): PracticeOrder? {
    val side = side.toSide() ?: return null
    val status = when (status) {
        "filled" -> OrderStatus.Filled
        "queued" -> OrderStatus.Queued
        "cancelled" -> OrderStatus.Cancelled
        "failed" -> OrderStatus.Failed
        else -> return null
    }
    return PracticeOrder(
        id = id,
        ticker = ticker,
        market = market,
        name = name?.takeIf { it.isNotBlank() } ?: ticker,
        logoUrl = logoUrl,
        side = side,
        status = status,
        amount = amount?.toDomain(),
        sharesRequested = sharesRequested,
        createdAt = createdAt?.toInstant(),
        fillsAt = fillsAt?.toInstant(),
        cancellableUntil = cancellableUntil?.toInstant(),
        fill = fill?.toDomain(),
        failure = failure?.let {
            OrderFailure(
                code = it.code,
                message = it.message,
                minimum = it.minimum?.toDomain(),
                sharePrice = it.sharePrice?.toDomain()
            )
        },
        reason = reason?.toDomain()
    )
}

private fun FillRemote.toDomain() = OrderFill(
    filledAt = filledAt?.toInstant(),
    shares = shares,
    price = price.toDomain(),
    rate = rate?.toDomain(),
    total = total.toDomain(),
    totalLocal = totalLocal?.toDomain(),
    leftOver = leftOver?.toDomain(),
    gain = gain?.toDomain(),
    gainLocal = gainLocal?.toDomain()
)

internal fun PreviewRemote.toDomain(): OrderPreview? {
    val side = side.toSide() ?: return null
    return OrderPreview(
        ticker = ticker,
        market = market,
        side = side,
        shares = shares,
        price = price.toDomain(),
        rate = rate?.toDomain(),
        total = total.toDomain(),
        totalLocal = totalLocal?.toDomain(),
        leftOver = leftOver?.toDomain(),
        queued = queued,
        estimate = estimate,
        fillsAt = fillsAt?.toInstant(),
        cancellableUntil = cancellableUntil?.toInstant()
    )
}

internal fun TradesResponse.toDomain() = TradesPage(
    trades = trades.mapNotNull { it.toDomain() },
    nextCursor = nextCursor,
    summary = summary?.let { TradesSummary(trades = it.trades, gainFromSales = it.gainFromSales?.toDomain()) }
)

private fun String.toPeriod(): LeaderboardPeriod? = LeaderboardPeriod.entries.firstOrNull { it.key == this }

internal fun LeaderboardResponse.toDomain(): LeaderboardPage? {
    val period = period.toPeriod() ?: return null
    return LeaderboardPage(
        period = period,
        players = players,
        asOf = asOf?.toInstant(),
        page = page,
        hasMore = hasMore,
        entries = entries.map {
            LeaderboardEntry(
                rank = it.rank,
                investorNumber = it.investorNumber,
                returnPct = it.returnPct,
                countryCode = it.countryCode,
                countryFlag = it.countryFlag
            )
        }
    )
}

internal fun InvestorHoldingsResponse.toDomain(): List<InvestorHolding> = holdings.map {
    InvestorHolding(
        ticker = it.ticker,
        name = it.name,
        logoUrl = it.logoUrl?.takeIf { url -> url.isNotBlank() },
        gainPct = it.gainPct,
        reason = it.reason?.toDomain()
    )
}

internal fun StandingResponse.toDomain(): LeaderboardStanding? {
    val period = period.toPeriod() ?: return null
    return LeaderboardStanding(
        period = period,
        players = players,
        asOf = asOf?.toInstant(),
        ranked = ranked && rank != null,
        rank = rank,
        investorNumber = investorNumber,
        returnPct = returnPct,
        countryCode = countryCode,
        countryFlag = countryFlag
    )
}

internal fun SuggestionsResponse.toDomain(): List<PracticeSuggestion> = stocks.mapNotNull { remote ->
    val reason = when (remote.reason) {
        "watchlist" -> SuggestionReason.Watchlist
        "suggested" -> SuggestionReason.Suggested
        else -> null
    }
    if (reason == null || remote.market !in KNOWN_MARKETS) return@mapNotNull null
    PracticeSuggestion(
        ticker = remote.ticker,
        name = remote.name,
        market = remote.market,
        logoUrl = remote.logoUrl,
        price = remote.price.toDomain(),
        changePct = remote.changePct,
        reason = reason
    )
}

internal fun OrderRequest.toRemote(): OrderRequestRemote = when (this) {
    is OrderRequest.Buy ->
        OrderRequestRemote(ticker = ticker, side = OrderSide.Buy.key, amount = amount, reason = reasonId)
    is OrderRequest.Sell -> OrderRequestRemote(ticker = ticker, side = OrderSide.Sell.key, shares = shares)
}

internal fun SearchResponse.toDomain(): List<StockSearchSection> = sections.mapNotNull { section ->
    val kind = when (section.id) {
        "watchlist" -> SearchSectionKind.Watchlist
        "most_practised" -> SearchSectionKind.MostPractised
        "results" -> SearchSectionKind.Results
        else -> return@mapNotNull null
    }
    val stocks = section.items.filter { it.market in KNOWN_MARKETS }.map { remote ->
        PracticeStockQuote(
            ticker = remote.ticker,
            name = remote.name,
            market = remote.market,
            logoUrl = remote.logoUrl,
            price = remote.price.toDomain(),
            changePct = remote.changePct
        )
    }
    stocks.takeIf { it.isNotEmpty() }?.let { StockSearchSection(kind, it) }
}

internal fun RealMoneyAskRemote.toDomain(): RealMoneyAsk? = markets.map { market ->
    RealMoneyMarket(
        id = market.id,
        name = market.name,
        amounts = market.amounts.map { it.toDomain() },
        place = market.place
    )
}.filter { it.needsCountry || it.amounts.isNotEmpty() }
    .takeIf { it.isNotEmpty() }
    ?.let { RealMoneyAsk(it) }

private fun RealMoneyAmountRemote.toDomain() = RealMoneyAmount(id = id, label = label)

internal fun SupportedCountriesResponse.toDomain(): List<RealMoneyCountry>? {
    val amounts = currencies.associate { currency -> currency.code to currency.amounts.map { it.toDomain() } }
    return countries.mapNotNull { country ->
        amounts[country.currency]?.takeIf { it.isNotEmpty() }?.let {
            RealMoneyCountry(code = country.code, name = country.name, amounts = it, place = country.place)
        }
    }.takeIf { it.isNotEmpty() }
}

internal fun RealMoneyAnswer.toRemote() = RealMoneyAnswerRequest(
    answer = wouldTrade?.let { if (it) "yes" else "no" },
    market = market,
    country = country,
    amount = amount,
    notify = notify
)
