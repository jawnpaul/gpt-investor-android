package com.thejawnpaul.gptinvestor.features.practice.presentation.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.CountryListUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.RealMoneyOptionUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.RealMoneySheetUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.RealMoneyStepUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.RealMoneyEvent
import com.thejawnpaul.gptinvestor.practice.Res
import com.thejawnpaul.gptinvestor.practice.practice_clear_search
import com.thejawnpaul.gptinvestor.practice.practice_real_money_amount
import com.thejawnpaul.gptinvestor.practice.practice_real_money_body
import com.thejawnpaul.gptinvestor.practice.practice_real_money_countries_error_body
import com.thejawnpaul.gptinvestor.practice.practice_real_money_countries_error_title
import com.thejawnpaul.gptinvestor.practice.practice_real_money_countries_loading
import com.thejawnpaul.gptinvestor.practice.practice_real_money_country
import com.thejawnpaul.gptinvestor.practice.practice_real_money_country_search
import com.thejawnpaul.gptinvestor.practice.practice_real_money_done
import com.thejawnpaul.gptinvestor.practice.practice_real_money_hear_first
import com.thejawnpaul.gptinvestor.practice.practice_real_money_market
import com.thejawnpaul.gptinvestor.practice.practice_real_money_next
import com.thejawnpaul.gptinvestor.practice.practice_real_money_no
import com.thejawnpaul.gptinvestor.practice.practice_real_money_no_countries_body
import com.thejawnpaul.gptinvestor.practice.practice_real_money_no_countries_title
import com.thejawnpaul.gptinvestor.practice.practice_real_money_not_yet
import com.thejawnpaul.gptinvestor.practice.practice_real_money_notify
import com.thejawnpaul.gptinvestor.practice.practice_real_money_save_failed
import com.thejawnpaul.gptinvestor.practice.practice_real_money_send
import com.thejawnpaul.gptinvestor.practice.practice_real_money_thanks
import com.thejawnpaul.gptinvestor.practice.practice_real_money_title
import com.thejawnpaul.gptinvestor.practice.practice_real_money_yes
import com.thejawnpaul.gptinvestor.theme.GiIconSize
import com.thejawnpaul.gptinvestor.theme.GiMotion
import com.thejawnpaul.gptinvestor.theme.GiRadius
import com.thejawnpaul.gptinvestor.theme.GiSpace
import com.thejawnpaul.gptinvestor.theme.GiTheme
import com.thejawnpaul.gptinvestor.theme.Res as GiRes
import com.thejawnpaul.gptinvestor.theme.close
import com.thejawnpaul.gptinvestor.theme.components.GiBanner
import com.thejawnpaul.gptinvestor.theme.components.GiBannerTone
import com.thejawnpaul.gptinvestor.theme.components.GiBottomSheet
import com.thejawnpaul.gptinvestor.theme.components.GiButton
import com.thejawnpaul.gptinvestor.theme.components.GiButtonVariant
import com.thejawnpaul.gptinvestor.theme.components.GiEmptyState
import com.thejawnpaul.gptinvestor.theme.components.GiErrorState
import com.thejawnpaul.gptinvestor.theme.components.GiHaptics
import com.thejawnpaul.gptinvestor.theme.components.GiIcons
import com.thejawnpaul.gptinvestor.theme.components.GiSearchField
import com.thejawnpaul.gptinvestor.theme.components.GiSheetSubtitle
import com.thejawnpaul.gptinvestor.theme.components.GiSkeleton
import com.thejawnpaul.gptinvestor.theme.components.GiText
import com.thejawnpaul.gptinvestor.theme.components.GiTextStyle
import com.thejawnpaul.gptinvestor.theme.isReducedMotionEnabled
import com.thejawnpaul.gptinvestor.theme.rememberGiSharedAxisTransition
import com.thejawnpaul.gptinvestor.theme.try_again
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RealMoneySheet(sheet: RealMoneySheetUi, onEvent: (RealMoneyEvent) -> Unit, modifier: Modifier = Modifier) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    val currentOnEvent by rememberUpdatedState(onEvent)
    val focusManager = LocalFocusManager.current
    LaunchedEffect(sheet.orderId) { currentOnEvent(RealMoneyEvent.Shown) }
    LaunchedEffect(sheet.closing) {
        if (sheet.closing) {
            try {
                sheetState.hide()
            } finally {
                currentOnEvent(RealMoneyEvent.Closed)
            }
        }
    }
    val step = sheet.step
    val sharedAxis = rememberGiSharedAxisTransition()
    GiBottomSheet(
        onDismissRequest = { onEvent(RealMoneyEvent.Closed) },
        title = stringResource(
            when (step) {
                RealMoneyStepUi.Question -> Res.string.practice_real_money_title
                is RealMoneyStepUi.Market -> Res.string.practice_real_money_market
                is RealMoneyStepUi.Country -> Res.string.practice_real_money_country
                is RealMoneyStepUi.Amount -> Res.string.practice_real_money_amount
                is RealMoneyStepUi.Thanks -> Res.string.practice_real_money_thanks
            }
        ),
        closeContentDescription = stringResource(GiRes.string.close),
        modifier = modifier,
        subtitle = when (step) {
            RealMoneyStepUi.Question -> stringResource(Res.string.practice_real_money_body)
            is RealMoneyStepUi.Thanks -> stringResource(Res.string.practice_real_money_hear_first, step.place)
            is RealMoneyStepUi.Pick -> null
        },
        subtitleStyle = GiSheetSubtitle.Below,
        sheetState = sheetState,
        scrollable = false
    ) {
        AnimatedContent(
            targetState = step,
            modifier = Modifier.weight(1f, fill = false),
            contentKey = { it::class },
            transitionSpec = { sharedAxis(true) using SizeTransform(clip = false) { _, _ -> GiMotion.smooth() } },
            label = "real-money-step"
        ) { shown ->
            when (shown) {
                RealMoneyStepUi.Question -> Question(onAnswer = { onEvent(RealMoneyEvent.Answer(it)) })
                is RealMoneyStepUi.Market -> Options(
                    options = shown.options,
                    label = stringResource(Res.string.practice_real_money_market),
                    onSelect = { onEvent(RealMoneyEvent.Select(it)) }
                )
                is RealMoneyStepUi.Country -> CountrySearch(step = shown, onEvent = onEvent)
                is RealMoneyStepUi.Amount -> Options(
                    options = shown.options,
                    label = stringResource(Res.string.practice_real_money_amount),
                    onSelect = { onEvent(RealMoneyEvent.Select(it)) }
                )
                is RealMoneyStepUi.Thanks -> Thanks(
                    step = shown,
                    onNotify = { onEvent(RealMoneyEvent.Notify) },
                    onDone = { onEvent(RealMoneyEvent.Done) }
                )
            }
        }
        if (step is RealMoneyStepUi.Pick) {
            GiButton(
                text = stringResource(
                    if (step is RealMoneyStepUi.Amount) {
                        Res.string.practice_real_money_send
                    } else {
                        Res.string.practice_real_money_next
                    }
                ),
                onClick = {
                    focusManager.clearFocus()
                    onEvent(RealMoneyEvent.Continue)
                },
                modifier = Modifier.fillMaxWidth().padding(top = GiSpace.x2),
                enabled = step.canContinue
            )
        }
        Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.ime.exclude(WindowInsets.navigationBars)))
    }
}

@Composable
private fun Question(onAnswer: (Boolean) -> Unit) {
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(GiSpace.x4)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(GiSpace.x2)) {
            GiButton(
                text = stringResource(Res.string.practice_real_money_yes),
                onClick = { onAnswer(true) },
                modifier = Modifier.weight(1f),
                variant = GiButtonVariant.Secondary
            )
            GiButton(
                text = stringResource(Res.string.practice_real_money_no),
                onClick = { onAnswer(false) },
                modifier = Modifier.weight(1f),
                variant = GiButtonVariant.Secondary
            )
        }
        GiText(text = stringResource(Res.string.practice_real_money_not_yet), style = GiTextStyle.MetaRelaxed)
    }
}

@Composable
private fun Options(options: List<RealMoneyOptionUi>, label: String, onSelect: (String) -> Unit) {
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .semantics { contentDescription = label }
            .selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(GiSpace.x0_5)
    ) {
        options.forEach { option -> OptionRow(option = option, onSelect = onSelect) }
    }
}

@Composable
private fun OptionRow(option: RealMoneyOptionUi, onSelect: (String) -> Unit) {
    val colors = GiTheme.colors
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val content = if (option.selected) colors.violet else colors.ink
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(GiRadius.sm)
            .background(if (option.selected) colors.violetSoft else Color.Transparent)
            .selectable(
                selected = option.selected,
                interactionSource = interactionSource,
                indication = null,
                role = Role.RadioButton,
                onClick = {
                    if (!option.selected) haptics.performHapticFeedback(GiHaptics.Selection)
                    onSelect(option.id)
                }
            )
            .background(if (isPressed) content.copy(alpha = GiMotion.PRESSED_ALPHA) else Color.Transparent)
            .heightIn(min = OptionMinHeight)
            .padding(horizontal = GiSpace.x3, vertical = GiSpace.x2),
        horizontalArrangement = Arrangement.spacedBy(GiSpace.x3),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GiText(
            text = option.label,
            modifier = Modifier.weight(1f),
            style = if (option.selected) GiTextStyle.Label else GiTextStyle.LabelRegular,
            color = content
        )
        AnimatedVisibility(
            visible = option.selected,
            enter = if (isReducedMotionEnabled()) {
                fadeIn(tween(GiMotion.FAST))
            } else {
                fadeIn(tween(GiMotion.FAST)) + scaleIn(GiMotion.snappy(), initialScale = CHECK_ENTER_SCALE)
            },
            exit = ExitTransition.None
        ) {
            Icon(
                imageVector = GiIcons.check,
                contentDescription = null,
                modifier = Modifier.size(GiIconSize.sm),
                tint = content
            )
        }
    }
}

@Composable
private fun CountrySearch(step: RealMoneyStepUi.Country, onEvent: (RealMoneyEvent) -> Unit) {
    Column(modifier = Modifier.fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(GiSpace.x2)) {
        GiSearchField(
            value = step.query,
            onValueChange = { onEvent(RealMoneyEvent.CountryQueryChanged(it)) },
            placeholder = stringResource(Res.string.practice_real_money_country_search),
            clearContentDescription = stringResource(Res.string.practice_clear_search)
        )
        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            when (val content = step.content) {
                CountryListUi.Loading -> CountriesLoading()
                CountryListUi.Error -> GiErrorState(
                    title = stringResource(Res.string.practice_real_money_countries_error_title),
                    body = stringResource(Res.string.practice_real_money_countries_error_body),
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    actionText = stringResource(GiRes.string.try_again),
                    onAction = { onEvent(RealMoneyEvent.RetryCountries) }
                )
                CountryListUi.NoMatches -> GiEmptyState(
                    icon = GiIcons.magnifyingGlass,
                    title = stringResource(Res.string.practice_real_money_no_countries_title, step.query.trim()),
                    body = stringResource(Res.string.practice_real_money_no_countries_body),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                )
                is CountryListUi.Countries -> CountryOptions(
                    options = content.options,
                    query = step.query,
                    onSelect = { onEvent(RealMoneyEvent.Select(it)) }
                )
            }
        }
    }
}

@Composable
private fun CountryOptions(options: List<RealMoneyOptionUi>, query: String, onSelect: (String) -> Unit) {
    val listState = rememberLazyListState()
    LaunchedEffect(query) { listState.scrollToItem(0) }
    LazyColumn(
        modifier = Modifier.fillMaxSize().selectableGroup(),
        state = listState,
        verticalArrangement = Arrangement.spacedBy(GiSpace.x0_5)
    ) {
        items(items = options, key = { it.id }, contentType = { "country" }) { option ->
            OptionRow(option = option, onSelect = onSelect)
        }
    }
}

@Composable
private fun CountriesLoading() {
    val label = stringResource(Res.string.practice_real_money_countries_loading)
    Column(
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(GiSpace.x2)
    ) {
        repeat(LOADING_ROWS) { GiSkeleton(modifier = Modifier.fillMaxWidth().height(GiSpace.x10)) }
    }
}

@Composable
private fun Thanks(step: RealMoneyStepUi.Thanks, onNotify: () -> Unit, onDone: () -> Unit) {
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(GiSpace.x2)
    ) {
        AnimatedVisibility(
            visible = step.failed,
            enter = if (isReducedMotionEnabled()) {
                fadeIn(tween(GiMotion.FAST))
            } else {
                fadeIn(tween(GiMotion.BASE)) + expandVertically(GiMotion.smooth())
            },
            exit = ExitTransition.None
        ) {
            GiBanner(
                title = stringResource(Res.string.practice_real_money_save_failed),
                modifier = Modifier
                    .padding(bottom = GiSpace.x2)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                icon = GiIcons.warningCircle,
                tone = GiBannerTone.Error
            )
        }
        GiButton(
            text = stringResource(Res.string.practice_real_money_notify),
            onClick = onNotify,
            modifier = Modifier.fillMaxWidth(),
            loading = step.saving
        )
        GiButton(
            text = stringResource(Res.string.practice_real_money_done),
            onClick = onDone,
            modifier = Modifier.fillMaxWidth(),
            variant = GiButtonVariant.Secondary
        )
    }
}

private val OptionMinHeight = 48.dp
private const val LOADING_ROWS = 8
private const val CHECK_ENTER_SCALE = 0.8f
