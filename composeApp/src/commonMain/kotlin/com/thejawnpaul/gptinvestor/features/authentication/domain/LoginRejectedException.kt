package com.thejawnpaul.gptinvestor.features.authentication.domain

class LoginRejectedException(val statusCode: Int, val errorCode: String?) :
    Exception("Backend login failed: $statusCode")
