package com.thejawnpaul.gptinvestor.features.authentication.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalAutofillManager
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.thejawnpaul.gptinvestor.authentication.Res
import com.thejawnpaul.gptinvestor.authentication.guest_session_started
import com.thejawnpaul.gptinvestor.core.navigation.NavigateOptions
import com.thejawnpaul.gptinvestor.core.navigation.Navigator
import com.thejawnpaul.gptinvestor.core.navigation.Page
import com.thejawnpaul.gptinvestor.core.navigation.PageProvider
import com.thejawnpaul.gptinvestor.core.navigation.PageScope
import com.thejawnpaul.gptinvestor.features.authentication.AuthenticationExit
import com.thejawnpaul.gptinvestor.features.authentication.AuthenticationRoutes
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import org.jetbrains.compose.resources.getString
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Single

@Single(binds = [PageProvider::class])
internal class AuthenticationPages(@Provided private val exit: AuthenticationExit) : PageProvider {
    override val pages = listOf(
        Page(route = AuthenticationRoutes.LANDING) { LandingPage() },
        Page(
            route = AuthenticationRoutes.LOGIN_PATTERN,
            arguments = listOf(
                navArgument(LOGIN_EMAIL_ARG) {
                    type = NavType.StringType
                    defaultValue = ""
                },
                navArgument(LOGIN_SIGN_UP_ARG) {
                    type = NavType.BoolType
                    defaultValue = false
                }
            )
        ) { LoginPage(exit) },
        Page(
            route = AuthenticationRoutes.FORGOT_PASSWORD,
            arguments = listOf(
                navArgument(FORGOT_PASSWORD_EMAIL_ARG) {
                    type = NavType.StringType
                    defaultValue = ""
                }
            )
        ) { ForgotPasswordPage() },
        Page(route = AuthenticationRoutes.SIGN_UP) { SignUpPage(exit, email = false) },
        Page(route = AuthenticationRoutes.SIGN_UP_EMAIL) { SignUpPage(exit, email = true) }
    )
}

@Composable
private fun PageScope.LandingPage() {
    val viewModel = koinViewModel<DefaultAuthenticationViewModel>()
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        viewModel.actions.onEach { action ->
            when (action) {
                DefaultAuthenticationAction.OnGoToSignUp -> navigator.navigate(AuthenticationRoutes.SIGN_UP)

                DefaultAuthenticationAction.OnGoToLogin -> navigator.navigate(AuthenticationRoutes.LOGIN)
            }
        }.launchIn(scope)
    }

    DefaultAuthenticationScreen(onEvent = viewModel::handleEvent)
}

@Composable
private fun PageScope.LoginPage(exit: AuthenticationExit) {
    val viewModel = koinViewModel<LoginViewModel>()
    val state = viewModel.loginUiState.collectAsState()
    val scope = rememberCoroutineScope()
    val autofillManager = LocalAutofillManager.current
    LaunchedEffect(Unit) {
        viewModel.actions.onEach { action ->
            when (action) {
                LoginUiAction.OnGoBack -> navigator.navigateUp()

                LoginUiAction.OnGoToSignUp -> navigator.navigate(
                    route = AuthenticationRoutes.SIGN_UP,
                    options = NavigateOptions(popUpToRoute = AuthenticationRoutes.LOGIN_PATTERN, inclusive = true)
                )

                is LoginUiAction.OnShowToast -> showMessage(action.message)

                LoginUiAction.OnGoToHome -> {
                    autofillManager?.commit()
                    exit.onSignedIn(navigator)
                }

                LoginUiAction.OnGoToStockPick -> {
                    autofillManager?.commit()
                    exit.onSignedUp(navigator)
                }

                is LoginUiAction.OnGoToForgotPassword -> {
                    navigator.navigate(AuthenticationRoutes.forgotPassword(action.email))
                }

                is LoginUiAction.InvalidSubmit -> Unit
            }
        }.launchIn(scope)
    }
    val invalidSubmits = remember(viewModel) {
        viewModel.actions.filterIsInstance<LoginUiAction.InvalidSubmit>().map { it.firstInvalid }
    }
    val showBack = remember { navigator.previousRoute() != null }
    LoginScreen(
        state = state.value,
        onEvent = viewModel::handleEvent,
        invalidSubmits = invalidSubmits,
        showBack = showBack
    )
}

@Composable
private fun PageScope.ForgotPasswordPage() {
    val viewModel = koinViewModel<ForgotPasswordViewModel>()
    val state = viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        viewModel.actions.onEach { action ->
            when (action) {
                ForgotPasswordUiAction.OnGoBack -> navigator.navigateUp()

                is ForgotPasswordUiAction.OnShowToast -> showMessage(action.message)
            }
        }.launchIn(scope)
    }

    ForgotPasswordScreen(state = state.value, onEvent = viewModel::handleEvent)
}

@Composable
private fun PageScope.SignUpPage(exit: AuthenticationExit, email: Boolean) {
    val viewModel = koinViewModel<SignUpViewModel>()
    val state = viewModel.signUpUiState.collectAsState()
    val scope = rememberCoroutineScope()
    val autofillManager = LocalAutofillManager.current
    LaunchedEffect(Unit) {
        viewModel.actions.onEach { action ->
            when (action) {
                SignUpUiAction.OnGoBack -> navigator.popBackStack()

                SignUpUiAction.OnGoToHome -> exit.onSignedIn(navigator)

                SignUpUiAction.OnGoToStockPick -> exit.onSignedUp(navigator)

                SignUpUiAction.OnGoToLogin -> navigator.replaceSignUpWithLogin(email = "", signUp = false)

                is SignUpUiAction.OnContinueToLogin -> navigator.replaceSignUpWithLogin(action.email, action.signUp)

                SignUpUiAction.OnGuestSessionStarted -> {
                    showMessage(getString(Res.string.guest_session_started))
                    exit.onGuestSessionStarted(navigator)
                }

                SignUpUiAction.OnGoToEmailSignUp -> navigator.navigate(AuthenticationRoutes.SIGN_UP_EMAIL)

                is SignUpUiAction.OpenUrl -> navigator.openLink(action.url)

                SignUpUiAction.OnAccountCreated -> autofillManager?.commit()

                is SignUpUiAction.OnShowToast -> showMessage(action.message)

                is SignUpUiAction.InvalidSubmit -> Unit
            }
        }.launchIn(scope)
    }
    if (email) {
        val invalidSubmits = remember(viewModel) {
            viewModel.actions.filterIsInstance<SignUpUiAction.InvalidSubmit>().map { it.firstInvalid }
        }
        SignUpEmailScreen(state = state.value, onEvent = viewModel::handleEvent, invalidSubmits = invalidSubmits)
    } else {
        val showBack = remember { navigator.previousRoute() != null }
        SignUpStartScreen(state = state.value, onEvent = viewModel::handleEvent, showBack = showBack)
    }
}

private fun Navigator.replaceSignUpWithLogin(email: String, signUp: Boolean) {
    navigate(
        route = AuthenticationRoutes.login(email, signUp),
        options = NavigateOptions(popUpToRoute = AuthenticationRoutes.SIGN_UP, inclusive = true)
    )
}
