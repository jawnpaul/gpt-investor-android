package com.thejawnpaul.gptinvestor.features.authentication.data.remote

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class ErrorBody(val message: String? = null)

private val lenientJson = Json { ignoreUnknownKeys = true }

internal fun extractApiErrorMessage(errorBody: String?, fallback: String): String {
    if (errorBody == null) return fallback
    return try {
        lenientJson.decodeFromString<ErrorBody>(errorBody).message ?: fallback
    } catch (e: Exception) {
        fallback
    }
}
