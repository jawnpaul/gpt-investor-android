package com.thejawnpaul.gptinvestor.features.practice

const val EVENT_PRACTICE_ENTRY_TAPPED = "practice-entry-tapped"
const val EVENT_PRACTICE_SIGNUP_PROMPTED = "practice-signup-prompted"
const val EVENT_PRACTICE_PORTFOLIO_VIEWED = "practice-portfolio-viewed"
const val PORTFOLIO_SOURCE_SWITCH = "watchlist_switch"
const val PORTFOLIO_SOURCE_HOME = "home_card"
const val PORTFOLIO_SOURCE_COMPANY = "company"

// The Watchlist reopened on Practice because it was the side last used.
const val PORTFOLIO_SOURCE_LAST_SIDE = "watchlist_last_side"

fun practiceSourceParams(source: String): Map<String, Any> = mapOf("source" to source)
