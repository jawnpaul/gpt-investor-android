package com.thejawnpaul.gptinvestor.features.authentication

import io.ktor.http.encodeURLParameter

object AuthenticationRoutes {
    const val LANDING = "default_authentication_screen"
    const val SIGN_UP = "sign_up_screen"
    const val SIGN_UP_EMAIL = "sign_up_email_screen"
    const val LOGIN = "login_screen"
    const val LOGIN_PATTERN = "login_screen?email={email}&signUp={signUp}"
    const val FORGOT_PASSWORD = "forgot_password_screen?email={email}"

    val entryRoutes = setOf(LANDING, SIGN_UP, SIGN_UP_EMAIL, LOGIN, LOGIN_PATTERN)

    fun login(email: String, signUp: Boolean = false) =
        "login_screen?email=${email.encodeURLParameter()}&signUp=$signUp"

    fun forgotPassword(email: String) = "forgot_password_screen?email=${email.encodeURLParameter()}"
}
