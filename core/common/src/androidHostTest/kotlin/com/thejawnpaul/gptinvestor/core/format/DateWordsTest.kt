package com.thejawnpaul.gptinvestor.core.format

import com.google.common.truth.Truth.assertThat
import java.util.Locale
import org.junit.Test

class DateWordsTest {

    @Test
    fun `should start the week on Monday in every language`() {
        assertThat(DateWords.English.days.first()).isEqualTo("Monday")
        val german = dateWordsFor(Locale.forLanguageTag("de-NG"))
        assertThat(german.days.first()).isEqualTo("Montag")
        assertThat(german.days.last()).isEqualTo("Sonntag")
    }

    @Test
    fun `should write the day and month the way each language does`() {
        val german = dateWordsFor(Locale.GERMANY)
        assertThat(german.dayMonth(25, 11, short = false)).isEqualTo("25. Dezember")
        assertThat(dateWordsFor(Locale.forLanguageTag("uk-UA")).dayMonth(25, 11, short = false))
            .isEqualTo("25 грудня")
        assertThat(DateWords.English.dayMonth(25, 11)).isEqualTo("25 Dec")
    }

    @Test
    fun `should use English dates for a language the app isn't translated into`() {
        assertThat(dateWordsFor(Locale.FRANCE)).isEqualTo(DateWords.English)
    }
}
