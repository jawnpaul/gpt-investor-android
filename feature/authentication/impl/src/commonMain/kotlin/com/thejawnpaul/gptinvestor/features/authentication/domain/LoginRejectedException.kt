package com.thejawnpaul.gptinvestor.features.authentication.domain

internal class LoginRejectedException(val statusCode: Int, val errorCode: String?) :
    Exception("Backend login failed: $statusCode")
