package com.thejawnpaul.gptinvestor.features.history.presentation.state

import com.thejawnpaul.gptinvestor.features.conversation.domain.model.AvailableModel
import com.thejawnpaul.gptinvestor.features.conversation.domain.model.Conversation
import com.thejawnpaul.gptinvestor.features.conversation.domain.model.DefaultConversation
import com.thejawnpaul.gptinvestor.features.conversation.domain.model.DefaultModel
import com.thejawnpaul.gptinvestor.features.sections.presentation.state.SectionCardsUi

data class HistoryConversationView(
    val conversation: Conversation = DefaultConversation(),
    val query: String = "",
    val loading: Boolean = false,
    val pendingQuery: String? = null,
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
    val showRateLimitBottomSheet: Boolean = false,
    val showSignInBanner: Boolean = false,
    val canGiveFeedback: Boolean = true,
    val offlineAnswerIds: Set<Long> = emptySet(),
    val sectionCards: SectionCardsUi = SectionCardsUi()
) {
    val enableSend = !loading && query.trim().isNotEmpty()
}
