package com.thejawnpaul.gptinvestor.features.notification.presentation.ui

import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.thejawnpaul.gptinvestor.features.notification.domain.model.InboxMessage
import com.thejawnpaul.gptinvestor.features.notification.presentation.state.InboxUiState
import com.thejawnpaul.gptinvestor.features.notification.presentation.viewmodel.InboxEvent
import com.thejawnpaul.gptinvestor.notification.Res
import com.thejawnpaul.gptinvestor.notification.delete
import com.thejawnpaul.gptinvestor.notification.inbox_empty_body
import com.thejawnpaul.gptinvestor.notification.inbox_empty_title
import com.thejawnpaul.gptinvestor.notification.inbox_error_body
import com.thejawnpaul.gptinvestor.notification.inbox_error_title
import com.thejawnpaul.gptinvestor.notification.inbox_group_earlier
import com.thejawnpaul.gptinvestor.notification.inbox_group_new
import com.thejawnpaul.gptinvestor.notification.inbox_mark_all_read
import com.thejawnpaul.gptinvestor.notification.inbox_unread
import com.thejawnpaul.gptinvestor.notification.inbox_unread_count
import com.thejawnpaul.gptinvestor.theme.GiEasing
import com.thejawnpaul.gptinvestor.theme.GiMotion
import com.thejawnpaul.gptinvestor.theme.GiRadius
import com.thejawnpaul.gptinvestor.theme.GiSpace
import com.thejawnpaul.gptinvestor.theme.GiTheme
import com.thejawnpaul.gptinvestor.theme.Res as GiRes
import com.thejawnpaul.gptinvestor.theme.back
import com.thejawnpaul.gptinvestor.theme.components.GiButton
import com.thejawnpaul.gptinvestor.theme.components.GiButtonSize
import com.thejawnpaul.gptinvestor.theme.components.GiButtonVariant
import com.thejawnpaul.gptinvestor.theme.components.GiDivider
import com.thejawnpaul.gptinvestor.theme.components.GiEmptyState
import com.thejawnpaul.gptinvestor.theme.components.GiErrorState
import com.thejawnpaul.gptinvestor.theme.components.GiIcons
import com.thejawnpaul.gptinvestor.theme.components.GiListGroup
import com.thejawnpaul.gptinvestor.theme.components.GiSkeleton
import com.thejawnpaul.gptinvestor.theme.components.GiSpinner
import com.thejawnpaul.gptinvestor.theme.components.GiText
import com.thejawnpaul.gptinvestor.theme.components.GiTextStyle
import com.thejawnpaul.gptinvestor.theme.components.GiToastHost
import com.thejawnpaul.gptinvestor.theme.components.GiToastState
import com.thejawnpaul.gptinvestor.theme.components.GiTopBar
import com.thejawnpaul.gptinvestor.theme.components.giLazyListGroup
import com.thejawnpaul.gptinvestor.theme.isReducedMotionEnabled
import com.thejawnpaul.gptinvestor.theme.notifications
import com.thejawnpaul.gptinvestor.theme.try_again
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val NEW_CONTENT_TYPE = "inbox_new"
private const val EARLIER_CONTENT_TYPE = "inbox_earlier"

@Composable
internal fun InboxScreen(
    state: InboxUiState,
    onEvent: (InboxEvent) -> Unit,
    toastState: GiToastState,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(GiTheme.colors.bg)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            val unreadLabel = pluralStringResource(Res.plurals.inbox_unread_count, state.unreadCount, state.unreadCount)
            GiTopBar(
                title = null,
                center = {
                    GiText(
                        text = stringResource(GiRes.string.notifications),
                        style = GiTextStyle.SectionTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() }
                    )
                    if (state.unreadCount > 0) {
                        Spacer(modifier = Modifier.width(GiSpace.x2))
                        UnreadCountBadge(
                            count = state.unreadCount,
                            modifier = Modifier.clearAndSetSemantics { contentDescription = unreadLabel }
                        )
                    }
                },
                onBack = { onEvent(InboxEvent.GoBack) },
                backContentDescription = stringResource(GiRes.string.back),
                actions = {
                    if (state.canMarkAllRead) {
                        GiButton(
                            text = stringResource(Res.string.inbox_mark_all_read),
                            onClick = { onEvent(InboxEvent.MarkAllRead) },
                            size = GiButtonSize.Small,
                            variant = GiButtonVariant.Text,
                            leadingIcon = GiIcons.checks
                        )
                    }
                }
            )
            when {
                state.isLoading -> InboxSkeleton()
                state.hasError -> GiErrorState(
                    title = stringResource(Res.string.inbox_error_title),
                    body = stringResource(Res.string.inbox_error_body),
                    actionText = stringResource(GiRes.string.try_again),
                    onAction = { onEvent(InboxEvent.Retry) },
                    modifier = Modifier.padding(top = GiSpace.x10)
                )
                state.isEmpty -> GiEmptyState(
                    icon = GiIcons.bellSlash,
                    title = stringResource(Res.string.inbox_empty_title),
                    body = stringResource(Res.string.inbox_empty_body),
                    modifier = Modifier.padding(start = GiSpace.gutter, end = GiSpace.gutter, top = GiSpace.x10)
                )
                else -> InboxList(state = state, onEvent = onEvent)
            }
        }
        GiToastHost(
            state = toastState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = GiSpace.gutter, vertical = GiSpace.x4)
        )
    }
}

@Composable
private fun InboxList(state: InboxUiState, onEvent: (InboxEvent) -> Unit) {
    val listState = rememberLazyListState()
    val colors = GiTheme.colors
    val navigationBars = WindowInsets.navigationBars.asPaddingValues()
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .giLazyListGroup(state = listState, contentType = NEW_CONTENT_TYPE, inset = GiSpace.gutter, colors = colors)
            .giLazyListGroup(
                state = listState,
                contentType = EARLIER_CONTENT_TYPE,
                inset = GiSpace.gutter,
                colors = colors
            ),
        state = listState,
        contentPadding = PaddingValues(
            top = GiSpace.x2,
            bottom = GiSpace.x10 + navigationBars.calculateBottomPadding()
        )
    ) {
        inboxGroup(
            label = Res.string.inbox_group_new,
            messages = state.newMessages,
            contentType = NEW_CONTENT_TYPE,
            onEvent = onEvent,
            topPadding = 0.dp
        )
        inboxGroup(
            label = Res.string.inbox_group_earlier,
            messages = state.earlierMessages,
            contentType = EARLIER_CONTENT_TYPE,
            onEvent = onEvent,
            topPadding = if (state.newMessages.isEmpty()) 0.dp else GiSpace.sectionGap
        )
        if (state.hasMore) {
            item(key = "load_more", contentType = "load_more") {
                val currentOnEvent by rememberUpdatedState(onEvent)
                LaunchedEffect(state.loadMoreKey) {
                    currentOnEvent(InboxEvent.LoadMore)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = GiSpace.x4),
                    contentAlignment = Alignment.Center
                ) { GiSpinner() }
            }
        }
    }
}

private fun LazyListScope.inboxGroup(
    label: StringResource,
    messages: List<InboxMessage>,
    contentType: String,
    onEvent: (InboxEvent) -> Unit,
    topPadding: Dp
) {
    if (messages.isEmpty()) return
    item(key = "${contentType}_label", contentType = "label") {
        GiText(
            text = stringResource(label),
            style = GiTextStyle.Meta,
            modifier = Modifier
                .padding(start = GiSpace.gutter + GiSpace.x1, end = GiSpace.gutter, top = topPadding)
                .padding(bottom = GiSpace.x2)
                .semantics { heading() }
        )
    }
    items(messages, key = { it.id }, contentType = { contentType }) { message ->
        SwipeToDeleteRow(
            message = message,
            onEvent = onEvent,
            modifier = Modifier
                .animateItem(
                    fadeInSpec = if (isReducedMotionEnabled()) {
                        null
                    } else {
                        tween(GiMotion.BASE, easing = GiEasing.emphasised)
                    },
                    placementSpec = null,
                    fadeOutSpec = null
                )
                .padding(horizontal = GiSpace.gutter)
        )
    }
}

@Composable
private fun SwipeToDeleteRow(message: InboxMessage, onEvent: (InboxEvent) -> Unit, modifier: Modifier = Modifier) {
    val dismissState = rememberSwipeToDismissBoxState()
    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        enableDismissFromStartToEnd = false,
        onDismiss = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) onEvent(InboxEvent.Delete(message))
        },
        backgroundContent = {
            if (dismissState.dismissDirection != SwipeToDismissBoxValue.EndToStart) return@SwipeToDismissBox
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(GiTheme.colors.error)
                    .padding(horizontal = GiSpace.x6),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = GiIcons.trash,
                        contentDescription = null,
                        tint = GiTheme.colors.onError,
                        modifier = Modifier.size(20.dp)
                    )
                    GiText(
                        text = stringResource(Res.string.delete),
                        style = GiTextStyle.Caption,
                        color = GiTheme.colors.onError,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    ) {
        InboxRow(message = message, onEvent = onEvent)
    }
}

@Composable
private fun InboxRow(message: InboxMessage, onEvent: (InboxEvent) -> Unit) {
    val colors = GiTheme.colors
    val time = inboxTimeLabel(message)
    val unreadLabel = stringResource(Res.string.inbox_unread)
    val deleteLabel = stringResource(Res.string.delete)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val description = listOfNotNull(
        unreadLabel.takeIf { !message.isRead },
        message.title,
        message.body,
        time
    ).joinToString(". ")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.raised)
            .background(if (isPressed) colors.ink.copy(alpha = GiMotion.PRESSED_ALPHA) else Color.Transparent)
            .clickable(interactionSource = interactionSource, indication = null) {
                onEvent(InboxEvent.OpenMessage(message))
            }
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                customActions = listOf(
                    CustomAccessibilityAction(deleteLabel) {
                        onEvent(InboxEvent.Delete(message))
                        true
                    }
                )
            }
            .padding(horizontal = GiSpace.x4, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(GiSpace.x3)
    ) {
        InboxKindTile(message)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(GiSpace.x0_5)) {
            GiText(
                text = message.title,
                style = GiTextStyle.Label,
                fontWeight = if (message.isRead) FontWeight.Medium else FontWeight.SemiBold
            )
            GiText(
                text = message.body,
                style = GiTextStyle.BodySmall,
                color = if (message.isRead) colors.muted else colors.body,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(GiSpace.x2),
            modifier = Modifier.padding(top = 3.dp)
        ) {
            if (time != null) GiText(text = time, style = GiTextStyle.Caption, color = colors.muted)
            if (!message.isRead) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(colors.violet, CircleShape)
                )
            }
        }
    }
}

@Composable
private fun InboxSkeleton() {
    Column(
        modifier = Modifier.padding(horizontal = GiSpace.gutter, vertical = GiSpace.x2),
        verticalArrangement = Arrangement.spacedBy(GiSpace.x3)
    ) {
        GiSkeleton(modifier = Modifier.size(width = 48.dp, height = 16.dp))
        GiListGroup {
            repeat(4) { index ->
                if (index > 0) GiDivider()
                Row(
                    modifier = Modifier.padding(horizontal = GiSpace.x4, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(GiSpace.x3)
                ) {
                    GiSkeleton(modifier = Modifier.size(40.dp), shape = GiRadius.sm)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(GiSpace.x2)) {
                        GiSkeleton(modifier = Modifier.fillMaxWidth(0.6f).height(16.dp))
                        GiSkeleton(modifier = Modifier.fillMaxWidth().height(14.dp))
                    }
                    Spacer(modifier = Modifier.size(24.dp))
                }
            }
        }
    }
}
