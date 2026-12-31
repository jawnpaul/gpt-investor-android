package com.thejawnpaul.gptinvestor.features.practice.presentation.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import com.thejawnpaul.gptinvestor.theme.GiTheme

private const val DOTS = 3

@Composable
internal fun RowDots(modifier: Modifier = Modifier) {
    val color = GiTheme.colors.muted.copy(alpha = 0.55f)
    Canvas(modifier = modifier.size(width = 4.dp, height = 14.dp)) {
        repeat(DOTS) { index ->
            drawCircle(color, radius = 1.4.dp.toPx(), center = Offset(size.width / 2, (2 + 5 * index).dp.toPx()))
        }
    }
}
