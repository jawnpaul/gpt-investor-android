package com.thejawnpaul.gptinvestor.features.authentication.data.remote

import com.thejawnpaul.gptinvestor.core.api.KtorResponse
import com.thejawnpaul.gptinvestor.core.api.toKtorResponse
import com.thejawnpaul.gptinvestor.remote.GuestTokenRequest
import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton

@Singleton
internal class AuthenticationApiService(@Provided private val client: HttpClient) {
    suspend fun loginWithEmailAndPassword(request: LoginRequest): KtorResponse<LoginResponse> =
        client.post("v1.1/login") {
            setBody(request)
        }.toKtorResponse()

    suspend fun resendVerificationEmail(request: LoginRequest): KtorResponse<ResendVerificationResponse> =
        client.post("v1.1/resend-verification") {
            setBody(request)
        }.toKtorResponse()

    suspend fun loginWithFirebase(request: FirebaseLoginRequest): KtorResponse<LoginResponse> =
        client.post("v1.1/firebase-login") {
            setBody(request)
        }.toKtorResponse()

    suspend fun signUpWithEmailAndPassword(request: SignUpRequest): KtorResponse<SignUpResponse> =
        client.post("v1.1/register") {
            setBody(request)
        }.toKtorResponse()

    suspend fun requestPasswordReset(request: ForgotPasswordRequest): KtorResponse<ForgotPasswordResponse> =
        client.post("v1.1/forgot-password") {
            setBody(request)
        }.toKtorResponse()

    suspend fun guestLogin(request: GuestTokenRequest): KtorResponse<LoginResponse> = client.post("v1/guest-login") {
        setBody(request)
    }.toKtorResponse()
}
