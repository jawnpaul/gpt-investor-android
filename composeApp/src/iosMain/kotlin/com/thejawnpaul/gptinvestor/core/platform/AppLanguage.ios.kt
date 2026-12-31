package com.thejawnpaul.gptinvestor.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.Foundation.NSLocale
import platform.Foundation.NSUserDefaults
import platform.Foundation.countryCode
import platform.Foundation.currentLocale

@Composable
internal actual fun ApplyLanguage(language: AppLanguage?, content: @Composable () -> Unit) {
    remember(language) {
        if (language != null) {
            val tag = listOfNotNull(language.code, NSLocale.currentLocale.countryCode).joinToString("-")
            NSUserDefaults.standardUserDefaults.setObject(listOf(tag), forKey = "AppleLanguages")
        }
        language
    }
    content()
}
