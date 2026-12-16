package com.thejawnpaul.gptinvestor.features.authentication.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.thejawnpaul.gptinvestor.authentication.Res
import com.thejawnpaul.gptinvestor.authentication.apple_icon
import com.thejawnpaul.gptinvestor.authentication.auth_continue_with_lead
import com.thejawnpaul.gptinvestor.authentication.auth_email_word
import com.thejawnpaul.gptinvestor.authentication.continue_as_guest
import com.thejawnpaul.gptinvestor.authentication.continue_with_apple
import com.thejawnpaul.gptinvestor.authentication.continue_with_google
import com.thejawnpaul.gptinvestor.authentication.google_icon
import com.thejawnpaul.gptinvestor.core.platform.Platform
import com.thejawnpaul.gptinvestor.core.platform.PlatformContext
import com.thejawnpaul.gptinvestor.core.platform.PlatformType
import com.thejawnpaul.gptinvestor.theme.GPTInvestorTheme
import com.thejawnpaul.gptinvestor.theme.GiAuthTheme
import com.thejawnpaul.gptinvestor.theme.GiSpace
import com.thejawnpaul.gptinvestor.theme.GiTheme
import com.thejawnpaul.gptinvestor.theme.Res as GiRes
import com.thejawnpaul.gptinvestor.theme.back
import com.thejawnpaul.gptinvestor.theme.components.GiButton
import com.thejawnpaul.gptinvestor.theme.components.GiButtonSize
import com.thejawnpaul.gptinvestor.theme.components.GiButtonVariant
import com.thejawnpaul.gptinvestor.theme.components.GiFillScrollColumn
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@Composable
internal fun SignUpStartScreen(
    state: SignUpUiState,
    onEvent: (SignUpUiEvent) -> Unit,
    modifier: Modifier = Modifier,
    showBack: Boolean = true,
    platformContext: PlatformContext = koinInject()
) {
    GiAuthTheme {
        val colors = GiTheme.colors
        val loadingMethod = state.loadingMethod
        GiFillScrollColumn(
            modifier = modifier
                .fillMaxSize()
                .background(colors.bg)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(start = GiSpace.gutter, end = GiSpace.gutter, top = GiSpace.x2, bottom = GiSpace.x4)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showBack) {
                    AuthBackButton(onClick = {
                        onEvent(SignUpUiEvent.GoBack)
                    }, contentDescription = stringResource(GiRes.string.back))
                } else {
                    Spacer(modifier = Modifier.size(GiSpace.touchTarget))
                }
                if (state.showGuest) {
                    GiButton(
                        text = stringResource(Res.string.continue_as_guest),
                        onClick = { onEvent(SignUpUiEvent.ContinueAsGuest) },
                        size = GiButtonSize.Medium,
                        variant = GiButtonVariant.Text,
                        enabled = state.isGuestEnabled,
                        loading = loadingMethod == AuthMethod.Guest
                    )
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            UspCarousel(modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.weight(1f))
            Column(verticalArrangement = Arrangement.spacedBy(GiSpace.x3)) {
                AuthProviderButton(
                    text = stringResource(Res.string.continue_with_google),
                    onClick = { onEvent(SignUpUiEvent.SignUpWithGoogle(platformContext = platformContext)) },
                    modifier = Modifier.fillMaxWidth(),
                    icon = painterResource(Res.drawable.google_icon),
                    filled = true,
                    enabled = state.isGoogleEnabled,
                    loading = loadingMethod == AuthMethod.Google
                )
                if (Platform.type == PlatformType.IOS) {
                    AuthProviderButton(
                        text = stringResource(Res.string.continue_with_apple),
                        onClick = { onEvent(SignUpUiEvent.SingUpWithApple) },
                        modifier = Modifier.fillMaxWidth(),
                        icon = painterResource(Res.drawable.apple_icon),
                        tintIcon = true,
                        enabled = state.isAppleEnabled,
                        loading = loadingMethod == AuthMethod.Apple
                    )
                }
            }
            AuthFooterLink(
                prefix = stringResource(Res.string.auth_continue_with_lead),
                action = stringResource(Res.string.auth_email_word),
                onClick = { onEvent(SignUpUiEvent.GoToEmail) },
                modifier = Modifier.padding(top = GiSpace.x1)
            )
            AuthLegal(
                onTerms = { onEvent(SignUpUiEvent.OpenTerms) },
                onPrivacy = { onEvent(SignUpUiEvent.OpenPrivacyPolicy) },
                modifier = Modifier.padding(top = GiSpace.x10)
            )
        }
    }
}

@Preview
@Composable
private fun SignUpStartScreenPreview() {
    GPTInvestorTheme {
        SignUpStartScreen(
            state = SignUpUiState(showGuest = true),
            onEvent = {},
            platformContext = object : PlatformContext {}
        )
    }
}
