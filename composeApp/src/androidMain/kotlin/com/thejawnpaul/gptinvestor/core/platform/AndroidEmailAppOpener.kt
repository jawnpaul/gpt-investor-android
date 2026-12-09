package com.thejawnpaul.gptinvestor.core.platform

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import org.koin.core.annotation.Singleton

@Singleton(binds = [EmailAppOpener::class])
class AndroidEmailAppOpener(private val context: Context) : EmailAppOpener {

    override fun canOpen(email: String): Boolean = context.packageManager
        .queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_EMAIL), 0)
        .isNotEmpty()

    override fun open(email: String): Boolean = try {
        val intent = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_EMAIL)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}
