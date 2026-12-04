package com.thejawnpaul.gptinvestor.features.feedback

import co.touchlab.kermit.Logger
import com.thejawnpaul.gptinvestor.features.conversation.data.local.dao.MessageDao
import com.thejawnpaul.gptinvestor.features.review.domain.ReviewPromptTracker
import com.thejawnpaul.gptinvestor.features.review.domain.model.ReviewMoment
import org.koin.core.annotation.Singleton

@Singleton(binds = [FeedbackRepository::class])
class FeedbackRepositoryImpl(private val messageDao: MessageDao, private val reviewPromptTracker: ReviewPromptTracker) :
    FeedbackRepository {
    override suspend fun giveFeedback(messageId: Long, status: Int, reason: String?) {
        try {
            val message = messageDao.getSingleMessage(messageId).copy(feedbackStatus = status)
            messageDao.updateMessage(message)
            Logger.d("Feedback submitted")
            when (status) {
                1 -> reviewPromptTracker.onMoment(ReviewMoment.AnswerLiked)
                -1 -> reviewPromptTracker.onSetback()
            }
        } catch (e: Exception) {
            Logger.e(e.stackTraceToString())
        }
    }
}
