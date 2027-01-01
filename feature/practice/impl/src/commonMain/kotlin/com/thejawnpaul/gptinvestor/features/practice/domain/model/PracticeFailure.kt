package com.thejawnpaul.gptinvestor.features.practice.domain.model

import com.thejawnpaul.gptinvestor.core.functional.Failure

sealed class PracticeFailure(val code: String) : Failure.FeatureFailure() {
    data object SignUpRequired : PracticeFailure("sign_up_required")

    data class InvalidOrder(val message: String?) : PracticeFailure("invalid_order")

    data class BelowMinimum(val minimum: Money?, val sharePrice: Money?) : PracticeFailure("below_minimum")

    data class InsufficientCash(val available: Money?) : PracticeFailure("insufficient_cash")

    data class InsufficientShares(val available: String?) : PracticeFailure("insufficient_shares")

    data object UnknownTicker : PracticeFailure("unknown_ticker")

    data object PriceUnavailable : PracticeFailure("price_unavailable")

    data object RateUnavailable : PracticeFailure("rate_unavailable")

    data object Paused : PracticeFailure("practice_paused")

    data class NotCancellable(val order: PracticeOrder?) : PracticeFailure("order_not_cancellable")

    data object NotFound : PracticeFailure("not_found")

    data object NotDue : PracticeFailure("not_due")

    data object InvalidAnswer : PracticeFailure("invalid_answer")

    data object Busy : PracticeFailure("busy")
}
