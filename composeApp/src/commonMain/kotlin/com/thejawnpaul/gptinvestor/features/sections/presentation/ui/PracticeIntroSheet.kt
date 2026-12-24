package com.thejawnpaul.gptinvestor.features.sections.presentation.ui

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
import com.thejawnpaul.gptinvestor.Res
import com.thejawnpaul.gptinvestor.features.practice.domain.model.Money
import com.thejawnpaul.gptinvestor.features.practice.presentation.formatMoney
import com.thejawnpaul.gptinvestor.practice_intro_start
import com.thejawnpaul.gptinvestor.practice_intro_title
import com.thejawnpaul.gptinvestor.practice_intro_title_no_amount
import com.thejawnpaul.gptinvestor.theme.Res as GiRes
import com.thejawnpaul.gptinvestor.theme.close
import com.thejawnpaul.gptinvestor.theme.components.GiBottomSheet
import com.thejawnpaul.gptinvestor.theme.components.GiButton
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PracticeIntroSheet(
    startingCash: Money?,
    onStart: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    var leaving by remember { mutableStateOf(false) }
    GiBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        sheetState = sheetState,
        title = startingCash?.let {
            stringResource(Res.string.practice_intro_title, formatMoney(it, dropWholeCents = true))
        } ?: stringResource(Res.string.practice_intro_title_no_amount),
        closeContentDescription = stringResource(GiRes.string.close)
    ) {
        GiButton(
            text = stringResource(Res.string.practice_intro_start),
            onClick = {
                if (!leaving) {
                    leaving = true
                    scope.launch { sheetState.hide() }.invokeOnCompletion { onStart() }
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
