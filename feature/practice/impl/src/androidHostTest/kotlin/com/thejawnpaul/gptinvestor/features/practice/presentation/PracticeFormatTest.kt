package com.thejawnpaul.gptinvestor.features.practice.presentation

import com.google.common.truth.Truth.assertThat
import com.thejawnpaul.gptinvestor.core.format.NumberStyle
import com.thejawnpaul.gptinvestor.features.practice.domain.model.Money
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.cleanNumberInput
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.toMinorUnits
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.toShareCount
import org.junit.Test

class PracticeFormatTest {

    @Test
    fun `should format money in the currency the server sends`() {
        assertThat(formatMoney(Money(1_021_450, "USD"), style = English)).isEqualTo("$10,214.50")
        assertThat(formatMoney(Money(50_000, "NGN"), dropWholeCents = true, style = English)).isEqualTo("₦500")
        assertThat(formatMoney(Money(-2_113, "USD"), style = English)).isEqualTo("−$21.13")
        assertThat(formatMoney(Money(50, "USD"), dropWholeCents = true, style = English)).isEqualTo("$0.50")
    }

    @Test
    fun `should cut share counts to two places without rounding up`() {
        assertThat(formatShares("1.990445", English)).isEqualTo("1.99")
        assertThat(formatShares("5.9999", English)).isEqualTo("5.99")
        assertThat(formatShares("10", English)).isEqualTo("10")
        assertThat(formatShares("1200.5", English)).isEqualTo("1,200.5")
    }

    @Test
    fun `should keep four places for holdings under a hundredth of a share`() {
        assertThat(formatShares("0.004512", English)).isEqualTo("0.0045")
    }

    @Test
    fun `should sign percentages and leave a flat one unsigned`() {
        assertThat(formatPercent(11.104, English)).isEqualTo("+11.10%")
        assertThat(formatPercent(-2.5, English)).isEqualTo("−2.50%")
        assertThat(formatPercent(0.001, English)).isEqualTo("0.00%")
    }

    @Test
    fun `should keep digits and one decimal point`() {
        assertThat(cleanNumberInput("1,000", 2, English)).isEqualTo("1000")
        assertThat(cleanNumberInput("1,5", 2, English)).isEqualTo("1.5")
        assertThat(cleanNumberInput("007", 2, English)).isEqualTo("7")
        assertThat(cleanNumberInput(".5", 2, English)).isEqualTo("0.5")
        assertThat(cleanNumberInput("12.345", 2, English)).isEqualTo("12.34")
        assertThat(cleanNumberInput("2.5", 0, English)).isEqualTo("25")
    }

    @Test
    fun `should read typed amounts as minor units`() {
        assertThat("500".toMinorUnits()).isEqualTo(50_000L)
        assertThat("0.5".toMinorUnits()).isEqualTo(50L)
        assertThat("12.34".toMinorUnits()).isEqualTo(1_234L)
        assertThat("0".toMinorUnits()).isNull()
        assertThat("".toMinorUnits()).isNull()
    }

    @Test
    fun `should only read share counts above zero`() {
        assertThat("1.".toShareCount()).isEqualTo("1")
        assertThat("0.00".toShareCount()).isNull()
        assertThat("0.0001".toShareCount()).isEqualTo("0.0001")
    }

    @Test
    fun `should write amounts the way a German phone does`() {
        assertThat(formatMoney(Money(1_021_450, "USD"), style = German)).isEqualTo("10.214,50\u00a0$")
        assertThat(formatMoney(Money(-2_113, "USD"), style = German)).isEqualTo("−21,13\u00a0$")
        assertThat(formatShares("1200.5", German)).isEqualTo("1.200,5")
        assertThat(formatPercent(11.104, German)).isEqualTo("+11,10\u00a0%")
        assertThat(formatCount(3_480, German)).isEqualTo("3.480")
    }

    @Test
    fun `should read the German decimal key as the decimal point`() {
        assertThat(cleanNumberInput("12,5", 2, German)).isEqualTo("12.5")
        assertThat(cleanNumberInput("1.5,", 2, German)).isEqualTo("1.5")
        assertThat(cleanNumberInput("0,005", 2, German)).isEqualTo("0.00")
    }

    private companion object {
        val English = NumberStyle.English
        val German = NumberStyle(
            decimalSeparator = ',',
            groupingSeparator = '.',
            groupSize = 3,
            currencyBefore = "",
            currencyAfter = "\u00a0${NumberStyle.CURRENCY_MARK}",
            percentBefore = "",
            percentAfter = "\u00a0%"
        )
    }
}
