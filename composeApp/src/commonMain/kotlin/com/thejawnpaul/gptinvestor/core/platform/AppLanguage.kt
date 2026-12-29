package com.thejawnpaul.gptinvestor.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

enum class AppLanguage(val code: String, val ownName: String, val rightToLeft: Boolean = false) {
    English("en", "English"),
    German("de", "Deutsch"),
    Ukrainian("uk", "Українська"),
    Urdu("ur", "اردو", rightToLeft = true);

    companion object {
        fun fromCode(code: String?): AppLanguage? = entries.firstOrNull { it.code == code }

        fun shownFor(localeLanguage: String): AppLanguage = fromCode(localeLanguage) ?: English
    }
}

@Composable
fun ProvideAppLanguage(language: AppLanguage?, content: @Composable () -> Unit) {
    ApplyLanguage(language) {
        val direction = when (language?.rightToLeft) {
            true -> LayoutDirection.Rtl
            false -> LayoutDirection.Ltr
            null -> LocalLayoutDirection.current
        }
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            key(language) { content() }
        }
    }
}

@Composable
internal expect fun ApplyLanguage(language: AppLanguage?, content: @Composable () -> Unit)
