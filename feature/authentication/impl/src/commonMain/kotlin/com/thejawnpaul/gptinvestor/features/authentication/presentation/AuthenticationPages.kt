package com.thejawnpaul.gptinvestor.features.authentication.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalAutofillManager
import androidx.navigation.NavType
import androidx.navigation.navArgument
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
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Single

@Single(binds = [PageProvider::class])
internal class AuthenticationPages(@Provided private val exit: AuthenticationExit) : PageProvider {
    override val pages = listOf(
        Page(route = AuthenticationRoutes.LANDING) { LandingPage(exit) },
        Page(
            route = AuthenticationRoutes.LOGIN_PATTERN,
            arguments = listOf(
                navArgument(LOGIN_EMAIL_ARG) {
                    type = NavType.StringType
                    defaultValue = ""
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
        Page(route = AuthenticationRoutes.SIGN_UP) { SignUpPage(exit) }
    )
}

@Composable
private fun PageScope.LandingPage(exit: AuthenticationExit) {
    val viewModel = koinViewModel<DefaultAuthenticationViewModel>()
    val state = viewModel.loading.collectAsState()
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        viewModel.actions.onEach { action ->
            when (action) {
                DefaultAuthenticationAction.OnGoToHome -> exit.onGuestSessionStarted(navigator)

                DefaultAuthenticationAction.OnGoToSignUp -> navigator.navigate(AuthenticationRoutes.SIGN_UP)

                is DefaultAuthenticationAction.ShowToast -> showMessage(action.message)

                is DefaultAuthenticationAction.OpenUrl -> navigator.openLink(action.url)
            }
        }.launchIn(scope)
    }

    DefaultAuthenticationScreen(
        modifier = Modifier,
        onEvent = viewModel::handleEvent,
        loading = state.value
    )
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

                LoginUiAction.OnGoToSignUp -> navigator.navigate(AuthenticationRoutes.SIGN_UP)

                is LoginUiAction.OnShowToast -> showMessage(action.message)

                LoginUiAction.OnGoToHome -> {
                    autofillManager?.commit()
                    exit.onSignedIn(navigator)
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
    LoginScreen(state = state.value, onEvent = viewModel::handleEvent, invalidSubmits = invalidSubmits)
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
private fun PageScope.SignUpPage(exit: AuthenticationExit) {
    val viewModel = koinViewModel<SignUpViewModel>()
    val state = viewModel.signUpUiState.collectAsState()
    val scope = rememberCoroutineScope()
    val autofillManager = LocalAutofillManager.current
    LaunchedEffect(Unit) {
        viewModel.actions.onEach { action ->
            when (action) {
                SignUpUiAction.OnGoBack -> navigator.popBackStack()

                SignUpUiAction.OnGoToHome -> exit.onSignedIn(navigator)

                SignUpUiAction.OnGoToLogin -> navigator.navigate(AuthenticationRoutes.LOGIN)

                is SignUpUiAction.OnContinueToLogin -> navigator.replaceSignUpWithLogin(action.email)

                SignUpUiAction.OnAccountCreated -> autofillManager?.commit()

                is SignUpUiAction.OnShowToast -> showMessage(action.message)

                is SignUpUiAction.InvalidSubmit -> Unit
            }
        }.launchIn(scope)
    }
    val invalidSubmits = remember(viewModel) {
        viewModel.actions.filterIsInstance<SignUpUiAction.InvalidSubmit>().map { it.firstInvalid }
    }
    SignUpScreen(
        modifier = Modifier,
        state = state.value,
        onEvent = viewModel::handleEvent,
        invalidSubmits = invalidSubmits
    )
}

private fun Navigator.replaceSignUpWithLogin(email: String) {
    val loginIsBelow = previousRoute() == AuthenticationRoutes.LOGIN_PATTERN
    navigate(
        route = AuthenticationRoutes.login(email),
        options = NavigateOptions(
            popUpToRoute = if (loginIsBelow) AuthenticationRoutes.LOGIN_PATTERN else AuthenticationRoutes.SIGN_UP,
            inclusive = true
        )
    )
}
