package com.thejawnpaul.gptinvestor.features.practice.presentation.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.thejawnpaul.gptinvestor.features.practice.domain.TradeRequest
import com.thejawnpaul.gptinvestor.features.practice.domain.model.Money
import com.thejawnpaul.gptinvestor.features.practice.domain.model.StartingCashChoice
import com.thejawnpaul.gptinvestor.features.practice.presentation.formatMoney
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.StartingCashUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.TradeNotice
import com.thejawnpaul.gptinvestor.practice.Res
import com.thejawnpaul.gptinvestor.practice.practice_offline
import com.thejawnpaul.gptinvestor.practice.practice_pick_cash_failed
import com.thejawnpaul.gptinvestor.practice.practice_pick_cash_final
import com.thejawnpaul.gptinvestor.practice.practice_pick_cash_start
import com.thejawnpaul.gptinvestor.practice.practice_pick_cash_title
import com.thejawnpaul.gptinvestor.theme.GPTInvestorTheme
import com.thejawnpaul.gptinvestor.theme.GiRadius
import com.thejawnpaul.gptinvestor.theme.GiSpace
import com.thejawnpaul.gptinvestor.theme.GiTheme
import com.thejawnpaul.gptinvestor.theme.Res as GiRes
import com.thejawnpaul.gptinvestor.theme.close
import com.thejawnpaul.gptinvestor.theme.components.GiBanner
import com.thejawnpaul.gptinvestor.theme.components.GiBannerTone
import com.thejawnpaul.gptinvestor.theme.components.GiBottomSheet
import com.thejawnpaul.gptinvestor.theme.components.GiButton
import com.thejawnpaul.gptinvestor.theme.components.GiChip
import com.thejawnpaul.gptinvestor.theme.components.GiIcons
import com.thejawnpaul.gptinvestor.theme.components.GiText
import com.thejawnpaul.gptinvestor.theme.components.GiTextStyle
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StartingCashSheet(
    sheet: StartingCashUi,
    onMove: (Long) -> Unit,
    onStart: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    GiBottomSheet(
        onDismissRequest = onDismiss,
        title = stringResource(Res.string.practice_pick_cash_title),
        closeContentDescription = stringResource(GiRes.string.close),
        modifier = modifier
    ) {
        StartingCashContent(sheet = sheet, onMove = onMove, onStart = onStart)
    }
}

@Composable
private fun StartingCashContent(sheet: StartingCashUi, onMove: (Long) -> Unit, onStart: () -> Unit) {
    val amount = formatMoney(sheet.amount, dropWholeCents = true)
    Column(verticalArrangement = Arrangement.spacedBy(GiSpace.x4)) {
        Column {
            Folding(target = sheet.notice, contentKey = { it }) { notice ->
                if (notice != TradeNotice.None) {
                    val offline = notice == TradeNotice.Offline
                    GiBanner(
                        title = stringResource(
                            if (offline) Res.string.practice_offline else Res.string.practice_pick_cash_failed
                        ),
                        icon = if (offline) GiIcons.wifiSlash else GiIcons.warningCircle,
                        tone = if (offline) GiBannerTone.Caution else GiBannerTone.Error,
                        modifier = Modifier
                            .padding(bottom = GiSpace.x4)
                            .semantics { liveRegion = LiveRegionMode.Polite }
                    )
                }
            }
            GiText(text = amount, style = GiTextStyle.Hero, maxLines = 1)
        }
        Column {
            AmountSlider(sheet = sheet, amountText = amount, onMove = onMove)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf(sheet.choice.min, sheet.choice.max).forEach { end ->
                    GiText(
                        text = formatMoney(end, dropWholeCents = true),
                        style = GiTextStyle.Meta,
                        color = GiTheme.colors.muted
                    )
                }
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(GiSpace.x2),
            verticalArrangement = Arrangement.spacedBy(GiSpace.x2)
        ) {
            sheet.choice.quickPicks.forEach { pick ->
                GiChip(
                    text = formatMoney(pick, dropWholeCents = true),
                    onClick = { onMove(pick.amount) },
                    selected = pick == sheet.amount,
                    enabled = !sheet.saving,
                    singleChoice = true
                )
            }
        }
        Column {
            GiButton(
                text = stringResource(Res.string.practice_pick_cash_start, amount),
                onClick = onStart,
                loading = sheet.saving,
                modifier = Modifier.fillMaxWidth()
            )
            GiText(
                text = stringResource(Res.string.practice_pick_cash_final),
                style = GiTextStyle.Meta,
                color = GiTheme.colors.muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = GiSpace.x2)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AmountSlider(sheet: StartingCashUi, amountText: String, onMove: (Long) -> Unit) {
    val colors = GiTheme.colors
    val label = stringResource(Res.string.practice_pick_cash_title)
    val (min, max, step) = sheet.choice
    val filled = (sheet.amount.amount - min.amount).toFloat() / (max.amount - min.amount)
    Slider(
        value = sheet.amount.amount.toFloat(),
        onValueChange = { onMove(it.toLong()) },
        modifier = Modifier.semantics {
            contentDescription = label
            stateDescription = amountText
        },
        enabled = !sheet.saving,
        valueRange = min.amount.toFloat()..max.amount.toFloat(),
        steps = ((max.amount - min.amount) / step.amount - 1).toInt().coerceAtLeast(0),
        thumb = {
            Box(
                Modifier
                    .size(THUMB_SIZE)
                    .background(colors.raised, GiRadius.full)
                    .border(THUMB_EDGE, colors.ink, GiRadius.full)
            )
        },
        track = {
            Canvas(Modifier.fillMaxWidth().height(TRACK_HEIGHT)) {
                val overhang = THUMB_SIZE.toPx() / 2
                val forward = layoutDirection == LayoutDirection.Ltr
                val start = Offset(if (forward) -overhang else size.width + overhang, center.y)
                val end = Offset(if (forward) size.width + overhang else -overhang, center.y)
                val thumb = Offset(if (forward) size.width * filled else size.width * (1 - filled), center.y)
                drawTrack(colors.chip, start, end)
                drawTrack(colors.ink, start, thumb)
            }
        }
    )
}

private fun DrawScope.drawTrack(color: Color, from: Offset, to: Offset) {
    val cap = Offset(if (to.x > from.x) size.height / 2 else -size.height / 2, 0f)
    drawLine(color, from + cap, to - cap, strokeWidth = size.height, cap = StrokeCap.Round)
}

private val THUMB_SIZE = 24.dp
private val THUMB_EDGE = 2.dp
private val TRACK_HEIGHT = 4.dp

@PreviewLightDark
@Composable
private fun StartingCashPreview() {
    fun usd(dollars: Long) = Money(dollars * 100, "USD")
    GPTInvestorTheme {
        Box(Modifier.background(GiTheme.colors.raised).padding(GiSpace.gutter)) {
            StartingCashContent(
                sheet = StartingCashUi(
                    request = TradeRequest("JNJ", "US", "company"),
                    choice = StartingCashChoice(
                        min = usd(500),
                        max = usd(10_000),
                        step = usd(100),
                        suggested = usd(1_000),
                        quickPicks = listOf(usd(500), usd(1_000), usd(5_000), usd(10_000))
                    ),
                    amount = usd(2_300)
                ),
                onMove = {},
                onStart = {}
            )
        }
    }
}
