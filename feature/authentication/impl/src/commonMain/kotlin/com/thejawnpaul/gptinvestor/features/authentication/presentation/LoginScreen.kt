package com.thejawnpaul.gptinvestor.features.authentication.presentation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseOutQuart
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.thejawnpaul.gptinvestor.authentication.Res
import com.thejawnpaul.gptinvestor.authentication.apple_icon
import com.thejawnpaul.gptinvestor.authentication.auth_new_here_lead
import com.thejawnpaul.gptinvestor.authentication.email_address
import com.thejawnpaul.gptinvestor.authentication.email_placeholder
import com.thejawnpaul.gptinvestor.authentication.error_email_invalid
import com.thejawnpaul.gptinvestor.authentication.forgot_password
import com.thejawnpaul.gptinvestor.authentication.google_icon
import com.thejawnpaul.gptinvestor.authentication.hide_password
import com.thejawnpaul.gptinvestor.authentication.log_in_with_apple
import com.thejawnpaul.gptinvestor.authentication.log_in_with_google
import com.thejawnpaul.gptinvestor.authentication.login_error_invalid_credentials
import com.thejawnpaul.gptinvestor.authentication.login_error_password_empty
import com.thejawnpaul.gptinvestor.authentication.login_password_placeholder
import com.thejawnpaul.gptinvestor.authentication.login_reset_password_link
import com.thejawnpaul.gptinvestor.authentication.or
import com.thejawnpaul.gptinvestor.authentication.password
import com.thejawnpaul.gptinvestor.authentication.show_password
import com.thejawnpaul.gptinvestor.core.platform.Platform
import com.thejawnpaul.gptinvestor.core.platform.PlatformContext
import com.thejawnpaul.gptinvestor.core.platform.PlatformType
import com.thejawnpaul.gptinvestor.theme.GPTInvestorTheme
import com.thejawnpaul.gptinvestor.theme.GiAuthTheme
import com.thejawnpaul.gptinvestor.theme.GiMotion
import com.thejawnpaul.gptinvestor.theme.GiSpace
import com.thejawnpaul.gptinvestor.theme.GiTheme
import com.thejawnpaul.gptinvestor.theme.Res as GiRes
import com.thejawnpaul.gptinvestor.theme.back
import com.thejawnpaul.gptinvestor.theme.components.GiButton
import com.thejawnpaul.gptinvestor.theme.components.GiButtonSize
import com.thejawnpaul.gptinvestor.theme.components.GiButtonVariant
import com.thejawnpaul.gptinvestor.theme.components.GiFillScrollColumn
import com.thejawnpaul.gptinvestor.theme.components.GiHaptics
import com.thejawnpaul.gptinvestor.theme.components.GiIcons
import com.thejawnpaul.gptinvestor.theme.components.GiLink
import com.thejawnpaul.gptinvestor.theme.components.GiOrDivider
import com.thejawnpaul.gptinvestor.theme.components.GiTextField
import com.thejawnpaul.gptinvestor.theme.login
import com.thejawnpaul.gptinvestor.theme.rememberGiStateFade
import com.thejawnpaul.gptinvestor.theme.sign_up
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@Composable
internal fun LoginScreen(
    state: LoginUiState,
    onEvent: (LoginUiEvent) -> Unit,
    modifier: Modifier = Modifier,
    invalidSubmits: Flow<LoginField> = emptyFlow(),
    showBack: Boolean = true,
    platformContext: PlatformContext = koinInject()
) {
    val scrollState = rememberScrollState()
    val haptics = LocalHapticFeedback.current
    val focusRequesters = remember { LoginField.entries.associateWith { FocusRequester() } }
    LaunchedEffect(invalidSubmits) {
        invalidSubmits.collect { field ->
            haptics.performHapticFeedback(GiHaptics.Reject)
            focusRequesters.getValue(field).requestFocus()
        }
    }
    val loadingMethod = state.loadingMethod
    val verifyEmailTransition = rememberGiStateFade<VerifyEmailUiState?>()
    val accountBlockTransition = rememberGiStateFade<AccountBlock?>()
    val signUpText = stringResource(GiRes.string.sign_up)
    val resetLinkText = stringResource(Res.string.login_reset_password_link)
    val passwordErrorText = when {
        state.passwordError -> stringResource(Res.string.login_error_password_empty)
        state.showInvalidCredentials -> stringResource(Res.string.login_error_invalid_credentials, resetLinkText)
        else -> null
    }
    GiAuthTheme {
        Scaffold(
            modifier = modifier,
            containerColor = GiTheme.colors.bg,
            contentWindowInsets = WindowInsets(0)
        ) { innerPadding ->
            GiFillScrollColumn(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(start = GiSpace.gutter, end = GiSpace.gutter, top = GiSpace.x2, bottom = GiSpace.x4),
                scrollState = scrollState
            ) {
                if (showBack) {
                    AuthBackButton(onClick = {
                        onEvent(LoginUiEvent.GoBack)
                    }, contentDescription = stringResource(GiRes.string.back))
                } else {
                    Spacer(modifier = Modifier.size(GiSpace.touchTarget))
                }
                AuthScreenTitle(
                    text = stringResource(GiRes.string.login),
                    modifier = Modifier.padding(top = GiSpace.x6)
                )
                Column(
                    modifier = Modifier.padding(top = GiSpace.x6),
                    verticalArrangement = Arrangement.spacedBy(GiSpace.x4)
                ) {
                    GiTextField(
                        value = state.email,
                        onValueChange = { onEvent(LoginUiEvent.EmailChanged(it)) },
                        label = stringResource(Res.string.email_address),
                        modifier = Modifier.focusRequester(focusRequesters.getValue(LoginField.Email)),
                        placeholder = stringResource(Res.string.email_placeholder),
                        errorText = if (state.emailError) stringResource(Res.string.error_email_invalid) else null,
                        isError = state.emailError || state.showInvalidCredentials,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        ),
                        leadingIcon = GiIcons.envelopeSimple,
                        contentType = ContentType.Username + ContentType.EmailAddress
                    )
                    Column {
                        GiTextField(
                            value = state.password,
                            onValueChange = { onEvent(LoginUiEvent.PasswordChanged(it)) },
                            label = stringResource(Res.string.password),
                            modifier = Modifier.focusRequester(focusRequesters.getValue(LoginField.Password)),
                            placeholder = stringResource(Res.string.login_password_placeholder),
                            errorText = passwordErrorText,
                            isError = state.passwordError || state.showInvalidCredentials,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { onEvent(LoginUiEvent.LoginClick) }),
                            leadingIcon = GiIcons.lock,
                            isPassword = true,
                            showPasswordContentDescription = stringResource(Res.string.show_password),
                            hidePasswordContentDescription = stringResource(Res.string.hide_password),
                            contentType = ContentType.Password,
                            errorLink = if (state.showInvalidCredentials && !state.passwordError) {
                                GiLink(resetLinkText) { onEvent(LoginUiEvent.ForgotPasswordClick) }
                            } else {
                                null
                            }
                        )
                        AnimatedVisibility(
                            visible = !state.showInvalidCredentials,
                            modifier = Modifier.align(Alignment.End),
                            enter = fadeIn(tween(GiMotion.BASE, delayMillis = GiMotion.INSTANT, easing = EaseOutQuart)),
                            exit = fadeOut(tween(GiMotion.INSTANT, easing = LinearEasing))
                        ) {
                            GiButton(
                                text = stringResource(Res.string.forgot_password),
                                onClick = { onEvent(LoginUiEvent.ForgotPasswordClick) },
                                size = GiButtonSize.Small,
                                variant = GiButtonVariant.Text
                            )
                        }
                        AnimatedContent(
                            targetState = state.verifyEmail,
                            transitionSpec = verifyEmailTransition,
                            contentKey = { it != null }
                        ) { verifyEmail ->
                            if (verifyEmail != null) {
                                VerifyEmailPanel(
                                    state = verifyEmail,
                                    onOpenEmailApp = { onEvent(LoginUiEvent.OpenEmailAppClick) },
                                    onResend = { onEvent(LoginUiEvent.ResendVerificationClick) },
                                    modifier = Modifier.padding(top = GiSpace.x4)
                                )
                            }
                        }
                        AnimatedContent(
                            targetState = state.accountBlock,
                            transitionSpec = accountBlockTransition,
                            contentKey = { it != null }
                        ) { block ->
                            if (block != null) {
                                AccountBlockBanner(
                                    block = block,
                                    modifier = Modifier.padding(top = GiSpace.x4),
                                    onResetPassword = { onEvent(LoginUiEvent.ForgotPasswordClick) }
                                )
                            }
                        }
                    }
                    GiButton(
                        text = stringResource(GiRes.string.login),
                        onClick = { onEvent(LoginUiEvent.LoginClick) },
                        modifier = Modifier
                            .fillMaxWidth()
                            // The "Forgot password?" link supplies the 16 gap above the button while it shows.
                            .then(if (state.showInvalidCredentials) Modifier.padding(top = GiSpace.x2) else Modifier),
                        enabled = state.isLoginEnabled,
                        loading = loadingMethod == AuthMethod.Email
                    )
                }
                GiOrDivider(text = stringResource(Res.string.or), modifier = Modifier.padding(top = GiSpace.x6))
                Column(
                    modifier = Modifier.padding(top = GiSpace.x4),
                    verticalArrangement = Arrangement.spacedBy(GiSpace.x3)
                ) {
                    if (Platform.type == PlatformType.IOS) {
                        AuthProviderButton(
                            text = stringResource(Res.string.log_in_with_apple),
                            onClick = { onEvent(LoginUiEvent.LoginWithApple) },
                            modifier = Modifier.fillMaxWidth(),
                            icon = painterResource(Res.drawable.apple_icon),
                            tintIcon = true,
                            enabled = state.isAppleEnabled,
                            loading = loadingMethod == AuthMethod.Apple
                        )
                    }
                    AuthProviderButton(
                        text = stringResource(Res.string.log_in_with_google),
                        onClick = { onEvent(LoginUiEvent.LoginWithGoogle(platformContext = platformContext)) },
                        modifier = Modifier.fillMaxWidth(),
                        icon = painterResource(Res.drawable.google_icon),
                        enabled = state.isGoogleEnabled,
                        loading = loadingMethod == AuthMethod.Google
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                AuthFooterLink(
                    prefix = stringResource(Res.string.auth_new_here_lead),
                    action = signUpText,
                    onClick = { onEvent(LoginUiEvent.GoToSignUp) },
                    // x8 pushed the link half off small phones (Nexus 5X); the free space above already separates it.
                    modifier = Modifier.padding(top = GiSpace.x2)
                )
            }
        }
    }
}

@Composable
private fun LoginScreenPreview(state: LoginUiState) {
    GPTInvestorTheme {
        LoginScreen(
            state = state,
            onEvent = {},
            platformContext = object : PlatformContext {}
        )
    }
}

@PreviewLightDark
@Preview(name = "200%", fontScale = 2f)
@Composable
private fun LoginEmptyPreview() {
    LoginScreenPreview(state = LoginUiState())
}

@PreviewLightDark
@Composable
private fun LoginLoadingPreview() {
    LoginScreenPreview(
        state = LoginUiState(
            email = "diogo@example.com",
            password = "investor2026",
            loadingMethod = AuthMethod.Email
        )
    )
}

@PreviewLightDark
@Composable
private fun LoginErrorPreview() {
    LoginScreenPreview(
        state = LoginUiState(
            email = "diogo@example.com",
            password = "investor2025",
            showInvalidCredentials = true
        )
    )
}

@PreviewLightDark
@Composable
private fun LoginVerifyEmailPreview() {
    LoginScreenPreview(
        state = LoginUiState(
            email = "diogo@example.com",
            password = "investor2026",
            verifyEmail = VerifyEmailUiState(email = "diogo@example.com", canOpenEmailApp = true)
        )
    )
}

@PreviewLightDark
@Composable
private fun LoginLockoutPreview() {
    LoginScreenPreview(
        state = LoginUiState(
            email = "diogo@example.com",
            password = "investor2026",
            accountBlock = AccountBlock.Lockout(message = null)
        )
    )
}
