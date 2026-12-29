package com.thejawnpaul.gptinvestor.features.practice.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import com.thejawnpaul.gptinvestor.theme.GiIconSize
import com.thejawnpaul.gptinvestor.theme.components.GiIcons

private const val PRESSED_ICON_ALPHA = 0.5f

@Composable
fun PracticeShareIcon(contentDescription: String, onClick: () -> Unit, tint: Color, modifier: Modifier = Modifier) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    Icon(
        imageVector = GiIcons.shareNetwork,
        contentDescription = contentDescription,
        modifier = modifier
            .size(GiIconSize.sm)
            .alpha(if (isPressed) PRESSED_ICON_ALPHA else 1f)
            .clickable(interactionSource = interactionSource, indication = null, role = Role.Button, onClick = onClick),
        tint = tint
    )
}
