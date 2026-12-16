package com.thejawnpaul.gptinvestor.features.notification.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import coil3.compose.AsyncImage
import com.thejawnpaul.gptinvestor.features.notification.domain.model.InboxKind
import com.thejawnpaul.gptinvestor.features.notification.domain.model.InboxMessage
import com.thejawnpaul.gptinvestor.features.notification.presentation.state.InboxMessageUiState
import com.thejawnpaul.gptinvestor.features.notification.presentation.viewmodel.InboxMessageEvent
import com.thejawnpaul.gptinvestor.notification.Res
import com.thejawnpaul.gptinvestor.notification.inbox_delete_message
import com.thejawnpaul.gptinvestor.notification.inbox_error_body
import com.thejawnpaul.gptinvestor.notification.inbox_error_title
import com.thejawnpaul.gptinvestor.notification.inbox_from_team
import com.thejawnpaul.gptinvestor.notification.inbox_message_gone_body
import com.thejawnpaul.gptinvestor.notification.inbox_message_gone_title
import com.thejawnpaul.gptinvestor.notification.inbox_open
import com.thejawnpaul.gptinvestor.theme.GiRadius
import com.thejawnpaul.gptinvestor.theme.GiSpace
import com.thejawnpaul.gptinvestor.theme.GiTheme
import com.thejawnpaul.gptinvestor.theme.Res as GiRes
import com.thejawnpaul.gptinvestor.theme.back
import com.thejawnpaul.gptinvestor.theme.components.GiButton
import com.thejawnpaul.gptinvestor.theme.components.GiDivider
import com.thejawnpaul.gptinvestor.theme.components.GiEmptyState
import com.thejawnpaul.gptinvestor.theme.components.GiErrorState
import com.thejawnpaul.gptinvestor.theme.components.GiIconButton
import com.thejawnpaul.gptinvestor.theme.components.GiIcons
import com.thejawnpaul.gptinvestor.theme.components.GiSpinner
import com.thejawnpaul.gptinvestor.theme.components.GiText
import com.thejawnpaul.gptinvestor.theme.components.GiTextStyle
import com.thejawnpaul.gptinvestor.theme.components.GiTopBar
import com.thejawnpaul.gptinvestor.theme.notifications
import com.thejawnpaul.gptinvestor.theme.try_again
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun InboxMessageScreen(
    state: InboxMessageUiState,
    onEvent: (InboxMessageEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val message = state.message
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(GiTheme.colors.bg)
    ) {
        GiTopBar(
            title = null,
            onBack = { onEvent(InboxMessageEvent.GoBack) },
            backContentDescription = stringResource(GiRes.string.back),
            actions = {
                if (message != null) {
                    GiIconButton(
                        icon = GiIcons.trash,
                        contentDescription = stringResource(Res.string.inbox_delete_message),
                        onClick = { onEvent(InboxMessageEvent.Delete) }
                    )
                }
            }
        )
        when {
            message != null -> MessageBody(message = message, onEvent = onEvent, modifier = Modifier.weight(1f))
            state.isLoading -> Column(
                modifier = Modifier.fillMaxWidth().padding(top = GiSpace.x10),
                horizontalAlignment = Alignment.CenterHorizontally
            ) { GiSpinner() }
            state.hasError -> GiErrorState(
                title = stringResource(Res.string.inbox_error_title),
                body = stringResource(Res.string.inbox_error_body),
                actionText = stringResource(GiRes.string.try_again),
                onAction = { onEvent(InboxMessageEvent.Retry) },
                modifier = Modifier.padding(top = GiSpace.x10)
            )
            else -> GiEmptyState(
                icon = GiIcons.bellSlash,
                title = stringResource(Res.string.inbox_message_gone_title),
                body = stringResource(Res.string.inbox_message_gone_body),
                actionText = stringResource(GiRes.string.notifications),
                onAction = { onEvent(InboxMessageEvent.GoBack) },
                modifier = Modifier.padding(start = GiSpace.gutter, end = GiSpace.gutter, top = GiSpace.x10)
            )
        }
    }
}

@Composable
private fun MessageBody(message: InboxMessage, onEvent: (InboxMessageEvent) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = GiSpace.gutter, end = GiSpace.gutter, top = GiSpace.x2, bottom = GiSpace.x6),
            verticalArrangement = Arrangement.spacedBy(GiSpace.x4)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(GiSpace.x2),
                verticalAlignment = Alignment.CenterVertically
            ) {
                InboxKindChip(message)
                inboxTimeLabel(message)?.let { GiText(text = it, style = GiTextStyle.Meta) }
            }
            GiText(
                text = message.title,
                style = GiTextStyle.PageTitle,
                modifier = Modifier.semantics { heading() }
            )
            message.imageUrl?.let { url ->
                AsyncImage(
                    model = url,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(2f)
                        .clip(GiRadius.md)
                        .background(GiTheme.colors.tile),
                    contentScale = ContentScale.Crop
                )
            }
            GiText(text = message.body, style = GiTextStyle.Body, color = GiTheme.colors.body)
        }
        val showFooterNote = message.kind != InboxKind.Alert
        if (message.deepLink != null || showFooterNote) {
            GiDivider()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = GiSpace.gutter, vertical = GiSpace.x4),
                verticalArrangement = Arrangement.spacedBy(GiSpace.x3)
            ) {
                if (message.deepLink != null) {
                    GiButton(
                        text = message.actionLabel ?: stringResource(Res.string.inbox_open),
                        onClick = { onEvent(InboxMessageEvent.FollowLink) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (showFooterNote) {
                    GiText(
                        text = stringResource(Res.string.inbox_from_team),
                        style = GiTextStyle.Caption,
                        color = GiTheme.colors.muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
