package com.thejawnpaul.gptinvestor.features.sections.data

import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.features.conversation.data.remote.SectionsResponse
import com.thejawnpaul.gptinvestor.features.sections.data.remote.toDomain
import com.thejawnpaul.gptinvestor.features.sections.domain.model.Section
import com.thejawnpaul.gptinvestor.features.sections.domain.model.SectionAction
import com.thejawnpaul.gptinvestor.features.sections.domain.model.SectionButton
import com.thejawnpaul.gptinvestor.features.sections.domain.model.StockItem
import kotlinx.serialization.json.Json
import org.junit.Test

class SectionRemoteTest {

    private val json = Json { ignoreUnknownKeys = true }

    private fun parse(sections: String): List<Section> =
        json.decodeFromString<SectionsResponse>("""{"sections":$sections}""").sections.mapNotNull { it.toDomain() }

    private fun stocks(items: String): List<StockItem> =
        (parse("""[{"id":"practice","type":"stock_list","items":[$items]}]""").single() as Section.StockList).items

    private fun button(json: String): SectionButton? =
        stocks("""{"ticker":"NVDA","name":"NVIDIA","logo_url":null,"button":$json}""").single().button

    @Test
    fun `should read a practice button with the label exactly as sent`() {
        val button = button(
            """{"label":"Practice buy ","action":{"type":"practice_trade","ticker":"NVDA","market":"US",
                "deep_link":"app://gpt-investor/company_detail_screen/NVDA"}}"""
        )

        assertThat(button).isEqualTo(
            SectionButton(
                label = "Practice buy ",
                action = SectionAction.PracticeTrade(
                    ticker = "NVDA",
                    market = "US",
                    deepLink = "app://gpt-investor/company_detail_screen/NVDA"
                )
            )
        )
    }

    @Test
    fun `should open the link for an action it does not know`() {
        val button = button("""{"label":"Go","action":{"type":"new_thing","deep_link":"app://gpt-investor/x"}}""")

        assertThat(button?.action).isEqualTo(SectionAction.OpenLink("app://gpt-investor/x"))
    }

    @Test
    fun `should hide the button for an unknown action without a link`() {
        assertThat(button("""{"label":"Go","action":{"type":"new_thing","deep_link":null}}""")).isNull()
    }

    @Test
    fun `should hide a practice button that is missing its market`() {
        assertThat(button("""{"label":"Go","action":{"type":"practice_trade","ticker":"NVDA"}}""")).isNull()
    }

    @Test
    fun `should keep the good items when one is malformed`() {
        val items = stocks("""{"ticker":{"bad":1},"name":"X"},"text",{"ticker":"AAPL","name":"Apple"}""")

        assertThat(items.map { it.ticker }).containsExactly("AAPL")
    }

    @Test
    fun `should keep the good sections when others are malformed or unknown`() {
        val sections = parse(
            """[{"type":"stock_list"},7,{"id":"a","type":"carousel"},
                {"id":"b","type":"stock_list","items":[{"ticker":"AAPL","name":"Apple"}]}]"""
        )

        assertThat(sections.map { (it as Section.StockList).id }).containsExactly("b")
    }
}
