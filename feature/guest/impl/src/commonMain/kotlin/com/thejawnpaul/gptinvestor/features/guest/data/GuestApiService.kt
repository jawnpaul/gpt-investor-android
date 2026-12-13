package com.thejawnpaul.gptinvestor.features.guest.data

import com.thejawnpaul.gptinvestor.core.api.KtorResponse
import com.thejawnpaul.gptinvestor.core.api.toKtorResponse
import com.thejawnpaul.gptinvestor.remote.GuestTokenRequest
import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton

@Singleton
internal class GuestApiService(@Provided private val client: HttpClient) {
    suspend fun guestLogin(request: GuestTokenRequest): KtorResponse<GuestLoginResponse> =
        client.post("v1/guest-login") {
            setBody(request)
        }.toKtorResponse()
}

@Serializable
internal data class GuestLoginResponse(
    @SerialName("access_token") val accessToken: String? = null,
    @SerialName("message") val message: String? = null
)
