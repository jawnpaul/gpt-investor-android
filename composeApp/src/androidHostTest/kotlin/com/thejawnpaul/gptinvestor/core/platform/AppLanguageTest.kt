package com.thejawnpaul.gptinvestor.core.platform

import com.google.common.truth.Truth.assertThat
import java.util.Locale
import org.junit.Test

class AppLanguageTest {

    @Test
    fun `should keep the phone's region so the home market stays the same`() {
        assertThat(localeFor(AppLanguage.German, Locale.forLanguageTag("en-NG")).toLanguageTag()).isEqualTo("de-NG")
        assertThat(localeFor(AppLanguage.Urdu, Locale.forLanguageTag("zh-Hans-CN")).toLanguageTag()).isEqualTo("ur-CN")
        assertThat(localeFor(AppLanguage.Ukrainian, Locale.ENGLISH).toLanguageTag()).isEqualTo("uk")
    }

    @Test
    fun `should show English for a language the app isn't translated into`() {
        assertThat(AppLanguage.shownFor("fr")).isEqualTo(AppLanguage.English)
        assertThat(AppLanguage.shownFor("uk")).isEqualTo(AppLanguage.Ukrainian)
        assertThat(AppLanguage.fromCode(null)).isNull()
    }
}
