package com.thejawnpaul.gptinvestor.features.practice.presentation.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.ReasonSheetUi
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.TradeNotice
import com.thejawnpaul.gptinvestor.practice.Res
import com.thejawnpaul.gptinvestor.practice.practice_reason_change_title
import com.thejawnpaul.gptinvestor.practice.practice_reason_failed
import com.thejawnpaul.gptinvestor.practice.practice_reason_offline
import com.thejawnpaul.gptinvestor.practice.practice_reason_save
import com.thejawnpaul.gptinvestor.theme.GiSpace
import com.thejawnpaul.gptinvestor.theme.Res as GiRes
import com.thejawnpaul.gptinvestor.theme.close
import com.thejawnpaul.gptinvestor.theme.components.GiBanner
import com.thejawnpaul.gptinvestor.theme.components.GiBannerTone
import com.thejawnpaul.gptinvestor.theme.components.GiBottomSheet
import com.thejawnpaul.gptinvestor.theme.components.GiButton
import com.thejawnpaul.gptinvestor.theme.components.GiIcons
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PracticeReasonSheet(
    sheet: ReasonSheetUi,
    onToggle: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    GiBottomSheet(
        onDismissRequest = onDismiss,
        title = stringResource(Res.string.practice_reason_change_title, sheet.ticker),
        closeContentDescription = stringResource(GiRes.string.close),
        modifier = modifier
    ) {
        Column {
            Folding(target = sheet.notice, contentKey = { it }) { notice ->
                if (notice != TradeNotice.None) {
                    val offline = notice == TradeNotice.Offline
                    GiBanner(
                        title = stringResource(
                            if (offline) Res.string.practice_reason_offline else Res.string.practice_reason_failed
                        ),
                        icon = if (offline) GiIcons.wifiSlash else GiIcons.warningCircle,
                        tone = if (offline) GiBannerTone.Caution else GiBannerTone.Error,
                        modifier = Modifier
                            .padding(bottom = GiSpace.x4)
                            .semantics { liveRegion = LiveRegionMode.Polite }
                    )
                }
            }
            ReasonChips(reasons = sheet.reasons, enabled = !sheet.saving, onToggle = onToggle)
            GiButton(
                text = stringResource(Res.string.practice_reason_save),
                onClick = onSave,
                modifier = Modifier.fillMaxWidth().padding(top = GiSpace.x6),
                enabled = sheet.canSave || sheet.saving,
                loading = sheet.saving
            )
        }
    }
}
