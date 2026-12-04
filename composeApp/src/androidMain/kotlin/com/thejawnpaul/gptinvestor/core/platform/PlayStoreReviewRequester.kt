package com.thejawnpaul.gptinvestor.core.platform

import android.content.Context
import co.touchlab.kermit.Logger
import com.google.android.play.core.review.ReviewManagerFactory
import com.thejawnpaul.gptinvestor.core.di.MainDispatcher
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton

@Singleton(binds = [StoreReviewRequester::class])
class PlayStoreReviewRequester(
    private val context: Context,
    @Provided @param:MainDispatcher private val mainDispatcher: CoroutineDispatcher
) : StoreReviewRequester {

    override val isAvailable = true

    override suspend fun requestReview() {
        withContext(mainDispatcher) {
            val activity = ActivityContextHolder.get() ?: return@withContext
            try {
                val manager = ReviewManagerFactory.create(context)
                val reviewInfo = manager.requestReviewFlow().await()
                manager.launchReviewFlow(activity, reviewInfo).await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.e(e) { "Store review request failed" }
            }
        }
    }
}
