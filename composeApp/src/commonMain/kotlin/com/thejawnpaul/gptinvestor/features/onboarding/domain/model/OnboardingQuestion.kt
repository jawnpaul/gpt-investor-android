package com.thejawnpaul.gptinvestor.features.onboarding.domain.model

enum class AskTrigger {
    HOME,
    DISCOVER,
    WATCHLIST_ADD
}

enum class OnboardingQuestion(val id: String, val trigger: AskTrigger, val askWithoutAccount: Boolean) {
    EXPERIENCE("experience", AskTrigger.HOME, askWithoutAccount = false),
    GOAL("goal", AskTrigger.DISCOVER, askWithoutAccount = true),
    ALERTS("alerts", AskTrigger.WATCHLIST_ADD, askWithoutAccount = false)
}
