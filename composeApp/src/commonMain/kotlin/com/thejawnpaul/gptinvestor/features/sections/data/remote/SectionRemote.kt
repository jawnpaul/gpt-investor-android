package com.thejawnpaul.gptinvestor.features.sections.data.remote

import com.thejawnpaul.gptinvestor.core.utility.toHttpsUrl
import com.thejawnpaul.gptinvestor.features.sections.domain.model.ChipItem
import com.thejawnpaul.gptinvestor.features.sections.domain.model.PromptItem
import com.thejawnpaul.gptinvestor.features.sections.domain.model.Section
import com.thejawnpaul.gptinvestor.features.sections.domain.model.SectionAction
import com.thejawnpaul.gptinvestor.features.sections.domain.model.SectionButton
import com.thejawnpaul.gptinvestor.features.sections.domain.model.StockItem
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SectionRemote(
    @SerialName("id") val id: String,
    @SerialName("type") val type: String,
    @SerialName("title") val title: String? = null,
    @SerialName("clearable") val clearable: Boolean = false,
    @SerialName("query") val query: String? = null,
    @SerialName("message") val message: String? = null,
    @SerialName("subtitle") val subtitle: String? = null,
    @Serializable(with = LenientListSerializer::class)
    @SerialName("items")
    val items: List<SectionItemRemote> = emptyList()
)

@Serializable
data class SectionItemRemote(
    @SerialName("ticker") val ticker: String? = null,
    @SerialName("name") val name: String? = null,
    @SerialName("logo_url") val logoUrl: String? = null,
    @SerialName("label") val label: String? = null,
    @SerialName("query") val query: String? = null,
    @SerialName("key") val key: String? = null,
    @SerialName("button") val button: SectionButtonRemote? = null
)

@Serializable
data class SectionButtonRemote(
    @SerialName("label") val label: String? = null,
    @SerialName("action") val action: SectionActionRemote? = null
)

@Serializable
data class SectionActionRemote(
    @SerialName("type") val type: String? = null,
    @SerialName("ticker") val ticker: String? = null,
    @SerialName("market") val market: String? = null,
    @SerialName("deep_link") val deepLink: String? = null
)

fun SectionRemote.toDomain(): Section? = when (type) {
    "recent_list" -> {
        val stockItems = items.mapNotNull { it.toStockItem() }
        Section.RecentList(
            id = id,
            title = title ?: "",
            clearable = clearable,
            items = stockItems
        )
    }
    "prompt_list" -> {
        val prompts = items.mapNotNull { item ->
            val label = item.label ?: return@mapNotNull null
            val query = item.query ?: return@mapNotNull null
            PromptItem(label = label, query = query)
        }
        Section.PromptList(id = id, title = title ?: "", items = prompts)
    }
    "chip_list" -> {
        val chips = items.mapNotNull { item ->
            val key = item.key ?: return@mapNotNull null
            val label = item.label ?: return@mapNotNull null
            ChipItem(key = key, label = label)
        }
        Section.ChipList(id = id, title = title ?: "", items = chips)
    }
    "stock_list" -> {
        val stockItems = items.mapNotNull { it.toStockItem() }
        Section.StockList(id = id, title = title ?: "", items = stockItems)
    }
    "ask_gpt" -> {
        val q = query ?: return null
        Section.AskGpt(id = id, title = title ?: "", query = q)
    }
    "empty_state" -> {
        val msg = message ?: return null
        Section.EmptyState(id = id, message = msg, subtitle = subtitle ?: "")
    }
    else -> null
}

private fun SectionItemRemote.toStockItem(): StockItem? {
    val ticker = ticker ?: return null
    val name = name ?: return null
    return StockItem(ticker = ticker, name = name, logoUrl = logoUrl?.toHttpsUrl() ?: "", button = button?.toDomain())
}

private fun SectionButtonRemote.toDomain(): SectionButton? {
    val label = label?.ifBlank { null } ?: return null
    val action = action?.toDomain() ?: return null
    return SectionButton(label = label, action = action)
}

private fun SectionActionRemote.toDomain(): SectionAction? {
    val link = deepLink?.ifBlank { null }
    return if (type == PRACTICE_TRADE && !ticker.isNullOrBlank() && !market.isNullOrBlank()) {
        SectionAction.PracticeTrade(ticker = ticker, market = market, deepLink = link)
    } else {
        link?.let { SectionAction.OpenLink(it) }
    }
}

private const val PRACTICE_TRADE = "practice_trade"
