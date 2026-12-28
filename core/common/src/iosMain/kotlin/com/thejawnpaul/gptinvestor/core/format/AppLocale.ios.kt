package com.thejawnpaul.gptinvestor.core.format

import platform.Foundation.NSLocale
import platform.Foundation.currentLocale
import platform.Foundation.languageCode
import platform.Foundation.preferredLanguages

fun appLocale(): NSLocale {
    val current = NSLocale.currentLocale
    val tag = NSLocale.preferredLanguages.firstOrNull() as? String ?: return current
    val language = tag.substringBefore('-')
    val isPicked = language != current.languageCode && (language in TRANSLATED || language == ENGLISH)
    return if (isPicked) NSLocale(localeIdentifier = tag) else current
}

private const val ENGLISH = "en"
