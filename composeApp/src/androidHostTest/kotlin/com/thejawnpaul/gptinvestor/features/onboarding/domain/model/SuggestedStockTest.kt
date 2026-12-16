package com.thejawnpaul.gptinvestor.features.onboarding.domain.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class SuggestedStockTest {

    @Test
    fun `should show the ticker before the market suffix`() {
        assertThat(SuggestedStock("ZENITHBANK.NG", "Zenith Bank").displayTicker).isEqualTo("ZENITHBANK")
    }

    @Test
    fun `should show a ticker without a suffix as is`() {
        assertThat(SuggestedStock("AAPL", "Apple").displayTicker).isEqualTo("AAPL")
    }

    @Test
    fun `should use the first two letters of the name as initials`() {
        assertThat(SuggestedStock("TSLA", "Tesla").initials).isEqualTo("TE")
        assertThat(SuggestedStock("MTNN.NG", "MTN Nigeria").initials).isEqualTo("MT")
    }

    @Test
    fun `should skip characters that are not letters`() {
        assertThat(SuggestedStock("XYZ", "3M Company").initials).isEqualTo("MC")
    }

    @Test
    fun `should fall back to the ticker when the name has no letters`() {
        assertThat(SuggestedStock("GTCO.NG", "").initials).isEqualTo("GT")
    }
}
