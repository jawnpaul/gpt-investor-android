package com.thejawnpaul.gptinvestor.features.notification.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thejawnpaul.gptinvestor.features.notification.domain.model.InboxKind
import com.thejawnpaul.gptinvestor.features.notification.domain.model.InboxMessage
import com.thejawnpaul.gptinvestor.features.notification.presentation.model.InboxTime
import com.thejawnpaul.gptinvestor.features.notification.presentation.model.inboxTimeOf
import com.thejawnpaul.gptinvestor.notification.Res
import com.thejawnpaul.gptinvestor.notification.inbox_kind_alert
import com.thejawnpaul.gptinvestor.notification.inbox_kind_message
import com.thejawnpaul.gptinvestor.notification.inbox_kind_update
import com.thejawnpaul.gptinvestor.notification.inbox_months
import com.thejawnpaul.gptinvestor.notification.inbox_time_date
import com.thejawnpaul.gptinvestor.notification.inbox_time_hours
import com.thejawnpaul.gptinvestor.notification.inbox_time_minutes
import com.thejawnpaul.gptinvestor.notification.inbox_time_now
import com.thejawnpaul.gptinvestor.notification.inbox_time_yesterday
import com.thejawnpaul.gptinvestor.notification.inbox_weekdays
import com.thejawnpaul.gptinvestor.theme.GiRadius
import com.thejawnpaul.gptinvestor.theme.GiSpace
import com.thejawnpaul.gptinvestor.theme.GiTheme
import com.thejawnpaul.gptinvestor.theme.components.GiIconTile
import com.thejawnpaul.gptinvestor.theme.components.GiIconTileTone
import com.thejawnpaul.gptinvestor.theme.components.GiIcons
import com.thejawnpaul.gptinvestor.theme.components.GiText
import com.thejawnpaul.gptinvestor.theme.components.GiTextStyle
import kotlin.time.Clock
import kotlinx.datetime.TimeZone
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

private data class InboxKindStyle(
    val icon: ImageVector,
    val tone: GiIconTileTone,
    val background: Color,
    val content: Color
)

@Composable
private fun inboxKindStyle(message: InboxMessage): InboxKindStyle {
    val colors = GiTheme.colors
    return when (message.kind) {
        InboxKind.Update -> InboxKindStyle(GiIcons.megaphone, GiIconTileTone.Violet, colors.violetSoft, colors.violet)
        InboxKind.Alert -> if (message.isDown) {
            InboxKindStyle(GiIcons.trendDown, GiIconTileTone.Loss, colors.lossSoft, colors.loss)
        } else {
            InboxKindStyle(GiIcons.trendUp, GiIconTileTone.Gain, colors.gainSoft, colors.gain)
        }
        InboxKind.Message -> InboxKindStyle(GiIcons.mark, GiIconTileTone.Neutral, colors.tile, colors.ink)
    }
}

@Composable
internal fun InboxKindTile(message: InboxMessage, modifier: Modifier = Modifier) {
    val style = inboxKindStyle(message)
    GiIconTile(icon = style.icon, modifier = modifier, tone = style.tone)
}

@Composable
internal fun InboxKindChip(message: InboxMessage, modifier: Modifier = Modifier) {
    val style = inboxKindStyle(message)
    Row(
        modifier = modifier
            .height(24.dp)
            .clip(GiRadius.xs)
            .background(style.background)
            .padding(horizontal = GiSpace.x2),
        horizontalArrangement = Arrangement.spacedBy(GiSpace.x1),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = style.icon, contentDescription = null, tint = style.content, modifier = Modifier.size(14.dp))
        GiText(
            text = stringResource(
                when (message.kind) {
                    InboxKind.Update -> Res.string.inbox_kind_update
                    InboxKind.Alert -> Res.string.inbox_kind_alert
                    InboxKind.Message -> Res.string.inbox_kind_message
                }
            ),
            style = GiTextStyle.Tag,
            color = style.content,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
internal fun inboxTimeLabel(message: InboxMessage): String? {
    val time = remember(message.createdAt) {
        inboxTimeOf(message.createdAt, Clock.System.now(), TimeZone.currentSystemDefault())
    }
    return when (time) {
        null -> null
        InboxTime.Now -> stringResource(Res.string.inbox_time_now)
        is InboxTime.Minutes -> stringResource(Res.string.inbox_time_minutes, time.value)
        is InboxTime.Hours -> stringResource(Res.string.inbox_time_hours, time.value)
        InboxTime.Yesterday -> stringResource(Res.string.inbox_time_yesterday)
        is InboxTime.Weekday -> stringArrayResource(Res.array.inbox_weekdays)[time.day.ordinal]
        is InboxTime.Date -> stringResource(
            Res.string.inbox_time_date,
            time.day,
            stringArrayResource(Res.array.inbox_months)[time.month.ordinal]
        )
    }
}
