package com.thejawnpaul.gptinvestor.features.search.data.remote

import com.thejawnpaul.gptinvestor.features.sections.data.remote.SectionRemote
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SearchResponse(
    @SerialName("query") val query: String,
    @SerialName("has_results") val hasResults: Boolean,
    @SerialName("sections") val sections: List<SectionRemote>
)

@Serializable
data class ClearHistoryResponse(@SerialName("success") val success: Boolean)
