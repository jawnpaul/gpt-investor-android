package com.thejawnpaul.gptinvestor.core.format

import com.google.common.truth.Truth.assertThat
import java.util.Locale
import org.junit.Test

class NumberStyleTest {

    @Test
    fun `should write US and Nigerian English numbers as today`() {
        listOf(Locale.US, Locale.forLanguageTag("en-NG")).forEach { locale ->
            val style = styleFor(locale)
            assertThat(style.currency(style.minor(123_456, 2), "$")).isEqualTo("$1,234.56")
            assertThat(style.percent(style.fixed(1.234, 2))).isEqualTo("1.23%")
        }
    }

    @Test
    fun `should write German numbers with the symbol after`() {
        val style = styleFor(Locale.GERMANY)

        assertThat(style.currency(style.minor(123_456, 2), "$")).isEqualTo("1.234,56\u00a0$")
        assertThat(style.percent(style.fixed(1.234, 2))).isEqualTo("1,23\u00a0%")
        assertThat(style.symbolAfterNumber).isTrue()
    }

    @Test
    fun `should write Ukrainian numbers with spaces between thousands`() {
        val style = styleFor(Locale.forLanguageTag("uk-UA"))
        val written = style.currency(style.minor(123_456, 2), "$")

        assertThat(written.filterNot { it.isWhitespace() || it == '\u00a0' || it == '\u202f' }).isEqualTo("1234,56$")
        assertThat(style.decimalSeparator).isEqualTo(',')
    }

    @Test
    fun `should round to the places asked for`() {
        assertThat(NumberStyle.English.fixed(1234.567, 2)).isEqualTo("1,234.57")
        assertThat(NumberStyle.English.fixed(0.004, 2)).isEqualTo("0.00")
        assertThat(NumberStyle.English.minor(5, 2)).isEqualTo("0.05")
        assertThat(NumberStyle.English.fixed(12.0, 0)).isEqualTo("12")
        assertThat(NumberStyle.English.fixed(Double.NaN, 2)).isEqualTo("NaN")
    }

    @Test
    fun `should keep a space between a currency code and the number`() {
        assertThat(NumberStyle.English.currency("12.00", "EUR")).isEqualTo("EUR\u00a012.00")
        assertThat(styleFor(Locale.GERMANY).currency("12,00", "EUR")).isEqualTo("12,00\u00a0EUR")
    }

    @Test
    fun `should hold the sign in front of the number in Urdu`() {
        assertThat(styleFor(Locale.forLanguageTag("ur-NG")).signed("−", "0.06%")).isEqualTo("\u2066−0.06%\u2069")
        assertThat(styleFor(Locale.US).signed("−", "0.06%")).isEqualTo("−0.06%")
    }

    @Test
    fun `should keep a rank's dot after the number in Urdu`() {
        assertThat(styleFor(Locale.forLanguageTag("ur-NG")).leftToRight("5.")).isEqualTo("\u20665.\u2069")
        assertThat(styleFor(Locale.US).leftToRight("5th")).isEqualTo("5th")
    }
}
