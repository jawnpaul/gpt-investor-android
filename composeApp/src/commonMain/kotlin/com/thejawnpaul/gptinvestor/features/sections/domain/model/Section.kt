package com.thejawnpaul.gptinvestor.features.sections.domain.model

sealed interface Section {
    data class RecentList(val id: String, val title: String, val clearable: Boolean, val items: List<StockItem>) :
        Section

    data class PromptList(val id: String, val title: String, val items: List<PromptItem>) : Section

    data class ChipList(val id: String, val title: String, val items: List<ChipItem>) : Section

    data class StockList(val id: String, val title: String, val items: List<StockItem>) : Section

    data class AskGpt(val id: String, val title: String, val query: String) : Section

    data class EmptyState(val id: String, val message: String, val subtitle: String) : Section
}

data class StockItem(val ticker: String, val name: String, val logoUrl: String, val button: SectionButton? = null)

data class SectionButton(val label: String, val action: SectionAction)

sealed interface SectionAction {
    data class PracticeTrade(val ticker: String, val market: String, val deepLink: String?) : SectionAction

    data class OpenLink(val link: String) : SectionAction
}

data class PromptItem(val label: String, val query: String)
data class ChipItem(val key: String, val label: String)
