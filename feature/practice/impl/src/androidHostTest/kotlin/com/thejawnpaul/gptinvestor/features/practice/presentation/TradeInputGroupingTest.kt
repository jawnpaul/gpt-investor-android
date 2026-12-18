package com.thejawnpaul.gptinvestor.features.practice.presentation

import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.core.format.NumberStyle
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.groupedInput
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.groupedOffset
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.rawOffset
import org.junit.Test

class TradeInputGroupingTest {

    @Test
    fun `should group whole numbers with commas and keep decimals as typed`() {
        assertThat(groupedInput("", English)).isEqualTo("")
        assertThat(groupedInput("500", English)).isEqualTo("500")
        assertThat(groupedInput("25000", English)).isEqualTo("25,000")
        assertThat(groupedInput("1234567.5", English)).isEqualTo("1,234,567.5")
        assertThat(groupedInput("1000.", English)).isEqualTo("1,000.")
        assertThat(groupedInput("0.0005", English)).isEqualTo("0.0005")
    }

    @Test
    fun `should map the cursor both ways across commas`() {
        val raw = "1234567.5"
        for (offset in 0..raw.length) {
            assertThat(rawOffset(raw, groupedOffset(raw, offset, English), English)).isEqualTo(offset)
        }
        assertThat(groupedOffset(raw, raw.length, English)).isEqualTo(groupedInput(raw, English).length)
        assertThat(groupedOffset("25000", 0, English)).isEqualTo(0)
    }

    @Test
    fun `should group and map the cursor with a German phone's separators`() {
        val raw = "1234567.5"

        assertThat(groupedInput(raw, German)).isEqualTo("1.234.567,5")
        for (offset in 0..raw.length) {
            assertThat(rawOffset(raw, groupedOffset(raw, offset, German), German)).isEqualTo(offset)
        }
    }

    private companion object {
        val English = NumberStyle.English
        val German = NumberStyle.English.copy(decimalSeparator = ',', groupingSeparator = '.')
    }
}
