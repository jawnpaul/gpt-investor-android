package com.thejawnpaul.gptinvestor.features.practice.presentation.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.thejawnpaul.gptinvestor.features.practice.domain.model.CheckInAnswer
import com.thejawnpaul.gptinvestor.features.practice.presentation.formatMoney
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.CheckInPerformanceUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.CheckInStep
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.PracticeCheckInUiState
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.TradeNotice
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.PracticeCheckInEvent
import com.thejawnpaul.gptinvestor.practice.Res
import com.thejawnpaul.gptinvestor.practice.practice_check_in_ask
import com.thejawnpaul.gptinvestor.practice.practice_check_in_bought
import com.thejawnpaul.gptinvestor.practice.practice_check_in_changed
import com.thejawnpaul.gptinvestor.practice.practice_check_in_down_note
import com.thejawnpaul.gptinvestor.practice.practice_check_in_error_title
import com.thejawnpaul.gptinvestor.practice.practice_check_in_footer
import com.thejawnpaul.gptinvestor.practice.practice_check_in_loading
import com.thejawnpaul.gptinvestor.practice.practice_check_in_new_reason_body
import com.thejawnpaul.gptinvestor.practice.practice_check_in_new_reason_title
import com.thejawnpaul.gptinvestor.practice.practice_check_in_not_sure
import com.thejawnpaul.gptinvestor.practice.practice_check_in_question
import com.thejawnpaul.gptinvestor.practice.practice_check_in_reason_still_true
import com.thejawnpaul.gptinvestor.practice.practice_check_in_same_month
import com.thejawnpaul.gptinvestor.practice.practice_check_in_save
import com.thejawnpaul.gptinvestor.practice.practice_check_in_see_company
import com.thejawnpaul.gptinvestor.practice.practice_check_in_shares
import com.thejawnpaul.gptinvestor.practice.practice_check_in_still_true
import com.thejawnpaul.gptinvestor.practice.practice_check_in_thanks_body
import com.thejawnpaul.gptinvestor.practice.practice_check_in_thanks_title
import com.thejawnpaul.gptinvestor.practice.practice_check_in_title
import com.thejawnpaul.gptinvestor.practice.practice_check_in_why_body
import com.thejawnpaul.gptinvestor.practice.practice_check_in_why_title
import com.thejawnpaul.gptinvestor.practice.practice_check_in_worth
import com.thejawnpaul.gptinvestor.practice.practice_check_in_your_reason
import com.thejawnpaul.gptinvestor.practice.practice_check_in_your_reason_then
import com.thejawnpaul.gptinvestor.practice.practice_circles_failed
import com.thejawnpaul.gptinvestor.practice.practice_held_return_in_dollars
import com.thejawnpaul.gptinvestor.practice.practice_portfolio_error_body
import com.thejawnpaul.gptinvestor.practice.practice_real_money_done
import com.thejawnpaul.gptinvestor.practice.practice_reason_failed
import com.thejawnpaul.gptinvestor.practice.practice_reason_offline
import com.thejawnpaul.gptinvestor.theme.GiEasing
import com.thejawnpaul.gptinvestor.theme.GiMotion
import com.thejawnpaul.gptinvestor.theme.GiRadius
import com.thejawnpaul.gptinvestor.theme.GiSpace
import com.thejawnpaul.gptinvestor.theme.GiTheme
import com.thejawnpaul.gptinvestor.theme.Res as GiRes
import com.thejawnpaul.gptinvestor.theme.back
import com.thejawnpaul.gptinvestor.theme.components.GiBanner
import com.thejawnpaul.gptinvestor.theme.components.GiBannerTone
import com.thejawnpaul.gptinvestor.theme.components.GiButton
import com.thejawnpaul.gptinvestor.theme.components.GiButtonSize
import com.thejawnpaul.gptinvestor.theme.components.GiButtonVariant
import com.thejawnpaul.gptinvestor.theme.components.GiChip
import com.thejawnpaul.gptinvestor.theme.components.GiChipSize
import com.thejawnpaul.gptinvestor.theme.components.GiDeltaPill
import com.thejawnpaul.gptinvestor.theme.components.GiDivider
import com.thejawnpaul.gptinvestor.theme.components.GiErrorState
import com.thejawnpaul.gptinvestor.theme.components.GiIcons
import com.thejawnpaul.gptinvestor.theme.components.GiListGroup
import com.thejawnpaul.gptinvestor.theme.components.GiSkeleton
import com.thejawnpaul.gptinvestor.theme.components.GiText
import com.thejawnpaul.gptinvestor.theme.components.GiTextStyle
import com.thejawnpaul.gptinvestor.theme.components.GiTopBar
import com.thejawnpaul.gptinvestor.theme.components.GiTopBarTitleStyle
import com.thejawnpaul.gptinvestor.theme.isReducedMotionEnabled
import com.thejawnpaul.gptinvestor.theme.try_again
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val CardLineGap = 2.dp

@Composable
internal fun PracticeCheckInScreen(
    state: PracticeCheckInUiState,
    onEvent: (PracticeCheckInEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = isReducedMotionEnabled()
    NavigationBackHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        isBackEnabled = state is PracticeCheckInUiState.NewReason,
        onBackCompleted = { onEvent(PracticeCheckInEvent.Back) }
    )
    Column(modifier = modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
        GiTopBar(
            title = stringResource(Res.string.practice_check_in_title),
            onBack = { onEvent(PracticeCheckInEvent.Back) },
            backContentDescription = stringResource(GiRes.string.back),
            titleStyle = GiTopBarTitleStyle.Page
        )
        AnimatedContent(
            targetState = state,
            modifier = Modifier.weight(1f),
            transitionSpec = {
                if (reducedMotion) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    fadeIn(tween(GiMotion.BASE, easing = GiEasing.emphasised)) togetherWith
                        fadeOut(tween(GiMotion.FAST, easing = GiEasing.emphasised))
                }
            },
            contentKey = { it::class },
            label = "practice_check_in"
        ) { shown ->
            when (shown) {
                PracticeCheckInUiState.Loading -> CheckInLoading()
                PracticeCheckInUiState.Error -> GiErrorState(
                    title = stringResource(Res.string.practice_check_in_error_title),
                    body = stringResource(Res.string.practice_portfolio_error_body),
                    actionText = stringResource(GiRes.string.try_again),
                    onAction = { onEvent(PracticeCheckInEvent.Retry) }
                )
                is PracticeCheckInUiState.Review -> Review(state = shown, onEvent = onEvent)
                is PracticeCheckInUiState.NewReason -> NewReason(state = shown, onEvent = onEvent)
            }
        }
    }
}

@Composable
private fun Review(state: PracticeCheckInUiState.Review, onEvent: (PracticeCheckInEvent) -> Unit) {
    CheckInColumn(title = stringResource(Res.string.practice_check_in_bought, state.name)) {
        state.reason?.let { reason ->
            val stillTrue = state.step == CheckInStep.StillTrue
            val answered = stillTrue || state.step == CheckInStep.Saved
            ReasonCard(
                label = stringResource(
                    if (answered) {
                        Res.string.practice_check_in_your_reason
                    } else {
                        Res.string.practice_check_in_your_reason_then
                    }
                ),
                reason = if (stillTrue) {
                    stringResource(Res.string.practice_check_in_reason_still_true, reason)
                } else {
                    reason
                }
            )
        }
        Performance(state.performance)
        if (state.step != CheckInStep.Saved) {
            Folding(target = state.step, contentKey = { it::class }) { step ->
                when (step) {
                    is CheckInStep.Question -> Question(
                        step = step,
                        notice = state.notice,
                        onAnswer = { onEvent(PracticeCheckInEvent.Answer(it)) }
                    )
                    is CheckInStep.PickReason -> Column(verticalArrangement = Arrangement.spacedBy(GiSpace.x5)) {
                        Explained(
                            title = stringResource(Res.string.practice_check_in_why_title),
                            body = stringResource(Res.string.practice_check_in_why_body)
                        )
                        ReasonPicker(picker = step, notice = state.notice, onEvent = onEvent)
                    }
                    CheckInStep.StillTrue -> Explained(
                        title = stringResource(Res.string.practice_check_in_thanks_title),
                        body = stringResource(Res.string.practice_check_in_thanks_body),
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                    CheckInStep.Saved -> Unit
                }
            }
        }
        if (state.step !is CheckInStep.PickReason) {
            TextAction(
                text = stringResource(Res.string.practice_check_in_ask),
                onClick = { onEvent(PracticeCheckInEvent.AskWhatChanged) },
                enabled = (state.step as? CheckInStep.Question)?.enabled != false
            )
        }
        if (state.step == CheckInStep.StillTrue || state.step == CheckInStep.Saved) {
            GiButton(
                text = stringResource(Res.string.practice_real_money_done),
                onClick = { onEvent(PracticeCheckInEvent.Done) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun NewReason(state: PracticeCheckInUiState.NewReason, onEvent: (PracticeCheckInEvent) -> Unit) {
    CheckInColumn(title = stringResource(Res.string.practice_check_in_new_reason_title)) {
        ReasonCard(label = stringResource(Res.string.practice_check_in_your_reason_then), reason = state.reason)
        ReasonPicker(
            picker = state.picker,
            notice = state.notice,
            onEvent = onEvent,
            note = stringResource(Res.string.practice_check_in_new_reason_body)
        )
        TextAction(
            text = stringResource(Res.string.practice_check_in_see_company, state.name),
            onClick = { onEvent(PracticeCheckInEvent.OpenCompany) },
            enabled = !state.picker.saving
        )
    }
}

@Composable
private fun CheckInColumn(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = GiSpace.gutter)
            .padding(top = GiSpace.x3, bottom = GiSpace.x8),
        verticalArrangement = Arrangement.spacedBy(GiSpace.x5)
    ) {
        GiText(text = title, style = GiTextStyle.ScreenTitle, modifier = Modifier.semantics { heading() })
        content()
        GiText(
            text = stringResource(Res.string.practice_check_in_footer),
            style = GiTextStyle.MetaRelaxed,
            color = GiTheme.colors.muted
        )
        Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
    }
}

@Composable
private fun ReasonCard(label: String, reason: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(GiRadius.md)
            .background(GiTheme.colors.violetSoft)
            .padding(horizontal = GiSpace.x4, vertical = GiSpace.x3)
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(CardLineGap)
    ) {
        GiText(text = label, style = GiTextStyle.MetaRelaxed, color = GiTheme.colors.body)
        GiText(text = reason, style = GiTextStyle.SectionTitle)
    }
}

@Composable
private fun Performance(performance: CheckInPerformanceUi) {
    val worth = stringResource(Res.string.practice_check_in_worth, formatMoney(performance.value))
    GiListGroup {
        PerformanceRow(
            label = stringResource(Res.string.practice_check_in_shares),
            detail = if (performance.returnInDollars) {
                stringResource(Res.string.practice_held_return_in_dollars, worth)
            } else {
                worth
            },
            changePct = performance.gainPct
        )
        performance.benchmark?.let {
            GiDivider()
            PerformanceRow(
                label = it.name,
                detail = stringResource(Res.string.practice_check_in_same_month),
                changePct = it.changePct
            )
        }
    }
}

@Composable
private fun PerformanceRow(label: String, detail: String, changePct: Double?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .heightIn(min = 48.dp)
            .padding(horizontal = GiSpace.x4, vertical = GiSpace.x3),
        horizontalArrangement = Arrangement.spacedBy(GiSpace.x3),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            GiText(text = label, style = GiTextStyle.LabelRegular)
            GiText(text = detail, style = GiTextStyle.Meta)
        }
        changePct?.let { GiDeltaPill(percent = it) }
    }
}

@Composable
private fun Question(step: CheckInStep.Question, notice: TradeNotice, onAnswer: (CheckInAnswer) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(GiSpace.x3)) {
        if (step.showDownNote) {
            GiText(
                text = stringResource(Res.string.practice_check_in_down_note),
                modifier = Modifier.padding(bottom = GiSpace.x2)
            )
        }
        GiText(
            text = stringResource(Res.string.practice_check_in_question),
            style = GiTextStyle.StatNumber,
            modifier = Modifier.semantics { heading() }
        )
        Column {
            Notice(
                notice = notice,
                failed = stringResource(Res.string.practice_circles_failed),
                modifier = Modifier.padding(bottom = GiSpace.x3)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(GiSpace.x2),
                verticalArrangement = Arrangement.spacedBy(GiSpace.x2)
            ) {
                AnswerChip(CheckInAnswer.StillTrue, Res.string.practice_check_in_still_true, step, onAnswer)
                AnswerChip(CheckInAnswer.NotSure, Res.string.practice_check_in_not_sure, step, onAnswer)
                AnswerChip(CheckInAnswer.Changed, Res.string.practice_check_in_changed, step, onAnswer)
            }
        }
    }
}

@Composable
private fun AnswerChip(
    answer: CheckInAnswer,
    label: StringResource,
    step: CheckInStep.Question,
    onAnswer: (CheckInAnswer) -> Unit
) {
    GiChip(
        text = stringResource(label),
        onClick = { onAnswer(answer) },
        selected = step.selected == answer,
        size = GiChipSize.Large,
        enabled = step.enabled,
        singleChoice = true
    )
}

@Composable
private fun ReasonPicker(
    picker: CheckInStep.PickReason,
    notice: TradeNotice,
    onEvent: (PracticeCheckInEvent) -> Unit,
    modifier: Modifier = Modifier,
    note: String? = null
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(GiSpace.x5)) {
        ReasonChips(
            reasons = picker.reasons,
            enabled = !picker.saving,
            onToggle = { onEvent(PracticeCheckInEvent.ToggleReason(it)) }
        )
        note?.let { GiText(text = it) }
        Column {
            Notice(
                notice = notice,
                failed = stringResource(Res.string.practice_reason_failed),
                modifier = Modifier.padding(bottom = GiSpace.x3)
            )
            GiButton(
                text = stringResource(Res.string.practice_check_in_save),
                onClick = { onEvent(PracticeCheckInEvent.SaveReason) },
                modifier = Modifier.fillMaxWidth(),
                enabled = picker.canSave || picker.saving,
                loading = picker.saving
            )
        }
    }
}

@Composable
private fun Notice(notice: TradeNotice, failed: String, modifier: Modifier = Modifier) {
    Folding(target = notice, contentKey = { it }) { shown ->
        if (shown != TradeNotice.None) {
            val offline = shown == TradeNotice.Offline
            GiBanner(
                title = if (offline) stringResource(Res.string.practice_reason_offline) else failed,
                icon = if (offline) GiIcons.wifiSlash else GiIcons.warningCircle,
                tone = if (offline) GiBannerTone.Caution else GiBannerTone.Error,
                modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
    }
}

@Composable
private fun Explained(title: String, body: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(GiSpace.x2)) {
        GiText(text = title, style = GiTextStyle.StatNumber, modifier = Modifier.semantics { heading() })
        GiText(text = body)
    }
}

@Composable
private fun TextAction(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    GiButton(
        text = text,
        onClick = onClick,
        enabled = enabled,
        size = GiButtonSize.Medium,
        variant = GiButtonVariant.Text
    )
}

@Composable
private fun CheckInLoading() {
    val label = stringResource(Res.string.practice_check_in_loading)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = GiSpace.gutter)
            .padding(top = GiSpace.x3)
            .semantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(GiSpace.x5)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(GiSpace.x2)) {
            GiSkeleton(modifier = Modifier.fillMaxWidth(0.9f).height(26.dp))
            GiSkeleton(modifier = Modifier.fillMaxWidth(0.6f).height(26.dp))
        }
        GiSkeleton(modifier = Modifier.fillMaxWidth().height(70.dp), shape = GiRadius.md)
        GiListGroup {
            repeat(2) { index ->
                if (index > 0) GiDivider()
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = GiSpace.x4, vertical = GiSpace.x3),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(GiSpace.x2)) {
                        GiSkeleton(modifier = Modifier.size(width = 96.dp, height = 14.dp))
                        GiSkeleton(modifier = Modifier.size(width = 128.dp, height = 12.dp))
                    }
                    GiSkeleton(modifier = Modifier.size(width = 64.dp, height = 24.dp), shape = GiRadius.xs)
                }
            }
        }
    }
}
