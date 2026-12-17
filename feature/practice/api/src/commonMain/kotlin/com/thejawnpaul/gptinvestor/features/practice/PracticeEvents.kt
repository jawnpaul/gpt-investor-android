package com.thejawnpaul.gptinvestor.features.practice

const val EVENT_PRACTICE_ENTRY_TAPPED = "practice-entry-tapped"
const val EVENT_PRACTICE_SIGNUP_PROMPTED = "practice-signup-prompted"

fun practiceSourceParams(source: String): Map<String, Any> = mapOf("source" to source)
