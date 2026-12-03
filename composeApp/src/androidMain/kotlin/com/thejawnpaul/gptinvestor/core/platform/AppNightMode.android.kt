package com.thejawnpaul.gptinvestor.core.platform

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration

@Composable
actual fun ProvideAppNightMode(isDark: Boolean?, content: @Composable () -> Unit) {
    val configuration = LocalConfiguration.current
    val appConfiguration = remember(configuration, isDark) {
        if (isDark == null) {
            configuration
        } else {
            Configuration(configuration).apply {
                val nightMode = if (isDark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
                uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or nightMode
            }
        }
    }
    CompositionLocalProvider(LocalConfiguration provides appConfiguration, content = content)
}
