package com.thejawnpaul.gptinvestor.features.digest.presentation.ui

import kotlin.math.abs

sealed interface DigestDeckCard {
    val ticker: String
    val displayTicker: String
    val initials: String
    val name: String
    val priceChange: Double?
    val logoUrl: String?

    data class Open(
        override val ticker: String,
        override val displayTicker: String,
        override val initials: String,
        override val name: String,
        override val priceChange: Double?,
        override val logoUrl: String?,
        val exchange: String?,
        val headline: String,
        val body: String?
    ) : DigestDeckCard

    data class Locked(
        override val ticker: String,
        override val displayTicker: String,
        override val initials: String,
        override val name: String,
        override val priceChange: Double?,
        override val logoUrl: String?
    ) : DigestDeckCard
}

enum class DigestDeckMove { Swipe, Arrow, Strip }

fun DailyDigestView.deckCards(): List<DigestDeckCard> {
    val watchlistLogos = watchlist.orEmpty().associate { it.ticker to it.logoUrl }

    fun logoFor(ticker: String, digestLogo: String?) =
        digestLogo?.takeIf { it.isNotBlank() } ?: watchlistLogos[ticker]?.takeIf { it.isNotBlank() }

    val open = stocks.sortedByDescending { abs(it.priceChange ?: 0.0) }.map { stock ->
        val keyEvent = stock.keyEvent?.takeIf { it.isNotBlank() }
        DigestDeckCard.Open(
            ticker = stock.ticker,
            displayTicker = displayTicker(stock.ticker),
            initials = initialsOf(stock.ticker),
            name = stock.name,
            priceChange = stock.priceChange,
            logoUrl = logoFor(stock.ticker, stock.logoUrl),
            exchange = stock.exchange?.takeIf { it.isNotBlank() },
            headline = keyEvent ?: stock.summary,
            body = stock.summary.takeIf { keyEvent != null }
        )
    }
    val locked = lockedStocks.sortedByDescending { abs(it.priceChange ?: 0.0) }.map { stock ->
        DigestDeckCard.Locked(
            ticker = stock.ticker,
            displayTicker = displayTicker(stock.ticker),
            initials = initialsOf(stock.ticker),
            name = stock.name,
            priceChange = stock.priceChange,
            logoUrl = logoFor(stock.ticker, stock.logoUrl)
        )
    }
    return open + locked
}

private fun displayTicker(ticker: String) = ticker.removeSuffix(".NG")

private fun initialsOf(ticker: String): String = displayTicker(ticker).let { if (it.length <= 3) it else it.take(2) }
