package com.thejawnpaul.gptinvestor.features.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.platform.AppLanguage
import com.thejawnpaul.gptinvestor.core.preferences.AppPreferences
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided

@KoinViewModel
class LanguageViewModel(
    private val appPreferences: AppPreferences,
    @Provided private val analyticsLogger: AnalyticsLogger
) : ViewModel() {

    fun pick(language: AppLanguage, current: AppLanguage) {
        if (language == current) return
        analyticsLogger.logEvent(
            eventName = "language-changed",
            params = mapOf("from" to current.code, "to" to language.code)
        )
        viewModelScope.launch { appPreferences.setLanguagePreference(language.code) }
    }
}
