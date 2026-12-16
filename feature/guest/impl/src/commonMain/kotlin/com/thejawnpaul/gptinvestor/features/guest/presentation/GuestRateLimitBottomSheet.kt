package com.thejawnpaul.gptinvestor.features.guest.presentation

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.thejawnpaul.gptinvestor.guest.Res
import com.thejawnpaul.gptinvestor.guest.guest_limit_reached_description
import com.thejawnpaul.gptinvestor.guest.guest_limit_reached_title
import com.thejawnpaul.gptinvestor.theme.Res as GiRes
import com.thejawnpaul.gptinvestor.theme.close
import com.thejawnpaul.gptinvestor.theme.components.GiBottomSheet
import com.thejawnpaul.gptinvestor.theme.components.GiButton
import com.thejawnpaul.gptinvestor.theme.sign_up
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GuestRateLimitBottomSheet(onDismiss: () -> Unit, onSignIn: () -> Unit, modifier: Modifier = Modifier) {
    GiBottomSheet(
        onDismissRequest = onDismiss,
        title = stringResource(Res.string.guest_limit_reached_title),
        closeContentDescription = stringResource(GiRes.string.close),
        modifier = modifier,
        subtitle = stringResource(Res.string.guest_limit_reached_description)
    ) {
        GiButton(
            text = stringResource(GiRes.string.sign_up),
            onClick = onSignIn,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
