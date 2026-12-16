package com.thejawnpaul.gptinvestor.features.onboarding.presentation.state

import com.thejawnpaul.gptinvestor.features.company.domain.model.CompanyBrief
import com.thejawnpaul.gptinvestor.features.onboarding.domain.model.SuggestedStock

sealed interface BriefView {
    data object Loading : BriefView
    data class Success(val brief: CompanyBrief) : BriefView
    data class Error(val message: String) : BriefView
    data object LimitReached : BriefView
}

data class OnboardingUiState(
    val showBrief: Boolean = false,
    val selectedTicker: String? = null,
    val selectedCompanyName: String? = null,
    val selectedLogoUrl: String? = null,
    val briefView: BriefView = BriefView.Loading,
    val searchQuery: String = "",
    val suggestedStocks: List<SuggestedStock> = defaultSuggestedStocks(),
    val suggestionsLoading: Boolean = true,
    val finishing: Boolean = false
) {
    val briefTitle: String?
        get() = selectedTicker?.takeIf { briefView is BriefView.Loading || briefView is BriefView.Success }
}

private fun defaultSuggestedStocks() = listOf(
    SuggestedStock("AAPL", "Apple"),
    SuggestedStock("TSLA", "Tesla"),
    SuggestedStock("NVDA", "Nvidia"),
    SuggestedStock("MSFT", "Microsoft"),
    SuggestedStock("AMZN", "Amazon"),
    SuggestedStock("GOOGL", "Google")
)
