package com.thejawnpaul.gptinvestor.features.practice.data

import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.features.practice.data.remote.AccountRemote
import com.thejawnpaul.gptinvestor.features.practice.data.remote.toDomain
import com.thejawnpaul.gptinvestor.features.practice.domain.model.Money
import kotlinx.serialization.json.Json
import org.junit.Test

class StartingCashChoiceTest {

    private val json = Json { ignoreUnknownKeys = true }

    private fun choice(value: String) = json.decodeFromString<AccountRemote>(
        """{"starting_cash": {"amount": 1000000, "currency": "USD"}, "cash": {"amount": 1000000, "currency": "USD"},
            "held_cash": {"amount": 0, "currency": "USD"},
            "valuation": {"total": {"amount": 1000000, "currency": "USD"}, "gain": {"amount": 0, "currency": "USD"}}
            $value}"""
    ).toDomain().startingCashChoice

    private fun usd(amount: Long) = """{"amount": $amount, "currency": "USD"}"""

    @Test
    fun `should offer no choice when the server sends none`() {
        assertThat(choice("")).isNull()
        assertThat(choice(""", "starting_cash_choice": null""")).isNull()
        assertThat(choice(""", "starting_cash_choice": {"min": ${usd(50_000)}}""")).isNull()
    }

    @Test
    fun `should read the range and drop amounts outside it`() {
        val choice = checkNotNull(
            choice(
                """, "starting_cash_choice": {"min": ${usd(50_000)}, "max": ${usd(1_000_000)},
                    "step": ${usd(10_000)}, "suggested": ${usd(5)},
                    "quick_picks": [${usd(50_000)}, ${usd(2_000_000)}]}"""
            )
        )

        assertThat(choice.suggested).isEqualTo(Money(50_000, "USD"))
        assertThat(choice.quickPicks).containsExactly(Money(50_000, "USD"))
    }
}
