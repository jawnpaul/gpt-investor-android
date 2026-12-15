package com.thejawnpaul.gptinvestor.features.review.presentation

import com.thejawnpaul.gptinvestor.analytics.AnalyticsLogger
import com.thejawnpaul.gptinvestor.core.functional.Either
import com.thejawnpaul.gptinvestor.core.functional.Failure
import com.thejawnpaul.gptinvestor.core.platform.StoreReviewRequester
import com.thejawnpaul.gptinvestor.core.preferences.AppPreferences
import com.thejawnpaul.gptinvestor.core.session.UserCapabilities
import com.thejawnpaul.gptinvestor.features.premium.domain.PremiumEventBus
import com.thejawnpaul.gptinvestor.features.review.domain.model.ReviewMoment
import com.thejawnpaul.gptinvestor.features.review.domain.repository.IReviewPromptRepository
import com.thejawnpaul.gptinvestor.features.review.domain.usecases.GetActiveReviewMomentsUseCase
import com.thejawnpaul.gptinvestor.features.review.domain.usecases.MarkReviewPromptShownUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test

class ReviewPromptControllerTest {

    private val repository: IReviewPromptRepository = mockk(relaxed = true)
    private val preferences: AppPreferences = mockk()
    private val storeReviewRequester: StoreReviewRequester = mockk(relaxed = true)
    private val analyticsLogger: AnalyticsLogger = mockk(relaxed = true)
    private val premiumEventBus = PremiumEventBus()

    private fun TestScope.controller(
        activeMoments: Either<Failure, Set<String>> = Either.Right(setOf(ReviewMoment.BriefRead.id)),
        canBeAskedForReview: Boolean = true,
        isSignedIn: Boolean = true,
        isAvailable: Boolean = true,
        dialogLaunched: Boolean = true
    ): ReviewPromptController {
        coEvery { repository.getActiveMoments() } returns activeMoments
        every { preferences.isUserLoggedIn } returns flowOf(isSignedIn)
        every { storeReviewRequester.isAvailable } returns isAvailable
        coEvery { storeReviewRequester.requestReview() } returns dialogLaunched
        val dispatcher = StandardTestDispatcher(testScheduler)
        return ReviewPromptController(
            getActiveMoments = GetActiveReviewMomentsUseCase(dispatcher, backgroundScope, repository),
            markShown = MarkReviewPromptShownUseCase(dispatcher, backgroundScope, repository),
            premiumEventBus = premiumEventBus,
            preferences = preferences,
            capabilityProvider = mockk {
                every { capabilities } returns
                    MutableStateFlow(UserCapabilities(canBeAskedForReview = canBeAskedForReview))
            },
            storeReviewRequester = storeReviewRequester,
            analyticsLogger = analyticsLogger,
            scope = backgroundScope
        ).also {
            it.startSession()
            runCurrent()
        }
    }

    @Test
    fun `should request a review when the moment is active`() = runTest {
        val controller = controller()

        controller.onMoment(ReviewMoment.BriefRead)
        runCurrent()

        verify(exactly = 1) {
            analyticsLogger.logEvent("review-prompt-requested", mapOf("moment" to "brief_read"))
        }
        coVerify(exactly = 1) { storeReviewRequester.requestReview() }
        coVerify(exactly = 1) { repository.markShown() }
    }

    @Test
    fun `should not mark the prompt shown when the dialog did not launch`() = runTest {
        val controller = controller(dialogLaunched = false)

        controller.onMoment(ReviewMoment.BriefRead)
        runCurrent()

        coVerify(exactly = 1) { storeReviewRequester.requestReview() }
        coVerify(exactly = 0) { repository.markShown() }
    }

    @Test
    fun `should not request a review when the moment is not active`() = runTest {
        val controller = controller()

        controller.onMoment(ReviewMoment.StockAdded)
        runCurrent()

        coVerify(exactly = 0) { storeReviewRequester.requestReview() }
        coVerify(exactly = 0) { repository.markShown() }
    }

    @Test
    fun `should not request a review when the backend call fails`() = runTest {
        val controller = controller(activeMoments = Either.Left(Failure.NetworkConnection))

        controller.onMoment(ReviewMoment.BriefRead)
        runCurrent()

        coVerify(exactly = 0) { storeReviewRequester.requestReview() }
    }

    @Test
    fun `should not request a review when the session cannot be asked`() = runTest {
        val controller = controller(canBeAskedForReview = false)

        controller.onMoment(ReviewMoment.BriefRead)
        runCurrent()

        coVerify(exactly = 0) { repository.getActiveMoments() }
        coVerify(exactly = 0) { storeReviewRequester.requestReview() }
    }

    @Test
    fun `should not request a review when signed out`() = runTest {
        val controller = controller(isSignedIn = false)

        controller.onMoment(ReviewMoment.BriefRead)
        runCurrent()

        coVerify(exactly = 0) { storeReviewRequester.requestReview() }
    }

    @Test
    fun `should not request a review after a setback in the session`() = runTest {
        val controller = controller()

        controller.onSetback()
        controller.onMoment(ReviewMoment.BriefRead)
        runCurrent()

        coVerify(exactly = 0) { repository.getActiveMoments() }
        coVerify(exactly = 0) { storeReviewRequester.requestReview() }
    }

    @Test
    fun `should not request a review after the paywall showed in the session`() = runTest {
        val controller = controller()

        premiumEventBus.requestPremium(source = "watchlist_full")
        runCurrent()
        controller.onMoment(ReviewMoment.BriefRead)
        runCurrent()

        coVerify(exactly = 0) { storeReviewRequester.requestReview() }
    }

    @Test
    fun `should not ask the backend when the store has no rating dialog`() = runTest {
        val controller = controller(isAvailable = false)

        controller.onMoment(ReviewMoment.BriefRead)
        runCurrent()

        coVerify(exactly = 0) { repository.getActiveMoments() }
        coVerify(exactly = 0) { repository.markShown() }
    }

    @Test
    fun `should request a review at most once per session`() = runTest {
        val controller = controller()

        controller.onMoment(ReviewMoment.BriefRead)
        controller.onMoment(ReviewMoment.BriefRead)
        runCurrent()

        coVerify(exactly = 1) { storeReviewRequester.requestReview() }
        coVerify(exactly = 1) { repository.markShown() }
    }
}
