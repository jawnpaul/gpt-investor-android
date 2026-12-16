package com.thejawnpaul.gptinvestor.features.review.presentation

import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.functional.getOrElse
import com.thejawnpaul.gptinvestor.core.platform.StoreReviewRequester
import com.thejawnpaul.gptinvestor.core.preferences.AppPreferences
import com.thejawnpaul.gptinvestor.core.session.CapabilityProvider
import com.thejawnpaul.gptinvestor.features.premium.domain.PremiumEventBus
import com.thejawnpaul.gptinvestor.features.review.domain.ReviewPromptTracker
import com.thejawnpaul.gptinvestor.features.review.domain.model.ReviewMoment
import com.thejawnpaul.gptinvestor.features.review.domain.usecases.GetActiveReviewMomentsUseCase
import com.thejawnpaul.gptinvestor.features.review.domain.usecases.MarkReviewPromptShownUseCase
import kotlin.concurrent.Volatile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton

private const val EVENT_REVIEW_PROMPT_REQUESTED = "review-prompt-requested"
private const val PARAM_MOMENT = "moment"

@Singleton(binds = [ReviewPromptTracker::class])
class ReviewPromptController(
    private val getActiveMoments: GetActiveReviewMomentsUseCase,
    private val markShown: MarkReviewPromptShownUseCase,
    private val premiumEventBus: PremiumEventBus,
    private val preferences: AppPreferences,
    private val capabilityProvider: CapabilityProvider,
    private val storeReviewRequester: StoreReviewRequester,
    @Provided private val analyticsLogger: AnalyticsLogger,
    @Provided private val scope: CoroutineScope
) : ReviewPromptTracker {

    private val mutex = Mutex()

    @Volatile
    private var started = false

    @Volatile
    private var hadSetback = false

    private var askedThisSession = false

    override fun startSession() {
        if (started) return
        started = true
        scope.launch { premiumEventBus.events.collect { hadSetback = true } }
    }

    override fun onMoment(moment: ReviewMoment) {
        if (!storeReviewRequester.isAvailable) return
        scope.launch {
            mutex.withLock {
                if (hadSetback || askedThisSession) return@launch
                if (!capabilityProvider.capabilities.first().canBeAskedForReview) return@launch
                if (preferences.isUserLoggedIn.first() != true) return@launch
                val moments = getActiveMoments.run(GetActiveReviewMomentsUseCase.None()).first().getOrElse(emptySet())
                if (moment.id !in moments || hadSetback) return@launch
                askedThisSession = true
                analyticsLogger.logEvent(EVENT_REVIEW_PROMPT_REQUESTED, mapOf(PARAM_MOMENT to moment.id))
                if (storeReviewRequester.requestReview()) markShown(MarkReviewPromptShownUseCase.None())
            }
        }
    }

    override fun onSetback() {
        hadSetback = true
    }
}
