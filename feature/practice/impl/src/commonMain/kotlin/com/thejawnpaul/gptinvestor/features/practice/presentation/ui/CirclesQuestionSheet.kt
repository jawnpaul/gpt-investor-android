package com.thejawnpaul.gptinvestor.features.practice.presentation.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.thejawnpaul.gptinvestor.features.practice.domain.model.CirclesOption
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.CirclesSheetUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.TradeNotice
import com.thejawnpaul.gptinvestor.practice.Res
import com.thejawnpaul.gptinvestor.practice.practice_circles_failed
import com.thejawnpaul.gptinvestor.practice.practice_circles_thanks_body
import com.thejawnpaul.gptinvestor.practice.practice_circles_thanks_title
import com.thejawnpaul.gptinvestor.practice.practice_circles_who_title
import com.thejawnpaul.gptinvestor.practice.practice_real_money_done
import com.thejawnpaul.gptinvestor.practice.practice_reason_offline
import com.thejawnpaul.gptinvestor.theme.GiIconSize
import com.thejawnpaul.gptinvestor.theme.GiMotion
import com.thejawnpaul.gptinvestor.theme.GiSpace
import com.thejawnpaul.gptinvestor.theme.GiTheme
import com.thejawnpaul.gptinvestor.theme.Res as GiRes
import com.thejawnpaul.gptinvestor.theme.close
import com.thejawnpaul.gptinvestor.theme.components.GiBanner
import com.thejawnpaul.gptinvestor.theme.components.GiBannerTone
import com.thejawnpaul.gptinvestor.theme.components.GiBottomSheet
import com.thejawnpaul.gptinvestor.theme.components.GiButton
import com.thejawnpaul.gptinvestor.theme.components.GiDivider
import com.thejawnpaul.gptinvestor.theme.components.GiHaptics
import com.thejawnpaul.gptinvestor.theme.components.GiIcons
import com.thejawnpaul.gptinvestor.theme.components.GiListGroup
import com.thejawnpaul.gptinvestor.theme.components.GiSpinner
import com.thejawnpaul.gptinvestor.theme.components.GiText
import com.thejawnpaul.gptinvestor.theme.components.GiTextStyle
import com.thejawnpaul.gptinvestor.theme.rememberGiSharedAxisTransition
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private val RowMinHeight = 48.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CirclesQuestionSheet(
    sheet: CirclesSheetUi,
    onChoose: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    val sharedAxis = rememberGiSharedAxisTransition()
    GiBottomSheet(
        onDismissRequest = onDismiss,
        title = stringResource(
            when (sheet) {
                is CirclesSheetUi.Question -> Res.string.practice_circles_who_title
                CirclesSheetUi.Thanks -> Res.string.practice_circles_thanks_title
            }
        ),
        closeContentDescription = stringResource(GiRes.string.close),
        modifier = modifier,
        sheetState = sheetState
    ) {
        AnimatedContent(
            targetState = sheet,
            contentKey = { it::class },
            transitionSpec = { sharedAxis(true) using SizeTransform(clip = false) { _, _ -> GiMotion.smooth() } },
            label = "circles-question-step"
        ) { shown ->
            when (shown) {
                is CirclesSheetUi.Question -> Question(question = shown, onChoose = onChoose)
                CirclesSheetUi.Thanks -> Thanks(
                    onDone = {
                        scope.launch { sheetState.hide() }.invokeOnCompletion {
                            if (!sheetState.isVisible) onDismiss()
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun Question(question: CirclesSheetUi.Question, onChoose: (String) -> Unit) {
    Column {
        Folding(target = question.notice, contentKey = { it }) { notice ->
            if (notice != TradeNotice.None) {
                val offline = notice == TradeNotice.Offline
                GiBanner(
                    title = stringResource(
                        if (offline) Res.string.practice_reason_offline else Res.string.practice_circles_failed
                    ),
                    icon = if (offline) GiIcons.wifiSlash else GiIcons.warningCircle,
                    tone = if (offline) GiBannerTone.Caution else GiBannerTone.Error,
                    modifier = Modifier
                        .padding(bottom = GiSpace.x4)
                        .semantics { liveRegion = LiveRegionMode.Polite }
                )
            }
        }
        GiListGroup {
            question.options.forEachIndexed { index, option ->
                if (index > 0) GiDivider()
                OptionRow(
                    option = option,
                    enabled = question.savingId == null,
                    saving = question.savingId == option.id,
                    onClick = { onChoose(option.id) }
                )
            }
        }
    }
}

@Composable
private fun OptionRow(option: CirclesOption, enabled: Boolean, saving: Boolean, onClick: () -> Unit) {
    val colors = GiTheme.colors
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    haptics.performHapticFeedback(GiHaptics.Selection)
                    onClick()
                }
            )
            .background(if (isPressed) colors.ink.copy(alpha = GiMotion.PRESSED_ALPHA) else Color.Transparent)
            .heightIn(min = RowMinHeight)
            .padding(horizontal = GiSpace.x4, vertical = GiSpace.x3),
        horizontalArrangement = Arrangement.spacedBy(GiSpace.x3),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GiText(text = option.label, style = GiTextStyle.LabelRegular, modifier = Modifier.weight(1f))
        Box(modifier = Modifier.size(GiIconSize.sm), contentAlignment = Alignment.Center) {
            if (saving) {
                GiSpinner(modifier = Modifier.size(GiIconSize.sm), color = colors.muted)
            } else {
                Icon(
                    imageVector = GiIcons.caretRight,
                    contentDescription = null,
                    modifier = Modifier.size(GiIconSize.sm),
                    tint = colors.muted
                )
            }
        }
    }
}

@Composable
private fun Thanks(onDone: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(GiSpace.x4)) {
        GiText(
            text = stringResource(Res.string.practice_circles_thanks_body),
            style = GiTextStyle.Body,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        )
        GiButton(
            text = stringResource(Res.string.practice_real_money_done),
            onClick = onDone,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
