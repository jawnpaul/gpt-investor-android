package com.thejawnpaul.gptinvestor.core.platform

import org.koin.core.annotation.Singleton
import platform.Foundation.NSURL
import platform.UIKit.UIApplication

@Singleton(binds = [EmailAppOpener::class])
class IosEmailAppOpener : EmailAppOpener {

    override fun canOpen(email: String): Boolean = mailUrl(email) != null

    override fun open(email: String): Boolean {
        val url = mailUrl(email) ?: return false
        UIApplication.sharedApplication.openURL(url, options = emptyMap<Any?, Any>(), completionHandler = null)
        return true
    }

    private fun mailUrl(email: String): NSURL? {
        val domain = email.substringAfterLast('@').lowercase()
        val providerUrl = PROVIDER_URLS.entries.firstOrNull { domain in it.value }?.key
        return listOfNotNull(providerUrl, APPLE_MAIL_URL)
            .mapNotNull { NSURL.URLWithString(it) }
            .firstOrNull { UIApplication.sharedApplication.canOpenURL(it) }
    }

    private companion object {
        const val APPLE_MAIL_URL = "message://"
        val PROVIDER_URLS = mapOf(
            "googlegmail://" to setOf("gmail.com", "googlemail.com"),
            "ms-outlook://" to setOf("outlook.com", "hotmail.com", "live.com", "msn.com"),
            "ymail://" to setOf("yahoo.com", "ymail.com")
        )
    }
}
