package com.thejawnpaul.gptinvestor.features.practice.domain.model

data class CheckIn(
    val ticker: String,
    val name: String,
    val market: String,
    val status: CheckInStatus,
    val value: Money,
    val gainPct: Double?,
    val benchmark: Benchmark?,
    val reason: PracticeReason?,
    val answer: CheckInAnswer?
)

data class Benchmark(val name: String, val changePct: Double)

data class CheckInReminder(val ticker: String, val name: String)

enum class CheckInStatus {
    Upcoming,
    Due,
    Answered
}

enum class CheckInAnswer(val key: String) {
    StillTrue("still_true"),
    NotSure("not_sure"),
    Changed("changed"),
    ReasonGiven("reason_given")
}
