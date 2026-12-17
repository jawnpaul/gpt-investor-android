package com.thejawnpaul.gptinvestor.features.practice.presentation

import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.groupedInput
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.groupedOffset
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.rawOffset
import org.junit.Test

class TradeInputGroupingTest {

    @Test
    fun `should group whole numbers with commas and keep decimals as typed`() {
        assertThat(groupedInput("")).isEqualTo("")
        assertThat(groupedInput("500")).isEqualTo("500")
        assertThat(groupedInput("25000")).isEqualTo("25,000")
        assertThat(groupedInput("1234567.5")).isEqualTo("1,234,567.5")
        assertThat(groupedInput("1000.")).isEqualTo("1,000.")
        assertThat(groupedInput("0.0005")).isEqualTo("0.0005")
    }

    @Test
    fun `should map the cursor both ways across commas`() {
        val raw = "1234567.5"
        for (offset in 0..raw.length) {
            assertThat(rawOffset(raw, groupedOffset(raw, offset))).isEqualTo(offset)
        }
        assertThat(groupedOffset(raw, raw.length)).isEqualTo(groupedInput(raw).length)
        assertThat(groupedOffset("25000", 0)).isEqualTo(0)
    }
}
