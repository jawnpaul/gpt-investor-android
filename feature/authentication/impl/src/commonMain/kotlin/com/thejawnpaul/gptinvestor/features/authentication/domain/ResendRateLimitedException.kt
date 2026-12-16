package com.thejawnpaul.gptinvestor.features.authentication.domain

internal class ResendRateLimitedException(val retryAfterSeconds: Long?) : Exception("Resend rate limited")
