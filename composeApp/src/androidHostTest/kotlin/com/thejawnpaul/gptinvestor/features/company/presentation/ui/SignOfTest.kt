package com.thejawnpaul.gptinvestor.features.company.presentation.ui

import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.core.format.NumberStyle
import com.thejawnpaul.gptinvestor.features.company.presentation.ui.brief.signOf
import com.thejawnpaul.gptinvestor.theme.components.GiSentiment
import org.junit.Test

class SignOfTest {

    @Test
    fun `should read the sign in left-to-right and right-to-left languages`() {
        listOf(NumberStyle.English, NumberStyle.English.copy(rightToLeft = true)).forEach { style ->
            assertThat(signOf(style.signed("+", "12%"))).isEqualTo(GiSentiment.Positive)
            assertThat(signOf(style.signed("\u2212", "12%"))).isEqualTo(GiSentiment.Negative)
            assertThat(signOf(style.signed("", "0%"))).isEqualTo(GiSentiment.Neutral)
        }
    }
}
