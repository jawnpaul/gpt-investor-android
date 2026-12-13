package com.thejawnpaul.gptinvestor.theme.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.thejawnpaul.gptinvestor.theme.GPTInvestorTheme
import com.thejawnpaul.gptinvestor.theme.GiTheme
import com.thejawnpaul.gptinvestor.theme.Res
import com.thejawnpaul.gptinvestor.theme.sign_in_action
import com.thejawnpaul.gptinvestor.theme.sign_in_to_save_stocks
import com.thejawnpaul.gptinvestor.theme.you_re_browsing_as_a_guest
import org.jetbrains.compose.resources.stringResource

@Composable
fun GiSignInBanner(onClick: () -> Unit, modifier: Modifier = Modifier) {
    GiBanner(
        title = stringResource(Res.string.you_re_browsing_as_a_guest),
        modifier = modifier,
        subtitle = stringResource(Res.string.sign_in_to_save_stocks),
        leading = {
            GiIconTile(
                icon = GiIcons.mark,
                size = GiIconTileSize.Medium,
                tone = GiIconTileTone.Raised,
                iconTint = GiTheme.colors.violet
            )
        },
        tone = GiBannerTone.Violet,
        subtitleStyle = GiTextStyle.Meta,
        subtitleColor = GiTheme.colors.body
    ) {
        GiButton(
            text = stringResource(Res.string.sign_in_action),
            onClick = onClick,
            size = GiButtonSize.Small,
            variant = GiButtonVariant.Secondary
        )
    }
}

@PreviewLightDark
@Preview(name = "200%", fontScale = 2f)
@Composable
private fun GiSignInBannerPreview() {
    GPTInvestorTheme {
        GiSignInBanner(onClick = {})
    }
}
