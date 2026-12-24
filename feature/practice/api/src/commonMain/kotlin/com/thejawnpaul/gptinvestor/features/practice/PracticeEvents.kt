package com.thejawnpaul.gptinvestor.features.practice

const val EVENT_PRACTICE_ENTRY_TAPPED = "practice-entry-tapped"
const val EVENT_PRACTICE_OFFER_SHOWN = "practice-offer-shown"
const val EVENT_PRACTICE_SIGNUP_PROMPTED = "practice-signup-prompted"
const val EVENT_PRACTICE_PORTFOLIO_VIEWED = "practice-portfolio-viewed"
const val EVENT_PRACTICE_INTRO_SHOWN = "practice-intro-shown"
const val EVENT_PRACTICE_INTRO_DISMISSED = "practice-intro-dismissed"
const val EVENT_PRACTICE_SIGNUP_TAPPED = "practice-signup-tapped"
const val EVENT_PRACTICE_SIGNUP_DISMISSED = "practice-signup-dismissed"
const val PORTFOLIO_SOURCE_SWITCH = "watchlist_switch"
const val PORTFOLIO_SOURCE_HOME = "home_card"
const val PORTFOLIO_SOURCE_COMPANY = "company"
const val PORTFOLIO_SOURCE_LAST_SIDE = "watchlist_last_side"

fun practiceSourceParams(source: String): Map<String, Any> = mapOf("source" to source)
