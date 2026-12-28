package com.thejawnpaul.gptinvestor.core.platform

import android.content.res.Configuration
import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

@Composable
internal actual fun ApplyLanguage(language: AppLanguage?, content: @Composable () -> Unit) {
    val configuration = LocalConfiguration.current
    val resources = LocalContext.current.resources
    val appConfiguration = remember(configuration, language) {
        if (language == null) return@remember configuration
        val locale = localeFor(language, Resources.getSystem().configuration.locales[0])
        Locale.setDefault(locale)
        Configuration(configuration).apply { setLocale(locale) }.also {
            @Suppress("DEPRECATION")
            resources.updateConfiguration(it, resources.displayMetrics)
        }
    }
    CompositionLocalProvider(LocalConfiguration provides appConfiguration, content = content)
}

internal fun localeFor(language: AppLanguage, phone: Locale): Locale =
    Locale.Builder().setLanguage(language.code).setRegion(phone.country).build()
