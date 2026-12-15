package com.thejawnpaul.gptinvestor.features.toppick.presentation.state

import com.thejawnpaul.gptinvestor.features.company.data.remote.model.CompanyDetailRemoteResponse
import com.thejawnpaul.gptinvestor.features.company.domain.model.CompanyBrief
import com.thejawnpaul.gptinvestor.features.toppick.presentation.model.TopPickPresentation

data class TopPickDetailView(
    val isLoggedIn: Boolean = false,
    val topPick: TopPickPresentation? = null,
    val loading: Boolean = false,
    val error: String? = null,
    val companyPresentation: CompanyDetailRemoteResponse? = null,
    val showAuthenticateDialog: Boolean = false,
    val showNewsSourcesBottomSheet: Boolean = false,
    val showSignInBanner: Boolean = false,
    val canViewFullBrief: Boolean = true,
    val canUseWatchlist: Boolean = true,
    val canGiveFeedback: Boolean = true,
    val brief: CompanyBrief? = null,
    val briefLoading: Boolean = false,
    val briefFailed: Boolean = false,
    val watchlistPending: Boolean = false
) {
    val showWatchlistToggle: Boolean get() = isLoggedIn && canUseWatchlist
    val showAskComposer: Boolean get() = isLoggedIn && canViewFullBrief
    val showPickActions: Boolean get() = isLoggedIn && canGiveFeedback
    val showFullBrief: Boolean get() = isLoggedIn && canViewFullBrief
}
