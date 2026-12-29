package com.thejawnpaul.gptinvestor.features.practice.presentation.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.PracticeShareUi
import com.thejawnpaul.gptinvestor.practice.Res
import com.thejawnpaul.gptinvestor.practice.practice_share
import com.thejawnpaul.gptinvestor.practice.practice_share_error_body
import com.thejawnpaul.gptinvestor.practice.practice_share_error_title
import com.thejawnpaul.gptinvestor.practice.practice_share_preview_description
import com.thejawnpaul.gptinvestor.practice.practice_share_title
import com.thejawnpaul.gptinvestor.theme.GiRadius
import com.thejawnpaul.gptinvestor.theme.GiSpace
import com.thejawnpaul.gptinvestor.theme.Res as GiRes
import com.thejawnpaul.gptinvestor.theme.close
import com.thejawnpaul.gptinvestor.theme.components.GiBottomSheet
import com.thejawnpaul.gptinvestor.theme.components.GiButton
import com.thejawnpaul.gptinvestor.theme.components.GiEmptyState
import com.thejawnpaul.gptinvestor.theme.components.GiIcons
import com.thejawnpaul.gptinvestor.theme.components.GiImage
import com.thejawnpaul.gptinvestor.theme.components.GiSkeleton
import com.thejawnpaul.gptinvestor.theme.try_again
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PracticeShareSheet(
    state: PracticeShareUi,
    onShare: () -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    var leaving by remember { mutableStateOf(false) }
    GiBottomSheet(
        onDismissRequest = onDismiss,
        title = stringResource(Res.string.practice_share_title),
        closeContentDescription = stringResource(GiRes.string.close),
        sheetState = sheetState
    ) {
        Folding(
            target = state,
            contentKey = { it == PracticeShareUi.Failed },
            isSettled = { sheetState.currentValue == SheetValue.Expanded && !sheetState.isAnimationRunning }
        ) { shown ->
            if (shown == PracticeShareUi.Failed) {
                GiEmptyState(
                    icon = GiIcons.warningCircle,
                    title = stringResource(Res.string.practice_share_error_title),
                    body = stringResource(Res.string.practice_share_error_body),
                    actionText = stringResource(GiRes.string.try_again),
                    onAction = onRetry
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(GiSpace.x4)) {
                    GiImage(
                        bytes = (shown as? PracticeShareUi.Ready)?.image,
                        modifier = Modifier.fillMaxWidth().aspectRatio(4f / 5f),
                        contentDescription = stringResource(Res.string.practice_share_preview_description),
                        shape = GiRadius.md
                    ) {
                        GiSkeleton(modifier = Modifier.fillMaxSize(), shape = GiRadius.md)
                    }
                    GiButton(
                        text = stringResource(Res.string.practice_share),
                        onClick = {
                            if (!leaving) {
                                leaving = true
                                scope.launch { sheetState.hide() }.invokeOnCompletion { onShare() }
                            }
                        },
                        leadingIcon = GiIcons.shareNetwork,
                        loading = shown == PracticeShareUi.Loading,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
