package com.thejawnpaul.gptinvestor.core.navigation

import androidx.compose.runtime.Composable

interface AppOverlay {
    @Composable
    fun PageScope.Content()
}
