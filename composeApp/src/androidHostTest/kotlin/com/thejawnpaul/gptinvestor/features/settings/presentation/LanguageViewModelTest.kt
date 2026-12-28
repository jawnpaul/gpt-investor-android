package com.thejawnpaul.gptinvestor.features.settings.presentation

import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.platform.AppLanguage
import com.thejawnpaul.gptinvestor.core.preferences.AppPreferences
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LanguageViewModelTest {

    private val preferences: AppPreferences = mockk(relaxed = true)
    private val analyticsLogger: AnalyticsLogger = mockk(relaxed = true)
    private val viewModel = LanguageViewModel(preferences, analyticsLogger)

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `should save the picked language and log the change`() {
        viewModel.pick(AppLanguage.Urdu, current = AppLanguage.English)

        coVerify { preferences.setLanguagePreference("ur") }
        verify { analyticsLogger.logEvent("language-changed", mapOf("from" to "en", "to" to "ur")) }
    }

    @Test
    fun `should do nothing when the language is already on`() {
        viewModel.pick(AppLanguage.German, current = AppLanguage.German)

        coVerify(exactly = 0) { preferences.setLanguagePreference(any()) }
        verify(exactly = 0) { analyticsLogger.logEvent(any(), any()) }
    }
}
