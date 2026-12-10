package com.thejawnpaul.gptinvestor.features.authentication.domain

class ResendRateLimitedException(val retryAfterSeconds: Long?) : Exception("Resend rate limited")
