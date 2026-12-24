package com.thejawnpaul.gptinvestor.features.company.presentation.state

import com.thejawnpaul.gptinvestor.Res
import com.thejawnpaul.gptinvestor.brief_error_body
import com.thejawnpaul.gptinvestor.check_connection_try_again
import com.thejawnpaul.gptinvestor.features.company.data.remote.model.HistoricalData
import com.thejawnpaul.gptinvestor.features.company.domain.model.CompanyBrief
import com.thejawnpaul.gptinvestor.features.conversation.domain.model.AvailableModel
import com.thejawnpaul.gptinvestor.features.conversation.domain.model.CompanyDetailDefaultConversation
import com.thejawnpaul.gptinvestor.features.conversation.domain.model.Conversation
import com.thejawnpaul.gptinvestor.features.conversation.domain.model.DefaultModel
import com.thejawnpaul.gptinvestor.features.practice.domain.PracticeStock
import com.thejawnpaul.gptinvestor.features.sections.presentation.state.SectionCardsUi
import org.jetbrains.compose.resources.StringResource

data class SingleCompanyView(
    val loading: Boolean = false,
    val conversation: Conversation = CompanyDetailDefaultConversation(id = 0, response = null),
    val error: String? = null,
    val isErrorOffline: Boolean = false,
    val companyName: String = "",
    val ticker: String = "",
    val priceHistory: List<HistoricalData> = emptyList(),
    val inputQuery: String = "",
    val header: CompanyHeaderPresentation = CompanyHeaderPresentation(),
    val brief: CompanyBrief? = null,
    val pendingQuery: String? = null,
    val isAnswering: Boolean = false,
    val offlineAnswerIds: Set<Long> = emptySet(),
    val availableModels: List<AvailableModel> = emptyList(),
    val selectedModel: AvailableModel = DefaultModel(),
    val waitlistAvailableOptions: List<String> = listOf(
        "Advanced analysis",
        "Personalized insights",
        "Risk awareness",
        "Actionable guidance",
        "Transparent data sources",
        "Unlimited queries"
    ),
    val selectedWaitlistOptions: List<String> = emptyList(),
    val showWaitListBottomSheet: Boolean = false,
    val showSignInBanner: Boolean = false,
    val canGiveFeedback: Boolean = true,
    val showSpotlight: Boolean = false,
    val watchlistPending: Boolean = false,
    val practice: PracticeStock = PracticeStock.None,
    val showTradeSpotlight: Boolean = false,
    val showPracticeIntro: Boolean = false,
    val sectionCards: SectionCardsUi = SectionCardsUi()
) {
    val enableSend = inputQuery.trim().isNotEmpty()

    val errorBody: StringResource
        get() = if (isErrorOffline) Res.string.check_connection_try_again else Res.string.brief_error_body
}

data class CompanyHeaderPresentation(
    val companyTicker: String = "",
    val companyLogo: String = "",
    val price: Float = 0f,
    val percentageChange: Float = 0f,
    val companyName: String = ""
)
