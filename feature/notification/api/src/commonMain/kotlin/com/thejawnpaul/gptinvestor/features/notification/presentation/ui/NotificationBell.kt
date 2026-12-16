package com.thejawnpaul.gptinvestor.features.notification.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thejawnpaul.gptinvestor.notification.api.Res
import com.thejawnpaul.gptinvestor.notification.api.notifications_unread_badge
import com.thejawnpaul.gptinvestor.theme.GiRadius
import com.thejawnpaul.gptinvestor.theme.GiTheme
import com.thejawnpaul.gptinvestor.theme.Res as GiRes
import com.thejawnpaul.gptinvestor.theme.components.GiIconButton
import com.thejawnpaul.gptinvestor.theme.components.GiIcons
import com.thejawnpaul.gptinvestor.theme.components.GiText
import com.thejawnpaul.gptinvestor.theme.components.GiTextStyle
import com.thejawnpaul.gptinvestor.theme.notifications
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun NotificationBell(unreadCount: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = GiTheme.colors
    Box(modifier = modifier) {
        GiIconButton(
            icon = GiIcons.bell,
            contentDescription = if (unreadCount > 0) {
                pluralStringResource(Res.plurals.notifications_unread_badge, unreadCount, unreadCount)
            } else {
                stringResource(GiRes.string.notifications)
            },
            onClick = onClick
        )
        if (unreadCount > 0) {
            UnreadCountBadge(
                count = unreadCount,
                ringColor = colors.bg,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 4.dp, y = (-4).dp)
                    .clearAndSetSemantics { }
            )
        }
    }
}

@Composable
fun UnreadCountBadge(count: Int, modifier: Modifier = Modifier, ringColor: Color? = null) {
    val colors = GiTheme.colors
    Box(
        modifier = modifier
            .sizeIn(minWidth = 20.dp, minHeight = 20.dp)
            .then(if (ringColor != null) Modifier.border(2.dp, ringColor, GiRadius.full) else Modifier)
            .background(colors.violet, GiRadius.full)
            .padding(horizontal = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        GiText(
            text = if (count > 9) "9+" else count.toString(),
            style = GiTextStyle.Caption,
            color = colors.onViolet,
            fontWeight = FontWeight.SemiBold
        )
    }
}
