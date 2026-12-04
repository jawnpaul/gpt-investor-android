package com.thejawnpaul.gptinvestor.features.review.domain.model

enum class ReviewMoment(val id: String) {
    BriefRead("brief_read"),
    AnswerLiked("answer_liked"),
    ContentShared("content_shared"),
    StockAdded("stock_added"),
    DigestRead("digest_read")
}
