package com.thejawnpaul.gptinvestor.core.platform

import co.touchlab.kermit.Logger
import com.thejawnpaul.gptinvestor.bridges.StoreReviewProvider
import com.thejawnpaul.gptinvestor.core.di.MainDispatcher
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationState

private const val READY_CHECK_INTERVAL_MS = 500L
private const val READY_TIMEOUT_MS = 60_000L

@Singleton(binds = [StoreReviewRequester::class])
class IosStoreReviewRequester(@Provided @param:MainDispatcher private val mainDispatcher: CoroutineDispatcher) :
    StoreReviewRequester {

    override val isAvailable = true

    override suspend fun requestReview(): Boolean = withContext(mainDispatcher) {
        try {
            withTimeoutOrNull(READY_TIMEOUT_MS) {
                while (!isAppInFront()) delay(READY_CHECK_INTERVAL_MS)
            } ?: return@withContext false
            StoreReviewProvider.shared().requestReview()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.e(e) { "Store review request failed" }
            false
        }
    }

    private fun isAppInFront(): Boolean {
        val application = UIApplication.sharedApplication
        if (application.applicationState != UIApplicationState.UIApplicationStateActive) return false
        return application.keyWindow?.rootViewController?.presentedViewController == null
    }
}
