package com.thejawnpaul.gptinvestor.features.review.presentation

import androidx.lifecycle.ViewModel
import com.thejawnpaul.gptinvestor.features.review.domain.ReviewPromptTracker
import com.thejawnpaul.gptinvestor.features.review.domain.model.ReviewMoment
import org.koin.core.annotation.KoinViewModel

@KoinViewModel
class DigestReadTracker(private val reviewPromptTracker: ReviewPromptTracker) : ViewModel() {

    private var digestShown = false

    fun onDigestShown() {
        digestShown = true
    }

    override fun onCleared() {
        if (digestShown) reviewPromptTracker.onMoment(ReviewMoment.DigestRead)
        super.onCleared()
    }
}
