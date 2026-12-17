package com.thejawnpaul.gptinvestor.features.practice.presentation.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.thejawnpaul.gptinvestor.features.practice.domain.model.OrderSide
import com.thejawnpaul.gptinvestor.features.practice.presentation.formatMoney
import com.thejawnpaul.gptinvestor.features.practice.presentation.formatShares
import com.thejawnpaul.gptinvestor.features.practice.presentation.state.CancelSheetUi
import com.thejawnpaul.gptinvestor.practice.Res
import com.thejawnpaul.gptinvestor.practice.practice_cancel_buy_title
import com.thejawnpaul.gptinvestor.practice.practice_cancel_order
import com.thejawnpaul.gptinvestor.practice.practice_cancel_sell_title
import com.thejawnpaul.gptinvestor.practice.practice_keep_order
import com.thejawnpaul.gptinvestor.theme.GiSpace
import com.thejawnpaul.gptinvestor.theme.Res as GiRes
import com.thejawnpaul.gptinvestor.theme.close
import com.thejawnpaul.gptinvestor.theme.components.GiBottomSheet
import com.thejawnpaul.gptinvestor.theme.components.GiButton
import com.thejawnpaul.gptinvestor.theme.components.GiButtonVariant
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PracticeCancelSheet(
    sheet: CancelSheetUi,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val order = sheet.order
    val title = when {
        order.side == OrderSide.Buy && order.amount != null -> stringResource(
            Res.string.practice_cancel_buy_title,
            formatMoney(order.amount, dropWholeCents = true),
            order.ticker
        )
        else -> stringResource(
            Res.string.practice_cancel_sell_title,
            order.shares?.let { formatShares(it) }.orEmpty(),
            order.ticker
        )
    }
    GiBottomSheet(
        onDismissRequest = onDismiss,
        title = title,
        closeContentDescription = stringResource(GiRes.string.close),
        modifier = modifier
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(GiSpace.x2)) {
            GiButton(
                text = stringResource(Res.string.practice_cancel_order),
                onClick = onConfirm,
                modifier = Modifier.fillMaxWidth(),
                loading = sheet.isCancelling
            )
            GiButton(
                text = stringResource(Res.string.practice_keep_order),
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                variant = GiButtonVariant.Secondary,
                enabled = !sheet.isCancelling
            )
        }
    }
}
