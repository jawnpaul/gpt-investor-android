package com.thejawnpaul.gptinvestor.features.practice.presentation.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import com.thejawnpaul.gptinvestor.core.format.NumberStyle
import com.thejawnpaul.gptinvestor.core.format.currentNumberStyle
import com.thejawnpaul.gptinvestor.features.practice.presentation.FillDay
import com.thejawnpaul.gptinvestor.features.practice.presentation.currencySymbol
import com.thejawnpaul.gptinvestor.features.practice.presentation.formatMoney
import com.thejawnpaul.gptinvestor.features.practice.presentation.formatShares
import com.thejawnpaul.gptinvestor.features.practice.presentation.rememberFillTime
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.ClosedLine
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.QuickAmount
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.ReasonChoice
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.TradeAvailable
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.TradeButtonLabel
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.TradeHint
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.TradeNotice
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.TradeSheetUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.TradeSide
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.groupedInput
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.groupedOffset
import com.thejawnpaul.gptinvestor.features.practice.presentation.viewmodel.rawOffset
import com.thejawnpaul.gptinvestor.practice.Res
import com.thejawnpaul.gptinvestor.practice.practice_about_shares
import com.thejawnpaul.gptinvestor.practice.practice_about_value
import com.thejawnpaul.gptinvestor.practice.practice_amount
import com.thejawnpaul.gptinvestor.practice.practice_available
import com.thejawnpaul.gptinvestor.practice.practice_buy_amount
import com.thejawnpaul.gptinvestor.practice.practice_buy_title
import com.thejawnpaul.gptinvestor.practice.practice_closed_buy_close_day
import com.thejawnpaul.gptinvestor.practice.practice_closed_buy_close_day_untimed
import com.thejawnpaul.gptinvestor.practice.practice_closed_buy_close_today
import com.thejawnpaul.gptinvestor.practice.practice_closed_buy_close_today_untimed
import com.thejawnpaul.gptinvestor.practice.practice_closed_buy_close_tomorrow
import com.thejawnpaul.gptinvestor.practice.practice_closed_buy_close_tomorrow_untimed
import com.thejawnpaul.gptinvestor.practice.practice_closed_buy_open_day
import com.thejawnpaul.gptinvestor.practice.practice_closed_buy_open_today
import com.thejawnpaul.gptinvestor.practice.practice_closed_buy_open_tomorrow
import com.thejawnpaul.gptinvestor.practice.practice_closed_sell_close_day
import com.thejawnpaul.gptinvestor.practice.practice_closed_sell_close_day_untimed
import com.thejawnpaul.gptinvestor.practice.practice_closed_sell_close_today
import com.thejawnpaul.gptinvestor.practice.practice_closed_sell_close_today_untimed
import com.thejawnpaul.gptinvestor.practice.practice_closed_sell_close_tomorrow
import com.thejawnpaul.gptinvestor.practice.practice_closed_sell_close_tomorrow_untimed
import com.thejawnpaul.gptinvestor.practice.practice_closed_sell_open_day
import com.thejawnpaul.gptinvestor.practice.practice_closed_sell_open_today
import com.thejawnpaul.gptinvestor.practice.practice_closed_sell_open_tomorrow
import com.thejawnpaul.gptinvestor.practice.practice_enter_amount
import com.thejawnpaul.gptinvestor.practice.practice_enter_shares
import com.thejawnpaul.gptinvestor.practice.practice_failed_buy
import com.thejawnpaul.gptinvestor.practice.practice_failed_sell
import com.thejawnpaul.gptinvestor.practice.practice_invalid
import com.thejawnpaul.gptinvestor.practice.practice_max
import com.thejawnpaul.gptinvestor.practice.practice_minimum
import com.thejawnpaul.gptinvestor.practice.practice_minimum_unknown
import com.thejawnpaul.gptinvestor.practice.practice_not_real
import com.thejawnpaul.gptinvestor.practice.practice_offline
import com.thejawnpaul.gptinvestor.practice.practice_over_limit
import com.thejawnpaul.gptinvestor.practice.practice_per_share
import com.thejawnpaul.gptinvestor.practice.practice_reason_optional
import com.thejawnpaul.gptinvestor.practice.practice_reason_title
import com.thejawnpaul.gptinvestor.practice.practice_sell_shares
import com.thejawnpaul.gptinvestor.practice.practice_shares
import com.thejawnpaul.gptinvestor.practice.practice_side_buy
import com.thejawnpaul.gptinvestor.practice.practice_side_sell
import com.thejawnpaul.gptinvestor.practice.practice_trade_title
import com.thejawnpaul.gptinvestor.practice.practice_unavailable
import com.thejawnpaul.gptinvestor.theme.GiControlHeight
import com.thejawnpaul.gptinvestor.theme.GiEdge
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
import com.thejawnpaul.gptinvestor.theme.components.GiChip
import com.thejawnpaul.gptinvestor.theme.components.GiHaptics
import com.thejawnpaul.gptinvestor.theme.components.GiIcons
import com.thejawnpaul.gptinvestor.theme.components.GiSegmentedControl
import com.thejawnpaul.gptinvestor.theme.components.GiSpinner
import com.thejawnpaul.gptinvestor.theme.components.GiText
import com.thejawnpaul.gptinvestor.theme.components.GiTextStyle
import com.thejawnpaul.gptinvestor.theme.components.giReject
import com.thejawnpaul.gptinvestor.theme.components.rememberSettleScale
import com.thejawnpaul.gptinvestor.theme.components.textStyle
import com.thejawnpaul.gptinvestor.theme.isReducedMotionEnabled
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PracticeTradeSheet(
    sheet: TradeSheetUi,
    onDismiss: () -> Unit,
    onSelectSide: (TradeSide) -> Unit,
    onInputChange: (String) -> Unit,
    onToggleReason: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = GiTheme.colors
    val buy = sheet.side == TradeSide.Buy
    val numberStyle = remember { currentNumberStyle() }
    val editable = !sheet.placing && !sheet.placed
    GiBottomSheet(
        onDismissRequest = onDismiss,
        title = stringResource(
            if (sheet.canSwitchSide) Res.string.practice_trade_title else Res.string.practice_buy_title,
            sheet.ticker
        ),
        closeContentDescription = stringResource(GiRes.string.close),
        modifier = modifier
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(GiSpace.x4)) {
            if (sheet.canSwitchSide) {
                GiSegmentedControl(
                    options = listOf(
                        stringResource(Res.string.practice_side_buy),
                        stringResource(Res.string.practice_side_sell)
                    ),
                    selectedIndex = sheet.side.ordinal,
                    onSelect = { onSelectSide(TradeSide.entries[it]) },
                    enabled = editable
                )
            }
            Column {
                Folding(target = sheet.notice, contentKey = { it }) { notice ->
                    if (notice != TradeNotice.None) {
                        Notice(notice = notice, side = sheet.side, modifier = Modifier.padding(bottom = GiSpace.x4))
                    }
                }
                AmountField(
                    label = stringResource(if (buy) Res.string.practice_amount else Res.string.practice_shares),
                    available = availableText(sheet.available),
                    overLimit = sheet.overLimit,
                    value = sheet.input,
                    prefix = if (buy) numberStyle.currencyPrefix(currencySymbol(sheet.currency)) else "",
                    suffix = if (buy) numberStyle.currencySuffix(currencySymbol(sheet.currency)) else "",
                    numberStyle = numberStyle,
                    hint = hintText(sheet.hint),
                    hintError = sheet.hint.isError,
                    editable = editable,
                    onValueChange = onInputChange
                )
                Folding(target = sheet.quickAmounts, contentKey = { it.isNotEmpty() }) { amounts ->
                    if (amounts.isNotEmpty()) {
                        QuickAmounts(
                            amounts = amounts,
                            editable = editable,
                            onPick = onInputChange,
                            modifier = Modifier.padding(top = GiSpace.x4)
                        )
                    }
                }
                Folding(target = sheet.reasons, contentKey = { it.isNotEmpty() }) { reasons ->
                    if (reasons.isNotEmpty()) {
                        Reasons(
                            ticker = sheet.ticker,
                            reasons = reasons,
                            editable = editable,
                            onToggle = onToggleReason,
                            modifier = Modifier.padding(top = GiSpace.x4)
                        )
                    }
                }
            }
            Column {
                Folding(target = sheet.closed, contentKey = { it != null }) { line ->
                    if (line != null) ClosedLineRow(line = line, modifier = Modifier.padding(bottom = GiSpace.x2))
                }
                TradeButton(
                    text = buttonText(sheet.button),
                    enabled = sheet.canSubmit,
                    loading = sheet.placing,
                    placed = sheet.placed,
                    onClick = onSubmit
                )
                GiText(
                    text = stringResource(Res.string.practice_not_real),
                    style = GiTextStyle.Meta,
                    color = colors.muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = GiSpace.x2)
                )
            }
            Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.ime.exclude(WindowInsets.navigationBars)))
        }
    }
}

@Composable
private fun Notice(notice: TradeNotice, side: TradeSide, modifier: Modifier = Modifier) {
    val live = modifier.semantics { liveRegion = LiveRegionMode.Polite }
    when (notice) {
        TradeNotice.Failed -> GiBanner(
            title = stringResource(
                if (side == TradeSide.Buy) Res.string.practice_failed_buy else Res.string.practice_failed_sell
            ),
            icon = GiIcons.warningCircle,
            tone = GiBannerTone.Error,
            modifier = live
        )
        TradeNotice.Offline -> GiBanner(
            title = stringResource(Res.string.practice_offline),
            icon = GiIcons.wifiSlash,
            tone = GiBannerTone.Caution,
            modifier = live
        )
        TradeNotice.None -> Unit
    }
}

@Composable
private fun availableText(available: TradeAvailable): String = when (available) {
    is TradeAvailable.Cash -> stringResource(Res.string.practice_available, formatMoney(available.amount))
    is TradeAvailable.Shares -> stringResource(Res.string.practice_available, formatShares(available.shares))
}

@Composable
internal fun <T> Folding(target: T, contentKey: (T) -> Any?, content: @Composable (T) -> Unit) {
    val reducedMotion = isReducedMotionEnabled()
    AnimatedContent(
        targetState = target,
        contentKey = contentKey,
        transitionSpec = {
            if (reducedMotion) {
                EnterTransition.None togetherWith ExitTransition.None using SizeTransform { _, _ -> snap() }
            } else {
                fadeIn(tween(GiMotion.BASE, delayMillis = GiMotion.INSTANT)) togetherWith
                    fadeOut(tween(GiMotion.INSTANT)) using SizeTransform { _, _ -> GiMotion.smooth() }
            }
        },
        label = "trade-sheet-fold"
    ) { content(it) }
}

@Composable
private fun hintText(hint: TradeHint): String = when (hint) {
    TradeHint.None -> ""
    is TradeHint.PerShare -> stringResource(Res.string.practice_per_share, formatMoney(hint.price))
    is TradeHint.BuyEstimate ->
        stringResource(Res.string.practice_about_shares, formatShares(hint.shares), formatMoney(hint.price))
    is TradeHint.SellEstimate ->
        stringResource(Res.string.practice_about_value, formatMoney(hint.total), formatMoney(hint.price))
    is TradeHint.BelowMinimum -> hint.minimum?.let {
        stringResource(Res.string.practice_minimum, formatMoney(it, dropWholeCents = true))
    } ?: stringResource(Res.string.practice_minimum_unknown)
    TradeHint.OverLimit -> stringResource(Res.string.practice_over_limit)
    TradeHint.Invalid -> stringResource(Res.string.practice_invalid)
    TradeHint.Unavailable -> stringResource(Res.string.practice_unavailable)
}

@Composable
private fun buttonText(label: TradeButtonLabel): String = when (label) {
    TradeButtonLabel.EnterAmount -> stringResource(Res.string.practice_enter_amount)
    TradeButtonLabel.EnterShares -> stringResource(Res.string.practice_enter_shares)
    is TradeButtonLabel.Buy ->
        stringResource(Res.string.practice_buy_amount, formatMoney(label.amount, dropWholeCents = true), label.ticker)
    is TradeButtonLabel.Sell -> stringResource(Res.string.practice_sell_shares, label.shares, label.ticker)
}

@Composable
private fun ClosedLineRow(line: ClosedLine, modifier: Modifier = Modifier) {
    val colors = GiTheme.colors
    val buy = line.side == TradeSide.Buy
    val day = rememberFillTime(line.day)
    val clock = (line.time ?: line.day.takeIf { !line.atClose })?.let { rememberFillTime(it).clock }
    val resource = closedLineText(buy = buy, atClose = line.atClose, timed = clock != null, day = day.day)
    val args = listOfNotNull(day.weekday.takeIf { day.day == FillDay.Later }, clock)
    val text = stringResource(resource, *args.toTypedArray())
    Row(
        horizontalArrangement = Arrangement.spacedBy(GiSpace.x2),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }
    ) {
        Icon(
            imageVector = GiIcons.clock,
            contentDescription = null,
            tint = colors.muted,
            modifier = Modifier.size(GiIconSize.sm)
        )
        GiText(text = text, style = GiTextStyle.BodySmall, color = colors.ink, fontWeight = FontWeight.Medium)
    }
}

private fun closedLineText(buy: Boolean, atClose: Boolean, timed: Boolean, day: FillDay): StringResource = when {
    !atClose -> if (buy) {
        day.pick(
            Res.string.practice_closed_buy_open_today,
            Res.string.practice_closed_buy_open_tomorrow,
            Res.string.practice_closed_buy_open_day
        )
    } else {
        day.pick(
            Res.string.practice_closed_sell_open_today,
            Res.string.practice_closed_sell_open_tomorrow,
            Res.string.practice_closed_sell_open_day
        )
    }
    timed -> if (buy) {
        day.pick(
            Res.string.practice_closed_buy_close_today,
            Res.string.practice_closed_buy_close_tomorrow,
            Res.string.practice_closed_buy_close_day
        )
    } else {
        day.pick(
            Res.string.practice_closed_sell_close_today,
            Res.string.practice_closed_sell_close_tomorrow,
            Res.string.practice_closed_sell_close_day
        )
    }
    buy -> day.pick(
        Res.string.practice_closed_buy_close_today_untimed,
        Res.string.practice_closed_buy_close_tomorrow_untimed,
        Res.string.practice_closed_buy_close_day_untimed
    )
    else -> day.pick(
        Res.string.practice_closed_sell_close_today_untimed,
        Res.string.practice_closed_sell_close_tomorrow_untimed,
        Res.string.practice_closed_sell_close_day_untimed
    )
}

private fun FillDay.pick(today: StringResource, tomorrow: StringResource, later: StringResource) = when (this) {
    FillDay.Today -> today
    FillDay.Tomorrow -> tomorrow
    FillDay.Later -> later
}

@Composable
private fun QuickAmounts(
    amounts: List<QuickAmount>,
    editable: Boolean,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(GiSpace.x2),
        verticalArrangement = Arrangement.spacedBy(GiSpace.x2)
    ) {
        amounts.forEach { quick ->
            GiChip(
                text = if (quick.isMax) {
                    stringResource(Res.string.practice_max)
                } else {
                    formatMoney(quick.amount, dropWholeCents = true)
                },
                onClick = { onPick(quick.input) },
                selected = quick.selected,
                enabled = editable && quick.enabled,
                singleChoice = true
            )
        }
    }
}

@Composable
private fun Reasons(
    ticker: String,
    reasons: List<ReasonChoice>,
    editable: Boolean,
    onToggle: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(GiSpace.x2)) {
        Row(
            modifier = Modifier.semantics(mergeDescendants = true) { heading() },
            horizontalArrangement = Arrangement.spacedBy(GiSpace.x1)
        ) {
            GiText(
                text = stringResource(Res.string.practice_reason_title, ticker),
                style = GiTextStyle.Label,
                modifier = Modifier.weight(1f, fill = false).alignByBaseline()
            )
            GiText(
                text = stringResource(Res.string.practice_reason_optional),
                style = GiTextStyle.Meta,
                color = GiTheme.colors.muted,
                modifier = Modifier.alignByBaseline()
            )
        }
        ReasonChips(reasons = reasons, enabled = editable, onToggle = onToggle)
    }
}

@Composable
internal fun ReasonChips(
    reasons: List<ReasonChoice>,
    enabled: Boolean,
    onToggle: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(GiSpace.x2),
        verticalArrangement = Arrangement.spacedBy(GiSpace.x2)
    ) {
        reasons.forEach { reason ->
            GiChip(
                text = reason.label,
                onClick = { onToggle(reason.id) },
                selected = reason.selected,
                enabled = enabled
            )
        }
    }
}

@Composable
private fun AmountField(
    label: String,
    available: String,
    overLimit: Boolean,
    value: String,
    prefix: String,
    suffix: String,
    numberStyle: NumberStyle,
    hint: String,
    hintError: Boolean,
    editable: Boolean,
    onValueChange: (String) -> Unit
) {
    val colors = GiTheme.colors
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    val edge = if (overLimit || hintError) colors.error else colors.violet
    Column(modifier = Modifier.giReject(overLimit), verticalArrangement = Arrangement.spacedBy(GiSpace.x2)) {
        Row(horizontalArrangement = Arrangement.spacedBy(GiSpace.x3)) {
            GiText(text = label, style = GiTextStyle.FieldLabel, color = colors.muted, maxLines = 1)
            GiText(
                text = available,
                style = GiTextStyle.FieldLabel,
                color = if (overLimit) colors.error else colors.muted,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f)
            )
        }
        val textStyle = GiTextStyle.PageTitle.textStyle().copy(color = colors.ink)
        var edited by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
        val field = if (edited.text == value) edited else TextFieldValue(value, TextRange(value.length))
        BasicTextField(
            value = field,
            onValueChange = {
                if (editable) {
                    edited = it
                    onValueChange(it.text)
                }
            },
            singleLine = true,
            textStyle = textStyle,
            cursorBrush = SolidColor(colors.violet),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            visualTransformation = remember(numberStyle, suffix, colors.muted) {
                GroupedNumber(numberStyle, suffix, colors.muted)
            },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focus)
                .semantics { contentDescription = label },
            decorationBox = { inner ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = GiControlHeight.buttonL)
                        .clip(GiRadius.sm)
                        .background(colors.raised)
                        .border(GiEdge.width, edge, GiRadius.sm)
                        .padding(horizontal = GiSpace.x4),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (prefix.isNotEmpty()) {
                        GiText(
                            text = prefix,
                            style = GiTextStyle.PageTitle,
                            color = colors.muted,
                            modifier = Modifier.clearAndSetSemantics { }
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        if (value.isEmpty()) {
                            GiText(
                                text = "0$suffix",
                                style = GiTextStyle.PageTitle,
                                color = colors.muted
                            )
                        }
                        inner()
                    }
                }
            }
        )
        GiText(
            text = hint,
            style = GiTextStyle.Meta,
            color = if (hintError) colors.error else colors.muted,
            modifier = if (hintError) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier
        )
    }
}

private enum class ButtonLook { Label, Loading, Placed }

@Composable
private fun TradeButton(text: String, enabled: Boolean, loading: Boolean, placed: Boolean, onClick: () -> Unit) {
    val colors = GiTheme.colors
    val haptics = LocalHapticFeedback.current
    val confirmed = remember { booleanArrayOf(placed) }
    SideEffect {
        if (placed && !confirmed[0]) haptics.performHapticFeedback(GiHaptics.Confirm)
        confirmed[0] = placed
    }
    val tickScale = rememberSettleScale(active = placed, from = TICK_FROM_SCALE)
    val active = enabled || loading || placed
    val look = when {
        placed -> ButtonLook.Placed
        loading -> ButtonLook.Loading
        else -> ButtonLook.Label
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = GiControlHeight.buttonL)
            .clip(GiRadius.full)
            .background(if (active) colors.primary else colors.chip)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .then(if (look != ButtonLook.Label) Modifier.semantics { contentDescription = text } else Modifier),
        contentAlignment = Alignment.Center
    ) {
        val fade = tween<Float>(if (isReducedMotionEnabled()) 0 else GiMotion.FAST)
        AnimatedContent(
            targetState = look,
            transitionSpec = { fadeIn(fade) togetherWith fadeOut(fade) using null },
            contentAlignment = Alignment.Center,
            label = "trade-button"
        ) { shown ->
            when (shown) {
                ButtonLook.Loading -> GiSpinner(color = colors.onPrimary)
                ButtonLook.Placed -> Icon(
                    imageVector = GiIcons.check,
                    contentDescription = null,
                    tint = colors.onPrimary,
                    modifier = Modifier
                        .size(GiIconSize.lg)
                        .graphicsLayer {
                            val scale = tickScale()
                            scaleX = scale
                            scaleY = scale
                        }
                )
                ButtonLook.Label -> Text(
                    text = text,
                    style = GiTextStyle.Button.textStyle().copy(
                        lineBreak = LineBreak.Heading,
                        textAlign = TextAlign.Center
                    ),
                    color = if (enabled) colors.onPrimary else colors.muted,
                    maxLines = 2,
                    modifier = Modifier.padding(horizontal = GiSpace.x5, vertical = GiSpace.x2)
                )
            }
        }
    }
}

private const val TICK_FROM_SCALE = 0.6f

private class GroupedNumber(
    private val style: NumberStyle,
    private val suffix: String,
    private val suffixColor: Color
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        return TransformedText(
            buildAnnotatedString {
                append(groupedInput(raw, style))
                if (raw.isNotEmpty()) withStyle(SpanStyle(color = suffixColor)) { append(suffix) }
            },
            object : OffsetMapping {
                override fun originalToTransformed(offset: Int): Int = groupedOffset(raw, offset, style)

                override fun transformedToOriginal(offset: Int): Int = rawOffset(raw, offset, style)
            }
        )
    }
}
