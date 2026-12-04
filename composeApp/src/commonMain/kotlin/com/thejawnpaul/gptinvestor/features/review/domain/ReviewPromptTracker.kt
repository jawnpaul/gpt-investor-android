package com.thejawnpaul.gptinvestor.features.review.domain

import com.thejawnpaul.gptinvestor.features.review.domain.model.ReviewMoment

interface ReviewPromptTracker {

    fun startSession()

    fun onMoment(moment: ReviewMoment)

    fun onSetback()
}
