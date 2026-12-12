package com.thejawnpaul.gptinvestor.core.api

import io.ktor.client.call.body
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess

class KtorResponse<T>(val isSuccessful: Boolean, val body: T?, val errorBody: String?, val code: Int)

suspend inline fun <reified T> HttpResponse.toKtorResponse(): KtorResponse<T> {
    val isSuccess = status.isSuccess()
    return KtorResponse(
        isSuccessful = isSuccess,
        body = if (isSuccess) body<T>() else null,
        errorBody = if (!isSuccess) bodyAsText() else null,
        code = status.value
    )
}
