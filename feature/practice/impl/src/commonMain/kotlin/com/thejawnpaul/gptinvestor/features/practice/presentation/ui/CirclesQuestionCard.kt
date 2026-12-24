package com.thejawnpaul.gptinvestor.features.practice.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.thejawnpaul.gptinvestor.practice.Res
import com.thejawnpaul.gptinvestor.practice.practice_circles_card_body
import com.thejawnpaul.gptinvestor.practice.practice_circles_card_title
import com.thejawnpaul.gptinvestor.theme.GiIconSize
import com.thejawnpaul.gptinvestor.theme.GiMotion
import com.thejawnpaul.gptinvestor.theme.GiRadius
import com.thejawnpaul.gptinvestor.theme.GiSpace
import com.thejawnpaul.gptinvestor.theme.GiTheme
import com.thejawnpaul.gptinvestor.theme.components.GiIcons
import com.thejawnpaul.gptinvestor.theme.components.GiText
import com.thejawnpaul.gptinvestor.theme.components.GiTextStyle
import org.jetbrains.compose.resources.stringResource

private val CardVerticalPadding = 14.dp

@Composable
internal fun CirclesQuestionCard(onShow: () -> Unit, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = GiTheme.colors
    val currentOnShow by rememberUpdatedState(onShow)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    LaunchedEffect(Unit) { currentOnShow() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(GiRadius.md)
            .background(colors.violetSoft)
            .clickable(interactionSource = interactionSource, indication = null, role = Role.Button, onClick = onClick)
            .background(if (isPressed) colors.ink.copy(alpha = GiMotion.PRESSED_ALPHA) else Color.Transparent)
            .padding(horizontal = GiSpace.x4, vertical = CardVerticalPadding),
        horizontalArrangement = Arrangement.spacedBy(GiSpace.x3),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(GiIconSize.xl).clip(GiRadius.sm).background(colors.raised),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = GiIcons.users,
                contentDescription = null,
                modifier = Modifier.size(GiIconSize.md),
                tint = colors.violet
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            GiText(text = stringResource(Res.string.practice_circles_card_title), style = GiTextStyle.Label)
            GiText(
                text = stringResource(Res.string.practice_circles_card_body),
                style = GiTextStyle.Meta,
                color = colors.body
            )
        }
        Icon(
            imageVector = GiIcons.caretRight,
            contentDescription = null,
            modifier = Modifier.size(GiIconSize.sm),
            tint = colors.ink
        )
    }
}
