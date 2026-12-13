package com.thejawnpaul.gptinvestor.features.authentication.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.thejawnpaul.gptinvestor.authentication.Res
import com.thejawnpaul.gptinvestor.authentication.login_error_account_disabled
import com.thejawnpaul.gptinvestor.authentication.login_error_too_many_attempts
import com.thejawnpaul.gptinvestor.authentication.login_reset_password
import com.thejawnpaul.gptinvestor.authentication.verify_email_body
import com.thejawnpaul.gptinvestor.authentication.verify_email_open_app
import com.thejawnpaul.gptinvestor.authentication.verify_email_rate_limited
import com.thejawnpaul.gptinvestor.authentication.verify_email_resend
import com.thejawnpaul.gptinvestor.authentication.verify_email_resend_in
import com.thejawnpaul.gptinvestor.authentication.verify_email_title
import com.thejawnpaul.gptinvestor.theme.GPTInvestorTheme
import com.thejawnpaul.gptinvestor.theme.GiSpace
import com.thejawnpaul.gptinvestor.theme.GiTheme
import com.thejawnpaul.gptinvestor.theme.components.GiBanner
import com.thejawnpaul.gptinvestor.theme.components.GiBannerTone
import com.thejawnpaul.gptinvestor.theme.components.GiButton
import com.thejawnpaul.gptinvestor.theme.components.GiButtonSize
import com.thejawnpaul.gptinvestor.theme.components.GiButtonVariant
import com.thejawnpaul.gptinvestor.theme.components.GiIcons
import com.thejawnpaul.gptinvestor.theme.components.GiText
import com.thejawnpaul.gptinvestor.theme.components.GiTextStyle
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun VerifyEmailPanel(
    state: VerifyEmailUiState,
    onOpenEmailApp: () -> Unit,
    onResend: () -> Unit,
    modifier: Modifier = Modifier,
    openEmailAppVariant: GiButtonVariant = GiButtonVariant.Secondary
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(GiSpace.x3)) {
        GiBanner(
            title = stringResource(Res.string.verify_email_title),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            subtitle = stringResource(Res.string.verify_email_body, state.email),
            icon = GiIcons.envelopeSimple,
            tone = GiBannerTone.Violet
        )
        if (state.canOpenEmailApp) {
            GiButton(
                text = stringResource(Res.string.verify_email_open_app),
                onClick = onOpenEmailApp,
                modifier = Modifier.fillMaxWidth(),
                variant = openEmailAppVariant
            )
        }
        GiButton(
            text = state.resendCountdown?.let { stringResource(Res.string.verify_email_resend_in, it) }
                ?: stringResource(Res.string.verify_email_resend),
            onClick = onResend,
            modifier = Modifier.fillMaxWidth(),
            variant = GiButtonVariant.Secondary,
            enabled = state.isResendEnabled,
            loading = state.resending
        )
        val resendNote = if (state.showRateLimitNote) {
            stringResource(Res.string.verify_email_rate_limited)
        } else {
            state.resendMessage
        }
        resendNote?.let { message ->
            GiText(
                text = message,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = GiTextStyle.Caption,
                color = GiTheme.colors.muted
            )
        }
    }
}

@Composable
internal fun AccountBlockBanner(
    block: AccountBlock,
    modifier: Modifier = Modifier,
    onResetPassword: (() -> Unit)? = null
) {
    val title = when (block) {
        is AccountBlock.Lockout -> block.message ?: stringResource(Res.string.login_error_too_many_attempts)
        is AccountBlock.Disabled -> block.message ?: stringResource(Res.string.login_error_account_disabled)
    }
    val resetPasswordText = stringResource(Res.string.login_reset_password)
    GiBanner(
        title = title,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Assertive },
        icon = GiIcons.warningCircle,
        tone = GiBannerTone.Error,
        action = if (block is AccountBlock.Lockout && onResetPassword != null) {
            { GiButton(text = resetPasswordText, onClick = onResetPassword, size = GiButtonSize.Small) }
        } else {
            null
        }
    )
}

@PreviewLightDark
@Preview(name = "200%", fontScale = 2f)
@Composable
private fun VerifyEmailPanelPreview() {
    GPTInvestorTheme {
        Column(verticalArrangement = Arrangement.spacedBy(GiSpace.x4)) {
            VerifyEmailPanel(
                state = VerifyEmailUiState(
                    email = "diogo@example.com",
                    canOpenEmailApp = true,
                    resendSecondsLeft = 599,
                    resendMessage = "We sent a new link. Check your inbox."
                ),
                onOpenEmailApp = {},
                onResend = {}
            )
            AccountBlockBanner(block = AccountBlock.Lockout(message = null), onResetPassword = {})
            AccountBlockBanner(block = AccountBlock.Disabled(message = null))
        }
    }
}
