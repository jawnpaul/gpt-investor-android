package com.thejawnpaul.gptinvestor.features.guest.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.thejawnpaul.gptinvestor.core.session.GuestSessionReason
import com.thejawnpaul.gptinvestor.guest.Res
import com.thejawnpaul.gptinvestor.guest.guest_session_expired_body_expired
import com.thejawnpaul.gptinvestor.guest.guest_session_expired_body_limit
import com.thejawnpaul.gptinvestor.guest.guest_session_expired_body_questions
import com.thejawnpaul.gptinvestor.guest.guest_session_expired_have_account
import com.thejawnpaul.gptinvestor.guest.guest_session_expired_sign_up
import com.thejawnpaul.gptinvestor.guest.guest_session_expired_title_expired
import com.thejawnpaul.gptinvestor.guest.guest_session_expired_title_limit
import com.thejawnpaul.gptinvestor.guest.guest_session_expired_title_questions
import com.thejawnpaul.gptinvestor.guest.locked_action_body
import com.thejawnpaul.gptinvestor.guest.locked_action_title
import com.thejawnpaul.gptinvestor.theme.GiSpace
import com.thejawnpaul.gptinvestor.theme.Res as GiRes
import com.thejawnpaul.gptinvestor.theme.close
import com.thejawnpaul.gptinvestor.theme.components.GiBottomSheet
import com.thejawnpaul.gptinvestor.theme.components.GiButton
import com.thejawnpaul.gptinvestor.theme.components.GiButtonVariant
import com.thejawnpaul.gptinvestor.theme.login
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun GuestSessionExpiredSheet(
    reason: GuestSessionReason,
    onDismiss: () -> Unit,
    onSignUp: () -> Unit,
    onLogin: () -> Unit,
    modifier: Modifier = Modifier
) {
    GuestSignUpSheet(
        title = stringResource(
            when (reason) {
                GuestSessionReason.Expired -> Res.string.guest_session_expired_title_expired
                GuestSessionReason.Limit -> Res.string.guest_session_expired_title_limit
                GuestSessionReason.QuestionLimit -> Res.string.guest_session_expired_title_questions
            }
        ),
        subtitle = stringResource(
            when (reason) {
                GuestSessionReason.Expired -> Res.string.guest_session_expired_body_expired
                GuestSessionReason.Limit -> Res.string.guest_session_expired_body_limit
                GuestSessionReason.QuestionLimit -> Res.string.guest_session_expired_body_questions
            }
        ),
        loginText = stringResource(
            if (reason == GuestSessionReason.QuestionLimit) {
                GiRes.string.login
            } else {
                Res.string.guest_session_expired_have_account
            }
        ),
        onDismiss = onDismiss,
        onSignUp = onSignUp,
        onLogin = onLogin,
        modifier = modifier
    )
}

@Composable
internal fun GuestLockedActionSheet(
    onDismiss: () -> Unit,
    onSignUp: () -> Unit,
    onLogin: () -> Unit,
    modifier: Modifier = Modifier
) {
    GuestSignUpSheet(
        title = stringResource(Res.string.locked_action_title),
        subtitle = stringResource(Res.string.locked_action_body),
        loginText = stringResource(Res.string.guest_session_expired_have_account),
        onDismiss = onDismiss,
        onSignUp = onSignUp,
        onLogin = onLogin,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GuestSignUpSheet(
    title: String,
    subtitle: String,
    loginText: String,
    onDismiss: () -> Unit,
    onSignUp: () -> Unit,
    onLogin: () -> Unit,
    modifier: Modifier = Modifier
) {
    GiBottomSheet(
        onDismissRequest = onDismiss,
        title = title,
        subtitle = subtitle,
        closeContentDescription = stringResource(GiRes.string.close),
        modifier = modifier
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(GiSpace.x3)) {
            GiButton(
                text = stringResource(Res.string.guest_session_expired_sign_up),
                onClick = onSignUp,
                modifier = Modifier.fillMaxWidth()
            )
            GiButton(
                text = loginText,
                onClick = onLogin,
                modifier = Modifier.fillMaxWidth(),
                variant = GiButtonVariant.Secondary
            )
        }
    }
}
