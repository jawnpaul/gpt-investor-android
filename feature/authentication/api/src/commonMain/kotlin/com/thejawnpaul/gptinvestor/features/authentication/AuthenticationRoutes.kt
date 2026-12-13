package com.thejawnpaul.gptinvestor.features.authentication

import io.ktor.http.encodeURLParameter

object AuthenticationRoutes {
    const val LANDING = "default_authentication_screen"
    const val SIGN_UP = "sign_up_screen"
    const val LOGIN = "login_screen"
    const val LOGIN_PATTERN = "login_screen?email={email}"
    const val FORGOT_PASSWORD = "forgot_password_screen?email={email}"

    fun login(email: String) = "login_screen?email=${email.encodeURLParameter()}"

    fun forgotPassword(email: String) = "forgot_password_screen?email=${email.encodeURLParameter()}"
}
